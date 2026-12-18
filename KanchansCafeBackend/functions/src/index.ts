import * as crypto from "crypto";
import * as admin from "firebase-admin";
import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { defineSecret } from "firebase-functions/params";

admin.initializeApp();
const db = admin.firestore();
const messaging = admin.messaging();

const RAZORPAY_KEY_ID = defineSecret("RAZORPAY_KEY_ID");
const RAZORPAY_KEY_SECRET = defineSecret("RAZORPAY_KEY_SECRET");
const RAZORPAY_WEBHOOK_SECRET = defineSecret("RAZORPAY_WEBHOOK_SECRET");

interface CartItemInput {
  productId: string;
  quantity: number;
}

interface CreateOrderRequest {
  items: CartItemInput[];
  couponCode?: string | null;
  pickupTimeLabel?: string;
}

interface OrderItemSnapshot {
  productId: string;
  name: string;
  imageUrl: string;
  isVeg: boolean;
  unitPricePaise: number;
  quantity: number;
  lineTotalPaise: number;
}

const VALID_TRANSITIONS: Record<string, string[]> = {
  PAID: ["ACCEPTED", "REJECTED"],
  ACCEPTED: ["PREPARING", "REJECTED"],
  PREPARING: ["READY_FOR_PICKUP", "REJECTED"],
  READY_FOR_PICKUP: ["COMPLETED"],
};

async function requireActiveAdmin(uid: string | undefined): Promise<void> {
  if (!uid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }
  const adminSnap = await db.collection("admins").doc(uid).get();
  const data = adminSnap.data();
  if (!adminSnap.exists || !data || data.isActive !== true || data.role !== "ADMIN") {
    throw new HttpsError("permission-denied", "Access Denied: Authorized Staff Only.");
  }
}

async function sendCustomerNotification(
  userId: string,
  title: string,
  body: string,
  orderId: string,
  status: string
): Promise<void> {
  const userDoc = await db.collection("users").doc(userId).get();
  const token = userDoc.data()?.fcmToken as string | undefined;
  if (!token) return;
  try {
    await messaging.send({
      token,
      notification: { title, body },
      data: { orderId, status, type: "ORDER_UPDATE" },
      android: {
        priority: "high",
        notification: { channelId: "orders_channel" },
      },
    });
  } catch (err) {
    console.warn("Customer FCM notification failed:", err);
  }
}

async function notifyAdminsNewPaidOrder(orderId: string, totalPaise: number, customerName: string): Promise<void> {
  const totalInr = Math.round(totalPaise / 100);
  try {
    await messaging.send({
      topic: "admin_orders",
      notification: {
        title: `New Paid Takeaway Order • ₹${totalInr}`,
        body: `${customerName} placed order #${orderId.slice(-6).toUpperCase()}`,
      },
      data: { orderId, type: "NEW_ORDER" },
      android: {
        priority: "high",
        notification: { channelId: "admin_orders_channel" },
      },
    });
  } catch (err) {
    console.warn("Admin FCM topic notification failed:", err);
  }
}

function buildUpiIntentUri(
  upiId: string,
  merchantName: string,
  orderId: string,
  amountPaise: number
): string {
  const amountInr = (amountPaise / 100).toFixed(2);
  const params = new URLSearchParams({
    pa: upiId,
    pn: merchantName,
    tr: orderId,
    tn: `Rajveer's Kanchans Cafe Takeaway #${orderId.slice(-6).toUpperCase()}`,
    am: amountInr,
    cu: "INR",
  });
  return `upi://pay?${params.toString()}`;
}

