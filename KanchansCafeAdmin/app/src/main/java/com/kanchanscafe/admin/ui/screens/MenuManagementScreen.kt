package com.kanchanscafe.admin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.AdminProduct
import com.kanchanscafe.admin.model.CafeItemCategory
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.HairlineGray
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.ui.theme.SoftGraySurface
import com.kanchanscafe.admin.ui.theme.VegEmerald

@Composable
fun MenuManagementScreen(
    products: List<AdminProduct>,
    isBusy: Boolean,
    onSaveProduct: (AdminProduct, Uri?) -> Unit,
    onToggleAvailable: (AdminProduct, Boolean) -> Unit,
    onArchiveProduct: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingProduct by remember { mutableStateOf<AdminProduct?>(null) }

    if (editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct!!,
            isBusy = isBusy,
            onDismiss = { editingProduct = null },
            onSave = { updated, uri ->
                onSaveProduct(updated, uri)
                editingProduct = null
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = PureWhite,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingProduct = AdminProduct() },
                containerColor = CoralOffer,
                contentColor = PureWhite,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Menu Item")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text("Menu Management", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Instant real-time sync to Customer App (${products.size} active items)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )

                LazyColumn(
                    contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(products, key = { it.id }) { p ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineGray)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (p.imageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = p.imageUrl,
                                        contentDescription = p.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SoftGraySurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Image, contentDescription = null, tint = MutedSlate)
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${p.category} • ${if (p.isVeg) "Veg" else "Non-Veg"} • Stock: ${p.stock}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlate
                                    )
                                    Text(
                                        "${AdminPriceHelper.formatInr(p.finalPricePaise)} (MRP ${AdminPriceHelper.formatInr(p.mrpPaise)} • ${p.discountPercent}% OFF)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VegEmerald
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Switch(
                                        checked = p.isAvailable,
                                        onCheckedChange = { onToggleAvailable(p, it) }
                                    )
                                    Row {
                                        IconButton(onClick = { editingProduct = p }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit ${p.name}")
                                        }
                                        IconButton(onClick = { onArchiveProduct(p.id) }) {
                                            Icon(Icons.Default.Archive, contentDescription = "Archive ${p.name}", tint = MutedSlate)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: AdminProduct,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdminProduct, Uri?) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var category by remember { mutableStateOf(initial.category) }
    var mrpRupees by remember { mutableStateOf(if (initial.mrpPaise > 0) (initial.mrpPaise / 100).toString() else "") }
    var discountPct by remember { mutableStateOf(initial.discountPercent.toString()) }
    var stockText by remember { mutableStateOf(if (initial.stock > 0) initial.stock.toString() else "20") }
    var isVeg by remember { mutableStateOf(initial.isVeg) }
    var isPopular by remember { mutableStateOf(initial.isPopular) }
    var isAvailable by remember { mutableStateOf(initial.isAvailable) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val mrpPaise = (mrpRupees.toIntOrNull() ?: 0) * 100
    val discount = (discountPct.toIntOrNull() ?: 0).coerceIn(0, 95)
    val finalPaise = if (mrpPaise >= 100) AdminPriceHelper.calculateFinalPricePaise(mrpPaise, discount) else 0

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) pickedPhotoUri = uri }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Cafe Item" else "Edit Cafe Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when {
                            pickedPhotoUri != null -> "Photo Selected (Ready to Upload)"
                            initial.imageUrl.isNotBlank() -> "Replace Food Photo"
                            else -> "Upload Food Photo"
                        }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CafeItemCategory.entries) { cat ->
                        FilterChip(
                            selected = category.equals(cat.displayName, ignoreCase = true),
                            onClick = { category = cat.displayName },
                            label = { Text(cat.displayName) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mrpRupees,
                        onValueChange = { mrpRupees = it.filter { c -> c.isDigit() } },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountPct,
                        onValueChange = { discountPct = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Auto-Calculated Final Price: ${AdminPriceHelper.formatInr(finalPaise)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = VegEmerald
                )

                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vegetarian Item")
                    Switch(checked = isVeg, onCheckedChange = { isVeg = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Popular / Bestseller")
                    Switch(checked = isPopular, onCheckedChange = { isPopular = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Available for Ordering")
                    Switch(checked = isAvailable, onCheckedChange = { isAvailable = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && name.isNotBlank() && mrpPaise >= 100,
                onClick = {
                    val product = initial.copy(
                        name = name,
                        description = description,
                        category = category,
                        mrpPaise = mrpPaise,
                        discountPercent = discount,
                        finalPricePaise = finalPaise,
                        stock = stockText.toIntOrNull() ?: 0,
                        isVeg = isVeg,
                        isPopular = isPopular,
                        isAvailable = isAvailable
                    )
                    onSave(product, pickedPhotoUri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack)
            ) {
                Text("Save Item", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
