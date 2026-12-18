package com.kanchanscafe.customer.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kanchanscafe.customer.R
import com.kanchanscafe.customer.model.BillSummary
import com.kanchanscafe.customer.model.CafeCategory
import com.kanchanscafe.customer.model.Product
import com.kanchanscafe.customer.ui.components.EatClubOfferBanner
import com.kanchanscafe.customer.ui.components.MenuProductCard
import com.kanchanscafe.customer.ui.components.StickyBottomCartBar
import com.kanchanscafe.customer.ui.components.VegNonVegBadge
import com.kanchanscafe.customer.ui.theme.AmberSoftTint
import com.kanchanscafe.customer.ui.theme.AmberWarning
import com.kanchanscafe.customer.ui.theme.CharcoalCard
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald
import com.kanchanscafe.customer.ui.theme.VegSoftTint

@Composable
fun HomeMenuScreen(
    isLiveFirebase: Boolean,
    products: List<Product>,
    cartQuantities: Map<String, Int>,
    billSummary: BillSummary,
    searchQuery: String,
    selectedCategory: CafeCategory,
    vegOnly: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (CafeCategory) -> Unit,
    onToggleVegOnly: () -> Unit,
    onAddOrIncrement: (Product) -> Unit,
    onDecrement: (String) -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (billSummary.itemCount > 0) 96.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = ObsidianBlack,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = "Kanchans Cafe Takeaway",
                                    tint = CoralOffer,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.brand_header),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ObsidianBlack
                                )
                                Text(
                                    text = "Zero Packaging Fee • Pay via UPI Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                            }
                        }
                    }

                    if (!isLiveFirebase) {
                        Surface(
                            color = AmberSoftTint,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.preview_mode_banner),
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberWarning,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            item {
                EatClubOfferBanner()
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text("Search pizza, coffee, momos, fries...")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search menu",
                                tint = MutedSlate
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ObsidianBlack,
                            unfocusedBorderColor = HairlineGray,
                            focusedContainerColor = SoftGraySurface,
                            unfocusedContainerColor = SoftGraySurface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input")
                    )

                    FilterChip(
                        selected = vegOnly,
                        onClick = onToggleVegOnly,
                        label = { Text("Veg", fontWeight = FontWeight.Bold) },
                        leadingIcon = { VegNonVegBadge(isVeg = true) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VegSoftTint,
                            selectedLabelColor = VegEmerald,
                            containerColor = PureWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = vegOnly,
                            borderColor = HairlineGray,
                            selectedBorderColor = VegEmerald
                        ),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("veg_only_chip")
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CafeCategory.entries) { category ->
                        val isSelected = selectedCategory == category
                        FilterChip(
                            selected = isSelected,
                            onClick = { onCategorySelected(category) },
                            label = {
                                Text(
                                    text = category.displayName,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ObsidianBlack,
                                selectedLabelColor = PureWhite,
                                containerColor = SoftGraySurface,
                                labelColor = CharcoalCard
                            ),
                            border = null,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("category_chip_${category.name.lowercase()}")
                        )
                    }
                }
            }

            if (products.isEmpty()) {
                item {
                    Surface(
                        color = SoftGraySurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matching items",
                                style = MaterialTheme.typography.titleMedium,
                                color = ObsidianBlack
                            )
                            Text(
                                text = "Try clearing your search or switching food categories.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(products, key = { it.id }) { product ->
                    MenuProductCard(
                        product = product,
                        quantity = cartQuantities[product.id] ?: 0,
                        onAdd = { onAddOrIncrement(product) },
                        onIncrement = { onAddOrIncrement(product) },
                        onDecrement = { onDecrement(product.id) }
                    )
                }
            }
        }

        StickyBottomCartBar(
            billSummary = billSummary,
            onOpenCart = onOpenCart,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 680.dp)
        )
    }
}