export const createTakeawayOrder = onCall(
  { region: "asia-south1", secrets: [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET] },
  async (request) => {
    const auth = request.auth;
    if (!auth) {
      throw new HttpsError("unauthenticated", "Please sign in to place an order.");
    }

    const userRecord = await admin.auth().getUser(auth.uid);
    const isVerified = userRecord.emailVerified === true || Boolean(userRecord.phoneNumber);
    if (!isVerified) {
      throw new HttpsError(
        "failed-precondition",
        "Please verify your email or mobile number before checkout."
      );
    }

    const payload = request.data as CreateOrderRequest;
    if (!payload || !Array.isArray(payload.items) || payload.items.length === 0 || payload.items.length > 50) {
      throw new HttpsError("invalid-argument", "Cart cannot be empty.");
    }

    const paymentSettingsSnap = await db.collection("payment_settings").doc("upi_config").get();
    const paymentSettings = paymentSettingsSnap.data();
    if (!paymentSettings || paymentSettings.isUpiEnabled !== true) {
      throw new HttpsError("unavailable", "UPI payments are currently paused by the cafe.");
    }

    const userProfileSnap = await db.collection("users").doc(auth.uid).get();
    const profile = userProfileSnap.data() || {};
    const customerName = (profile.fullName as string) || userRecord.displayName || "Cafe Guest";
    const customerPhone = (profile.phone as string) || userRecord.phoneNumber || "";
    const customerEmail = (profile.email as string) || userRecord.email || "";

    // Consolidate quantities by productId
    const qtyByProduct = new Map<string, number>();
    for (const item of payload.items) {
      if (!item.productId || typeof item.quantity !== "number" || !Number.isInteger(item.quantity) || item.quantity <= 0 || item.quantity > 25) {
        throw new HttpsError("invalid-argument", "Invalid cart item quantity.");
      }
      qtyByProduct.set(item.productId, (qtyByProduct.get(item.productId) || 0) + item.quantity);
    }

    const productRefs = Array.from(qtyByProduct.keys()).map((id) => db.collection("products").doc(id));
    const productSnaps = await db.getAll(...productRefs);

    const orderItems: OrderItemSnapshot[] = [];
    let subtotalPaise = 0;

    for (const snap of productSnaps) {
      if (!snap.exists) {
        throw new HttpsError("not-found", `Menu item ${snap.id} not found.`);
      }
      const p = snap.data()!;
      const qty = qtyByProduct.get(snap.id)!;
      if (p.isArchived === true || p.isAvailable !== true) {
        throw new HttpsError("failed-precondition", `${p.name} is currently unavailable.`);
      }
      if (typeof p.stock !== "number" || p.stock < qty) {
        throw new HttpsError("failed-precondition", `Insufficient stock for ${p.name}.`);
      }
      const unitPricePaise = Number(p.finalPricePaise);
      if (!Number.isInteger(unitPricePaise) || unitPricePaise <= 0) {
        throw new HttpsError("internal", `Invalid server pricing on ${p.name}.`);
      }
      const lineTotalPaise = unitPricePaise * qty;
      subtotalPaise += lineTotalPaise;
      orderItems.push({
        productId: snap.id,
        name: String(p.name),
        imageUrl: String(p.imageUrl || ""),
        isVeg: Boolean(p.isVeg),
        unitPricePaise,
        quantity: qty,
        lineTotalPaise,
      });
    }

    // Server-side coupon validation
    let discountPaise = 0;
    let appliedCouponCode: string | null = null;
    const rawCode = payload.couponCode?.trim().toUpperCase();

    if (rawCode) {
      const couponQuery = await db
        .collection("coupons")
        .where("code", "==", rawCode)
        .limit(1)
        .get();

      if (couponQuery.empty) {
        throw new HttpsError("not-found", "Invalid coupon code.");
      }

      const couponDoc = couponQuery.docs[0];
      const c = couponDoc.data();
      const nowMillis = Date.now();
      const expiresMillis = c.expiresAt?.toMillis ? c.expiresAt.toMillis() : 0;

      if (c.isActive !== true) {
        throw new HttpsError("failed-precondition", "This coupon is no longer active.");
      }
      if (expiresMillis > 0 && expiresMillis < nowMillis) {
        throw new HttpsError("failed-precondition", "This coupon has expired.");
      }
      if (subtotalPaise < Number(c.minOrderPaise || 0)) {
        const minRupees = Math.ceil(Number(c.minOrderPaise || 0) / 100);
        throw new HttpsError("failed-precondition", `Minimum order of ₹${minRupees} required for ${rawCode}.`);
      }
      if (Number(c.usedCount || 0) >= Number(c.totalUsageLimit || 0)) {
        throw new HttpsError("failed-precondition", "Coupon usage limit reached.");
      }

      const userUsageSnap = await db
        .collection("users")
        .doc(auth.uid)
        .collection("coupon_usage")
        .doc(couponDoc.id)
        .get();
      const userUsed = Number(userUsageSnap.data()?.count || 0);
      if (userUsed >= Number(c.perUserLimit || 1)) {
        throw new HttpsError("failed-precondition", "You have already used this coupon the maximum times.");
      }

      if (c.type === "PERCENT") {
        const pct = Math.min(95, Math.max(0, Number(c.value || 0)));
        const rawDiscount = Math.floor((subtotalPaise * pct) / 100);
        const cap = Number(c.maxDiscountPaise || 0);
        discountPaise = cap > 0 ? Math.min(rawDiscount, cap) : rawDiscount;
      } else {
        discountPaise = Number(c.value || 0);
      }

      discountPaise = Math.max(0, Math.min(discountPaise, subtotalPaise - 100));
      appliedCouponCode = rawCode;
    }

    const finalPayablePaise = subtotalPaise - discountPaise;
    const orderRef = db.collection("orders").doc();
    const orderId = orderRef.id;

    // Create Razorpay order on server
    const keyId = RAZORPAY_KEY_ID.value();
    const keySecret = RAZORPAY_KEY_SECRET.value();
    let razorpayOrderId = `order_pending_${orderId}`;

    if (keyId && keySecret) {
      const authHeader = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
      const rzpResponse = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Basic ${authHeader}`,
        },
        body: JSON.stringify({
          amount: finalPayablePaise,
          currency: "INR",
          receipt: orderId,
          notes: {
            cafeOrderId: orderId,
            userId: auth.uid,
            orderType: "TAKEAWAY",
          },
        }),
      });

      if (!rzpResponse.ok) {
        const errText = await rzpResponse.text();
        console.error("Razorpay order creation failed:", errText);
        throw new HttpsError("internal", "Unable to initialize UPI payment gateway.");
      }
      const rzpJson = (await rzpResponse.json()) as { id: string };
      razorpayOrderId = rzpJson.id;
    }

    const pickupTimeLabel =
      typeof payload.pickupTimeLabel === "string" && payload.pickupTimeLabel.trim().length > 0
        ? payload.pickupTimeLabel.trim().slice(0, 40)
        : "15-20 mins (Takeaway Counter)";

    await orderRef.set({
      userId: auth.uid,
      customerName,
      customerPhone,
      customerEmail,
      items: orderItems,
      subtotalPaise,
      discountPaise,
      finalPayablePaise,
      couponCode: appliedCouponCode,
      orderType: "TAKEAWAY",
      paymentMethod: "UPI",
      paymentStatus: "PENDING",
      orderStatus: "PENDING_PAYMENT",
      razorpayOrderId,
      razorpayPaymentId: "",
      upiTxnId: "",
      pickupTimeLabel,
      rejectionReason: "",
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });

    const upiUri = buildUpiIntentUri(
      String(paymentSettings.upiId),
      String(paymentSettings.merchantName || "Rajveer's Kanchans Cafe"),
      orderId,
      finalPayablePaise
    );

    return {
      orderId,
      razorpayOrderId,
      razorpayKeyId: keyId || "",
      amountPaise: finalPayablePaise,
      currency: "INR",
      upiUri,
      upiId: String(paymentSettings.upiId),
      merchantName: String(paymentSettings.merchantName || "Rajveer's Kanchans Cafe"),
      qrImageUrl: String(paymentSettings.qrImageUrl || ""),
    };
  }
);

export const razorpayWebhook = onRequest(
  { region: "asia-south1", secrets: [RAZORPAY_WEBHOOK_SECRET] },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).send("Method Not Allowed");
      return;
    }

    const webhookSecret = RAZORPAY_WEBHOOK_SECRET.value();
    const signature = req.header("x-razorpay-signature") || "";
    const eventId = req.header("x-razorpay-event-id") || "";

    if (!webhookSecret || !signature) {
      res.status(401).send("Missing webhook signature or secret");
      return;
    }

    const rawBody = req.rawBody;
    const expectedHmac = crypto
      .createHmac("sha256", webhookSecret)
      .update(rawBody)
      .digest("hex");

    const sigBuf = Buffer.from(signature, "utf8");
    const expectedBuf = Buffer.from(expectedHmac, "utf8");
    if (sigBuf.length !== expectedBuf.length || !crypto.timingSafeEqual(sigBuf, expectedBuf)) {
      res.status(401).send("Invalid HMAC signature");
      return;
    }

    const body = req.body;
    const eventType = String(body?.event || "");
    const paymentEntity = body?.payload?.payment?.entity;
    if (!paymentEntity) {
      res.status(200).send("Ignored event without payment entity");
      return;
    }

    const razorpayOrderId = String(paymentEntity.order_id || "");
    const razorpayPaymentId = String(paymentEntity.id || "");
    const amountPaise = Number(paymentEntity.amount || 0);
    const upiTxnId =
      String(paymentEntity.acquirer_data?.rrn || paymentEntity.acquirer_data?.upi_transaction_id || razorpayPaymentId);

    const logId = eventId || `${eventType}_${razorpayPaymentId}`;

    const ordersQuery = await db
      .collection("orders")
      .where("razorpayOrderId", "==", razorpayOrderId)
      .limit(1)
      .get();

    if (ordersQuery.empty) {
      res.status(404).send("Matching order not found");
      return;
    }

    const orderRef = ordersQuery.docs[0].ref;
    type NotifyPayload = {
      orderId: string;
      userId: string;
      amountPaise: number;
      customerName: string;
      paid: boolean;
    };

    const notifyPayload = await db.runTransaction<NotifyPayload | null>(async (tx) => {
      const logRef = db.collection("payment_logs").doc(logId);
      const existingLog = await tx.get(logRef);
      if (existingLog.exists) {
        return null; // Idempotent replay protection
      }

      const orderSnap = await tx.get(orderRef);
      if (!orderSnap.exists) return null;
      const orderData = orderSnap.data()!;

      if (eventType === "payment.captured" || eventType === "order.paid") {
        if (orderData.paymentStatus === "PAID") {
          return null;
        }
        if (Number(orderData.finalPayablePaise) !== amountPaise) {
          tx.set(logRef, {
            orderId: orderRef.id,
            razorpayOrderId,
            razorpayPaymentId,
            upiTxnId,
            amountPaise,
            status: "AMOUNT_MISMATCH",
            eventType,
            createdAt: admin.firestore.FieldValue.serverTimestamp(),
          });
          return null;
        }

        // Decrement product stocks
        const items = (orderData.items || []) as OrderItemSnapshot[];
        for (const item of items) {
          const pRef = db.collection("products").doc(item.productId);
          tx.update(pRef, {
            stock: admin.firestore.FieldValue.increment(-item.quantity),
            updatedAt: admin.firestore.FieldValue.serverTimestamp(),
          });
        }

        // Increment coupon usage if applied
        if (orderData.couponCode) {
          const couponQ = await db
            .collection("coupons")
            .where("code", "==", orderData.couponCode)
            .limit(1)
            .get();
          if (!couponQ.empty) {
            const cDoc = couponQ.docs[0];
            tx.update(cDoc.ref, {
              usedCount: admin.firestore.FieldValue.increment(1),
            });
            const userUsageRef = db
              .collection("users")
              .doc(orderData.userId)
              .collection("coupon_usage")
              .doc(cDoc.id);
            tx.set(
              userUsageRef,
              { count: admin.firestore.FieldValue.increment(1) },
              { merge: true }
            );
          }
        }

        tx.update(orderRef, {
          paymentStatus: "PAID",
          orderStatus: "PAID",
          razorpayPaymentId,
          upiTxnId,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });

        tx.set(logRef, {
          orderId: orderRef.id,
          userId: orderData.userId,
          razorpayOrderId,
          razorpayPaymentId,
          upiTxnId,
          amountPaise,
          status: "PAID",
          eventType,
          createdAt: admin.firestore.FieldValue.serverTimestamp(),
        });

        return {
          orderId: orderRef.id,
          userId: String(orderData.userId),
          amountPaise,
          customerName: String(orderData.customerName || "Customer"),
          paid: true,
        };
      } else if (eventType === "payment.failed") {
        if (orderData.paymentStatus === "PENDING") {
          tx.update(orderRef, {
            paymentStatus: "FAILED",
            updatedAt: admin.firestore.FieldValue.serverTimestamp(),
          });
        }
        tx.set(logRef, {
          orderId: orderRef.id,
          userId: orderData.userId,
          razorpayOrderId,
          razorpayPaymentId,
          upiTxnId,
          amountPaise,
          status: "FAILED",
          eventType,
          createdAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }
      return null;
    });

    if (notifyPayload && notifyPayload.paid) {
      await Promise.all([
        sendCustomerNotification(
          notifyPayload.userId,
          "UPI Payment Confirmed!",
          `Your takeaway order #${notifyPayload.orderId.slice(-6).toUpperCase()} is confirmed and sent to Rajveer's kitchen.`,
          notifyPayload.orderId,
          "PAID"
        ),
        notifyAdminsNewPaidOrder(notifyPayload.orderId, notifyPayload.amountPaise, notifyPayload.customerName),
      ]);
    }

    res.status(200).json({ ok: true });
  }
);

