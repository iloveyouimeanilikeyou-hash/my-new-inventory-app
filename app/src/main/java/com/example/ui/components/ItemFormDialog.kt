@file:OptIn(ExperimentalLayoutApi::class)
package com.example.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.InventoryItem
import com.example.data.BarcodeLookupService
import kotlinx.coroutines.launch
import android.util.Log
import com.example.ui.theme.NeonTeal
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.SlateDark
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.OffWhite
import com.example.ui.theme.SlateTextMuted
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemFormDialog(
    item: InventoryItem? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, sku: String, category: String, quantity: Int, price: Double, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var sku by remember { mutableStateOf(item?.sku ?: "") }
    var category by remember { mutableStateOf(item?.category ?: "Electronics") }
    var quantity by remember { mutableStateOf(item?.quantity ?: 1) }
    var priceText by remember { mutableStateOf(item?.price?.let { String.format("%.2f", it) } ?: "") }
    var notes by remember { mutableStateOf(item?.notes ?: "") }

    var nameError by remember { mutableStateOf(false) }
    var skuError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }

    var showScanner by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var isLookupInProgress by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val categories = listOf("Electronics", "Mobile Phones", "Apparel", "Groceries", "Home & Kitchen", "Office", "Others")

    if (showBarcodeScanner) {
        Dialog(
            onDismissRequest = { showBarcodeScanner = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CameraBarcodeScanner(
                onBarcodeScanned = { scannedBarcode ->
                    sku = scannedBarcode
                    showBarcodeScanner = false
                    skuError = false
                    isLookupInProgress = true
                    coroutineScope.launch {
                        try {
                            val result = BarcodeLookupService.lookup(scannedBarcode)
                            name = result.name
                            category = result.category
                            notes = result.notes
                        } catch (e: Exception) {
                            Log.e("ItemFormDialog", "Barcode lookup failed", e)
                        } finally {
                            isLookupInProgress = false
                        }
                    }
                },
                onClose = { showBarcodeScanner = false }
            )
        }
    } else if (showScanner) {
        Dialog(
            onDismissRequest = { showScanner = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            CameraOcrScanner(
                onPriceSelected = { detectedPrice ->
                    priceText = String.format("%.2f", detectedPrice)
                    showScanner = false
                    priceError = false
                },
                onClose = { showScanner = false }
            )
        }
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .testTag("item_form_dialog_root"),
                color = SlateSurface,
                border = borderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    // Header
                    Text(
                        text = if (item == null) "ADD NEW ITEM" else "EDIT INVENTORY ITEM",
                        color = NeonTeal,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    HorizontalDivider(color = SlateBorder, modifier = Modifier.padding(bottom = 16.dp))

                    // Form Fields (Scrollable)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Background lookup indicator
                        if (isLookupInProgress) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NeonTeal.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                    .border(1.dp, NeonTeal.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = NeonTeal,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Querying global database for product details...",
                                    color = NeonTeal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Item Name
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                nameError = it.isBlank()
                            },
                            label = { Text("Item Name") },
                            isError = nameError,
                            supportingText = { if (nameError) Text("Item name is required") else null },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonTeal,
                                unfocusedBorderColor = SlateBorder,
                                focusedLabelColor = NeonTeal,
                                unfocusedLabelColor = SlateTextMuted,
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_input_name")
                        )

                        // SKU Generation Section
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = sku,
                                    onValueChange = {
                                        sku = it.uppercase()
                                        skuError = it.isBlank()
                                    },
                                    label = { Text("SKU / Barcode") },
                                    isError = skuError,
                                    supportingText = { if (skuError) Text("SKU is required") else null },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showBarcodeScanner = true },
                                            modifier = Modifier.testTag("sku_scan_icon")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.QrCodeScanner,
                                                contentDescription = "Scan Barcode",
                                                tint = NeonTeal
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonTeal,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedLabelColor = NeonTeal,
                                        unfocusedLabelColor = SlateTextMuted,
                                        focusedTextColor = OffWhite,
                                        unfocusedTextColor = OffWhite
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_input_sku")
                                )

                                Button(
                                    onClick = { showBarcodeScanner = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonTeal.copy(alpha = 0.15f),
                                        contentColor = NeonTeal
                                    ),
                                    border = borderStroke(1.dp, NeonTeal),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(56.dp)
                                        .padding(top = 4.dp)
                                        .testTag("generate_sku_button")
                                ) {
                                    Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = "Scan Barcode")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Scan SKU", fontSize = 11.sp)
                                }
                            }

                            // Interactive Mock Auto-Generator Link
                            Text(
                                text = "Or tap to auto-generate & simulate database lookup",
                                color = NeonTeal.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable {
                                        val randomSuffix = (100000..999999).random()
                                        val mockSku = "INV-$randomSuffix"
                                        sku = mockSku
                                        skuError = false
                                        isLookupInProgress = true
                                        coroutineScope.launch {
                                            try {
                                                val result = BarcodeLookupService.lookup(mockSku)
                                                name = result.name
                                                category = result.category
                                                notes = result.notes
                                            } catch (e: Exception) {
                                                Log.e("ItemFormDialog", "Barcode lookup failed", e)
                                            } finally {
                                                isLookupInProgress = false
                                            }
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                                    .testTag("auto_generate_sku_link")
                            )
                        }

                        // Category Selector (Chips)
                        Column {
                            Text(
                                text = "Category",
                                color = SlateTextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    val isSelected = category == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) NeonTeal else SlateBorder)
                                            .clickable { category = cat }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("category_chip_$cat")
                                    ) {
                                        Text(
                                            text = cat,
                                            color = if (isSelected) SlateDark else OffWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Quantity Counter
                        Column {
                            Text(
                                text = "Stock Quantity",
                                color = SlateTextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 0) quantity-- },
                                    modifier = Modifier
                                        .background(SlateBorder, RoundedCornerShape(12.dp))
                                        .size(48.dp)
                                        .testTag("decrease_qty_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease", tint = OffWhite)
                                }

                                Text(
                                    text = quantity.toString(),
                                    color = OffWhite,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .width(60.dp)
                                        .wrapContentWidth(Alignment.CenterHorizontally)
                                        .testTag("qty_text_display")
                                )

                                IconButton(
                                    onClick = { quantity++ },
                                    modifier = Modifier
                                        .background(SlateBorder, RoundedCornerShape(12.dp))
                                        .size(48.dp)
                                        .testTag("increase_qty_button")
                                ) {
                                    Icon(imageVector = Icons.Default.Add, contentDescription = "Increase", tint = OffWhite)
                                }
                            }
                        }

                        // Price and OCR scanner
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = {
                                    priceText = it
                                    priceError = it.toDoubleOrNull() == null || it.toDouble() < 0
                                },
                                label = { Text("Price ($)") },
                                isError = priceError,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                supportingText = { if (priceError) Text("Enter valid non-negative price") else null },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonTeal,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedLabelColor = NeonTeal,
                                    unfocusedLabelColor = SlateTextMuted,
                                    focusedTextColor = OffWhite,
                                    unfocusedTextColor = OffWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("form_input_price")
                            )

                            Button(
                                onClick = { showScanner = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonTeal,
                                    contentColor = SlateDark
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(56.dp)
                                    .padding(top = 4.dp)
                                    .testTag("scan_price_button")
                            ) {
                                Icon(imageVector = Icons.Default.QrCodeScanner, contentDescription = "Scan Price")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan OCR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        // Notes Field
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Internal Notes") },
                            maxLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonTeal,
                                unfocusedBorderColor = SlateBorder,
                                focusedLabelColor = NeonTeal,
                                unfocusedLabelColor = SlateTextMuted,
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_input_notes")
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("form_cancel_button")
                        ) {
                            Text("CANCEL", color = CoralAccent, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val hasNameError = name.isBlank()
                                val hasSkuError = sku.isBlank()
                                val parsedPrice = priceText.toDoubleOrNull()
                                val hasPriceError = parsedPrice == null || parsedPrice < 0

                                nameError = hasNameError
                                skuError = hasSkuError
                                priceError = hasPriceError

                                 if (!hasNameError && !hasSkuError && !hasPriceError) {
                                    onSave(name, sku, category, quantity, parsedPrice!!, notes)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonTeal,
                                contentColor = SlateDark
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("form_save_button")
                        ) {
                            Text("SAVE ITEM", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