export const updateOrderStatus = onCall({ region: "asia-south1" }, async (request) => {
  await requireActiveAdmin(request.auth?.uid);

  const { orderId, nextStatus } = request.data as { orderId: string; nextStatus: string };
  if (!orderId || !nextStatus) {
    throw new HttpsError("invalid-argument", "orderId and nextStatus are required.");
  }

  const orderRef = db.collection("orders").doc(orderId);
  const orderSnap = await orderRef.get();
  if (!orderSnap.exists) {
    throw new HttpsError("not-found", "Order not found.");
  }

  const order = orderSnap.data()!;
  const currentStatus = String(order.orderStatus);
  const allowedNext = VALID_TRANSITIONS[currentStatus] || [];

  if (!allowedNext.includes(nextStatus)) {
    throw new HttpsError(
      "failed-precondition",
      `Cannot transition order from ${currentStatus} to ${nextStatus}.`
    );
  }

  await orderRef.update({
    orderStatus: nextStatus,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  const statusLabelMap: Record<string, string> = {
    ACCEPTED: "Accepted by Kanchans Cafe",
    PREPARING: "Being Prepared Fresh",
    READY_FOR_PICKUP: "Ready for Takeaway Pickup!",
    COMPLETED: "Order Picked Up • Thank You!",
  };

  await sendCustomerNotification(
    String(order.userId),
    statusLabelMap[nextStatus] || `Order ${nextStatus}`,
    `Order #${orderId.slice(-6).toUpperCase()} • ${order.pickupTimeLabel || "Takeaway Counter"}`,
    orderId,
    nextStatus
  );

  return { ok: true, orderId, orderStatus: nextStatus };
});

export const rejectAndRefundOrder = onCall(
  { region: "asia-south1", secrets: [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET] },
  async (request) => {
    await requireActiveAdmin(request.auth?.uid);

    const { orderId, reason } = request.data as { orderId: string; reason?: string };
    if (!orderId) {
      throw new HttpsError("invalid-argument", "orderId is required.");
    }

    const orderRef = db.collection("orders").doc(orderId);
    const orderSnap = await orderRef.get();
    if (!orderSnap.exists) {
      throw new HttpsError("not-found", "Order not found.");
    }

    const order = orderSnap.data()!;
    if (order.paymentStatus !== "PAID") {
      throw new HttpsError("failed-precondition", "Only PAID orders can be refunded.");
    }

    const paymentId = String(order.razorpayPaymentId || "");
    const keyId = RAZORPAY_KEY_ID.value();
    const keySecret = RAZORPAY_KEY_SECRET.value();
    let refundId = `rfnd_manual_${orderId}`;

    if (paymentId && keyId && keySecret) {
      const authHeader = Buffer.from(`${keyId}:${keySecret}`).toString("base64");
      const rzpRefundRes = await fetch(`https://api.razorpay.com/v1/payments/${paymentId}/refund`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Basic ${authHeader}`,
        },
        body: JSON.stringify({
          amount: Number(order.finalPayablePaise),
          notes: { orderId, reason: reason || "Rejected by cafe staff" },
        }),
      });
      if (!rzpRefundRes.ok) {
        const errText = await rzpRefundRes.text();
        console.error("Razorpay refund failed:", errText);
        throw new HttpsError("internal", "Failed to process Razorpay UPI refund.");
      }
      const rzpJson = (await rzpRefundRes.json()) as { id: string };
      refundId = rzpJson.id;
    }

    await db.runTransaction(async (tx) => {
      const items = (order.items || []) as OrderItemSnapshot[];
      for (const item of items) {
        tx.update(db.collection("products").doc(item.productId), {
          stock: admin.firestore.FieldValue.increment(item.quantity),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }

      tx.update(orderRef, {
        orderStatus: "REJECTED",
        paymentStatus: "REFUNDED",
        rejectionReason: reason || "Rejected by cafe staff",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });

      tx.set(db.collection("payment_logs").doc(`refund_${orderId}`), {
        orderId,
        userId: order.userId,
        razorpayOrderId: order.razorpayOrderId || "",
        razorpayPaymentId: paymentId,
        upiTxnId: refundId,
        amountPaise: Number(order.finalPayablePaise),
        status: "REFUNDED",
        eventType: "refund.processed",
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });

    await sendCustomerNotification(
      String(order.userId),
      "Order Rejected & UPI Refund Initiated",
      `Order #${orderId.slice(-6).toUpperCase()} was rejected. Your UPI refund has been initiated.`,
      orderId,
      "REJECTED"
    );

    return { ok: true, orderId, refundId };
  }
);
