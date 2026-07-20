@file:OptIn(ExperimentalLayoutApi::class, ExperimentalPermissionsApi::class)
package com.example.ui

import android.Manifest
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AuthUser
import com.example.data.BarcodeLookupService
import com.example.data.InventoryItem
import com.example.ui.components.borderStroke
import com.example.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Composable
fun MainScreen(viewModel: InventoryViewModel) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = {
            fadeIn() togetherWith fadeOut()
        },
        label = "AuthGate"
    ) { user ->
        if (user == null) {
            GmailLoginScreen(viewModel = viewModel)
        } else {
            InventoryDashboardScreen(viewModel = viewModel, currentUser = user)
        }
    }
}

/**
 * GATED SECURITY: Sleek "Sign in with Google" screen prompting Gmail credentials
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GmailLoginScreen(viewModel: InventoryViewModel) {
    var emailInput by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var isAuthenticating by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDark)
            .testTag("login_screen_root"),
        contentAlignment = Alignment.Center
    ) {
        // Gradient decorative backdrops
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonEmerald.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        radius = 1200f
                    )
                )
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .testTag("login_card"),
            colors = CardDefaults.cardColors(containerColor = SlateSurface),
            border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Main Logo Designed by Umer
                StylizedULogo(
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("login_app_logo")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "UNIFIED INVENTORY",
                    color = OffWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.SansSerif
                )

                Text(
                    text = "Cloud Synchronization & Barcode OCR\nDesigned by Umer",
                    color = SlateTextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Gmail Input Field
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = {
                        emailInput = it
                        emailError = null
                    },
                    label = { Text("Gmail Address") },
                    placeholder = { Text("username@gmail.com") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Mail,
                            contentDescription = "Mail Icon",
                            tint = if (emailError != null) CoralAccent else SlateTextMuted
                        )
                    },
                    isError = emailError != null,
                    supportingText = {
                        if (emailError != null) {
                            Text(text = emailError!!, color = CoralAccent)
                        } else {
                            Text(text = "Must be a valid Gmail account", color = SlateTextMuted)
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonEmerald,
                        unfocusedBorderColor = SlateBorder,
                        focusedLabelColor = NeonEmerald,
                        unfocusedLabelColor = SlateTextMuted,
                        focusedTextColor = OffWhite,
                        unfocusedTextColor = OffWhite,
                        errorBorderColor = CoralAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gmail_input_field")
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Action: Sign in with Google Button
                Button(
                    onClick = {
                        val email = emailInput.trim()
                        if (email.isEmpty()) {
                            emailError = "Please enter your Gmail address."
                        } else if (!email.endsWith("@gmail.com") && !email.contains("@")) {
                            emailError = "Please enter a valid Gmail address."
                        } else {
                            isAuthenticating = true
                            viewModel.signInWithGmail(email) { success, errorMsg ->
                                isAuthenticating = false
                                if (!success) {
                                    emailError = errorMsg ?: "Sign-in failed. Please try again."
                                }
                            }
                        }
                    },
                    enabled = !isAuthenticating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = SlateDark,
                        disabledContainerColor = NeonEmerald.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_signin_button")
                ) {
                    if (isAuthenticating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = SlateDark,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            // High-polish Custom Google G Badge
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(Color.White, CircleShape)
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "G",
                                    color = Color(0xFF4285F4),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "SIGN IN WITH GOOGLE",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }

                Text(
                    text = "Gated access linked directly to Firebase Cloud storage. Your data is isolated per authenticated user UID.",
                    color = SlateTextMuted,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

/**
 * THE MAIN UNIFIED INVENTORY DASHBOARD
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryDashboardScreen(viewModel: InventoryViewModel, currentUser: AuthUser) {
    val items by viewModel.filteredItems.collectAsStateWithLifecycle()
    val allItems by viewModel.allItems.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val showAlertsOnly by viewModel.showAlertsOnly.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()

    // Ingest form state
    var formName by remember { mutableStateOf("") }
    var formSku by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf("Electronics") }
    var formQuantity by remember { mutableStateOf(1) }
    var formPriceText by remember { mutableStateOf("") }
    var formNotes by remember { mutableStateOf("") }

    // Error states
    var nameError by remember { mutableStateOf(false) }
    var skuError by remember { mutableStateOf(false) }
    var priceError by remember { mutableStateOf(false) }

    // State to track editing
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }

    // Camera scanner state
    var isScannerActive by remember { mutableStateOf(false) }
    var scanTargetField by remember { mutableStateOf("SKU") }
    var isLookupInProgress by remember { mutableStateOf(false) }

    val categories = listOf("Electronics", "Mobile Phones", "Apparel", "Groceries", "Home & Kitchen", "Office", "Others")

    // Stats calculations
    val totalUniqueItems = allItems.size
    val totalValuation = allItems.sumOf { it.price * it.quantity }
    val lowStockCount = allItems.count { it.quantity <= 5 }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDark)
            .testTag("dashboard_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StylizedULogo(
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("app_logo_u")
                    )

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "UNIFIED INVENTORY",
                                color = OffWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.SansSerif
                            )
                            // Cloud status pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (currentUser.isSimulated) SlateBorder.copy(alpha = 0.5f)
                                        else NeonEmerald.copy(alpha = 0.15f)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (currentUser.isSimulated) "SANDBOX" else "CLOUD LIVE",
                                    color = if (currentUser.isSimulated) SlateTextMuted else NeonEmerald,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "User: ${currentUser.email}",
                            color = SlateTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Log out action button
                IconButton(
                    onClick = { viewModel.signOut() },
                    modifier = Modifier
                        .background(SlateSurface, CircleShape)
                        .border(1.dp, SlateBorder.copy(alpha = 0.2f), CircleShape)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = CoralAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Outer list container holding the form, filters, stats, and records
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Item 1: Metrics Panels
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stat_total_items"),
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("TOTAL SKUS", color = SlateTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("$totalUniqueItems", color = OffWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("stat_valuation"),
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("TOTAL PORTFOLIO VALUE", color = SlateTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$${String.format("%,.2f", totalValuation)}",
                                    color = NeonEmerald,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.showAlertsOnly.value = !showAlertsOnly }
                                .testTag("stat_alerts"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (showAlertsOnly) CoralAccent.copy(alpha = 0.15f) else SlateSurface
                            ),
                            border = borderStroke(
                                width = 1.dp,
                                color = if (showAlertsOnly) CoralAccent else SlateBorder.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("STOCK ALERTS", color = if (showAlertsOnly) CoralAccent else SlateTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$lowStockCount Low",
                                    color = if (lowStockCount > 0) CoralAccent else OffWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Item 2: THE CLOUD INGEST INPUT CARD (FORM)
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 16.dp)
                            .testTag("ingest_form_card"),
                        colors = CardDefaults.cardColors(containerColor = SlateSurface),
                        border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (editingItem != null) Icons.Default.EditNote else Icons.Default.AddBox,
                                        contentDescription = null,
                                        tint = NeonEmerald
                                    )
                                    Text(
                                        text = if (editingItem != null) "EDIT CLOUD RECORD" else "INGEST NEW CLOUD RECORD",
                                        color = OffWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                if (editingItem != null) {
                                    Text(
                                        text = "Cancel Edit",
                                        color = CoralAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clickable {
                                                editingItem = null
                                                formName = ""
                                                formSku = ""
                                                formQuantity = 1
                                                formPriceText = ""
                                                formNotes = ""
                                                nameError = false
                                                skuError = false
                                                priceError = false
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Scanner Feed Anchor
                            AnimatedVisibility(
                                visible = isScannerActive,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                        .background(Color.Black, RoundedCornerShape(12.dp))
                                        .border(1.dp, NeonEmerald, RoundedCornerShape(12.dp))
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "LIVE CAMERA FEED (${scanTargetField} SCAN)",
                                            color = NeonEmerald,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Close Scanner",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable { isScannerActive = false }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    ) {
                                        CameraScannerAndroidView(
                                            modifier = Modifier.fillMaxSize(),
                                            onBarcodeScanned = { code ->
                                                if (scanTargetField == "SKU") {
                                                    formSku = code
                                                    skuError = false
                                                    isScannerActive = false
                                                    isLookupInProgress = true
                                                    coroutineScope.launch {
                                                        try {
                                                            val lookupResult = BarcodeLookupService.lookup(code)
                                                            formName = lookupResult.name
                                                            formCategory = lookupResult.category
                                                            formNotes = lookupResult.notes
                                                        } catch (e: Exception) {
                                                            Log.e("MainScreen", "Scan lookup failure", e)
                                                        } finally {
                                                            isLookupInProgress = false
                                                        }
                                                    }
                                                }
                                            },
                                            onPriceOcrScanned = { priceVal ->
                                                if (scanTargetField == "PRICE") {
                                                    formPriceText = String.format("%.2f", priceVal)
                                                    priceError = false
                                                    isScannerActive = false
                                                }
                                            }
                                        )

                                        // Scanning overlay visual
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .border(1.dp, Color.White.copy(alpha = 0.15f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(200.dp, 100.dp)
                                                    .align(Alignment.Center)
                                                    .border(2.dp, NeonEmerald, RoundedCornerShape(8.dp))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(2.dp)
                                                        .background(NeonEmerald)
                                                        .align(Alignment.Center)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Simulation control
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                if (scanTargetField == "SKU") {
                                                    val randomSkus = listOf("4901301036437", "0737628064502", "8801234567890", "1901991234562")
                                                    val selectedSku = randomSkus.random()
                                                    formSku = selectedSku
                                                    skuError = false
                                                    isScannerActive = false
                                                    isLookupInProgress = true
                                                    coroutineScope.launch {
                                                        val lookupResult = BarcodeLookupService.lookup(selectedSku)
                                                        formName = lookupResult.name
                                                        formCategory = lookupResult.category
                                                        formNotes = lookupResult.notes
                                                        isLookupInProgress = false
                                                    }
                                                } else {
                                                    val randomPrice = (2..120).random() + 0.99
                                                    formPriceText = String.format("%.2f", randomPrice)
                                                    priceError = false
                                                    isScannerActive = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = SlateDark),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("SIMULATE SCAN SUCCESS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (isLookupInProgress) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                        .background(NeonEmerald.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                        .border(1.dp, NeonEmerald.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), color = NeonEmerald, strokeWidth = 2.dp)
                                    Text("Resolving product barcode via OpenFoodFacts API...", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            // Product Name
                            OutlinedTextField(
                                value = formName,
                                onValueChange = {
                                    formName = it
                                    nameError = it.isBlank()
                                },
                                label = { Text("Product Name") },
                                isError = nameError,
                                supportingText = { if (nameError) Text("Name field is required", color = CoralAccent) else null },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonEmerald,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedLabelColor = NeonEmerald,
                                    unfocusedLabelColor = SlateTextMuted,
                                    focusedTextColor = OffWhite,
                                    unfocusedTextColor = OffWhite
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("form_input_name")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // SKU / Barcode Field
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = formSku,
                                    onValueChange = {
                                        formSku = it.uppercase()
                                        skuError = it.isBlank()
                                    },
                                    label = { Text("SKU / Barcode") },
                                    isError = skuError,
                                    supportingText = { if (skuError) Text("SKU is required", color = CoralAccent) else null },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonEmerald,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedLabelColor = NeonEmerald,
                                        unfocusedLabelColor = SlateTextMuted,
                                        focusedTextColor = OffWhite,
                                        unfocusedTextColor = OffWhite
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("form_input_sku")
                                )

                                IconButton(
                                    onClick = {
                                        scanTargetField = "SKU"
                                        isScannerActive = !isScannerActive
                                    },
                                    modifier = Modifier
                                        .background(SlateDark, RoundedCornerShape(10.dp))
                                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                        .size(56.dp)
                                        .testTag("sku_scan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan SKU Barcode",
                                        tint = NeonEmerald
                                    )
                                }
                            }

                            // Trigger simulator lookup
                            Text(
                                text = "Tap to auto-simulate SKU code detection & background lookup",
                                color = NeonEmerald.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable {
                                        val randomCodes = listOf("4901301036437", "0737628064502", "8801234567890", "1901991234562")
                                        val picked = randomCodes.random()
                                        formSku = picked
                                        skuError = false
                                        isLookupInProgress = true
                                        coroutineScope.launch {
                                            val lookup = BarcodeLookupService.lookup(picked)
                                            formName = lookup.name
                                            formCategory = lookup.category
                                            formNotes = lookup.notes
                                            isLookupInProgress = false
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Category selector chips
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("Category", color = SlateTextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(categories) { cat ->
                                        val isSelected = formCategory == cat
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isSelected) NeonEmerald else SlateDark)
                                                .border(1.dp, if (isSelected) NeonEmerald else SlateBorder, RoundedCornerShape(8.dp))
                                                .clickable { formCategory = cat }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag("category_chip_$cat")
                                        ) {
                                            Text(
                                                text = cat,
                                                color = if (isSelected) SlateDark else OffWhite,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Quantity & Price
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .background(SlateDark, RoundedCornerShape(10.dp))
                                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Qty", color = SlateTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { if (formQuantity > 0) formQuantity-- },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = OffWhite, modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = formQuantity.toString(),
                                            color = OffWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { formQuantity++ },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = OffWhite, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.weight(1.3f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = formPriceText,
                                        onValueChange = {
                                            formPriceText = it
                                            priceError = it.toDoubleOrNull() == null || it.toDouble() < 0
                                        },
                                        label = { Text("Price ($)") },
                                        isError = priceError,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = NeonEmerald,
                                            unfocusedBorderColor = SlateBorder,
                                            focusedLabelColor = NeonEmerald,
                                            unfocusedLabelColor = SlateTextMuted,
                                            focusedTextColor = OffWhite,
                                            unfocusedTextColor = OffWhite
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("form_input_price")
                                    )

                                    IconButton(
                                        onClick = {
                                            scanTargetField = "PRICE"
                                            isScannerActive = !isScannerActive
                                        },
                                        modifier = Modifier
                                            .background(SlateDark, RoundedCornerShape(10.dp))
                                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                                            .size(56.dp)
                                            .testTag("price_scan_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = "Scan Price Tag",
                                            tint = NeonEmerald
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Notes
                            OutlinedTextField(
                                value = formNotes,
                                onValueChange = { formNotes = it },
                                label = { Text("Internal Notes") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonEmerald,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedLabelColor = NeonEmerald,
                                    unfocusedLabelColor = SlateTextMuted,
                                    focusedTextColor = OffWhite,
                                    unfocusedTextColor = OffWhite
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // ACTION BUTTON: Swap local db for Cloud Firestore update
                            Button(
                                onClick = {
                                    val isNameBlank = formName.isBlank()
                                    val isSkuBlank = formSku.isBlank()
                                    val parsedPrice = formPriceText.toDoubleOrNull()
                                    val isPriceInvalid = parsedPrice == null || parsedPrice < 0

                                    nameError = isNameBlank
                                    skuError = isSkuBlank
                                    priceError = isPriceInvalid

                                    if (!isNameBlank && !isSkuBlank && !isPriceInvalid) {
                                        val activeItem = editingItem
                                        if (activeItem != null) {
                                            viewModel.updateItem(
                                                id = activeItem.id,
                                                name = formName,
                                                sku = formSku,
                                                category = formCategory,
                                                quantity = formQuantity,
                                                price = parsedPrice!!,
                                                notes = formNotes,
                                                dateAdded = activeItem.dateAdded
                                            )
                                            editingItem = null
                                        } else {
                                            viewModel.insertItem(
                                                name = formName,
                                                sku = formSku,
                                                category = formCategory,
                                                quantity = formQuantity,
                                                price = parsedPrice!!,
                                                notes = formNotes
                                            )
                                        }

                                        // Clear out form fields
                                        formName = ""
                                        formSku = ""
                                        formQuantity = 1
                                        formPriceText = ""
                                        formNotes = ""
                                        nameError = false
                                        skuError = false
                                        priceError = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonEmerald,
                                    contentColor = SlateDark
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("form_save_button")
                            ) {
                                Icon(
                                    imageVector = if (editingItem != null) Icons.Default.CloudSync else Icons.Default.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (editingItem != null) "UPDATE IN CLOUD FIRESTORE" else "SAVE TO CLOUD FIRESTORE",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }

                // Item 3: Search Bar
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 12.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.searchQuery.value = it },
                            placeholder = { Text("Search item name or SKU...", color = SlateTextMuted) },
                            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search icon", tint = SlateTextMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SlateSurface,
                                unfocusedContainerColor = SlateSurface,
                                focusedBorderColor = NeonEmerald,
                                unfocusedBorderColor = SlateBorder,
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_text_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Category quick filter bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val listFilters = listOf("All") + categories
                            listFilters.forEach { category ->
                                val isSelected = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) NeonEmerald else SlateSurface)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) NeonEmerald else SlateBorder.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.selectedCategory.value = category }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("category_filter_$category")
                                ) {
                                    Text(
                                        text = category,
                                        color = if (isSelected) SlateDark else OffWhite,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Item 4: Active Records Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ACTIVE CLOUD RECORDS (${items.size})",
                            color = SlateTextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            text = "Sort: ${sortOrder.name}",
                            color = NeonEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                val nextSort = when (sortOrder) {
                                    SortType.DATE_ADDED -> SortType.NAME
                                    SortType.NAME -> SortType.QUANTITY
                                    SortType.QUANTITY -> SortType.PRICE
                                    SortType.PRICE -> SortType.DATE_ADDED
                                }
                                viewModel.sortOrder.value = nextSort
                            }
                        )
                    }
                }

                // Item 5: Records listing
                if (items.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            colors = CardDefaults.cardColors(containerColor = SlateSurface),
                            border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = SlateTextMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (showAlertsOnly) "No critical stock alerts" else "Your Cloud Inventory is empty",
                                    color = OffWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Populate the ingest card above with stock parameters to track Cloud Firestore entries.",
                                    color = SlateTextMuted,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        InventoryRowItem(
                            item = item,
                            onEditClick = {
                                editingItem = item
                                formName = item.name
                                formSku = item.sku
                                formCategory = item.category
                                formQuantity = item.quantity
                                formPriceText = String.format("%.2f", item.price)
                                formNotes = item.notes
                            },
                            onDeleteClick = {
                                viewModel.deleteItem(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryRowItem(
    item: InventoryItem,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
            .clickable { onEditClick() }
            .testTag("inventory_item_${item.id}"),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = borderStroke(1.dp, SlateBorder.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(getCategoryTagColor(item.category).copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.category.uppercase(),
                            color = getCategoryTagColor(item.category),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = item.sku,
                        color = SlateTextMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.name,
                    color = OffWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.notes.isNotBlank()) {
                    Text(
                        text = item.notes,
                        color = SlateTextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val (statusText, statusColor) = when {
                        item.quantity == 0 -> "OUT OF STOCK" to CoralAccent
                        item.quantity <= 5 -> "LOW STOCK (${item.quantity} Left)" to CoralAccent.copy(alpha = 0.85f)
                        else -> "IN STOCK (${item.quantity} Units)" to NeonEmerald
                    }

                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(statusColor, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = "$${String.format("%.2f", item.price)}",
                    color = OffWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(32.dp)
                        .background(SlateDark, RoundedCornerShape(6.dp))
                        .testTag("delete_item_icon_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Purge entry",
                        tint = CoralAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CameraScannerAndroidView(
    modifier: Modifier = Modifier,
    onBarcodeScanned: (String) -> Unit,
    onPriceOcrScanned: (Double) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview
                    )
                } catch (e: Exception) {
                    Log.e("CameraScannerView", "Camera use cases binding failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = modifier
    )
}

private fun getCategoryTagColor(category: String): Color {
    return when (category.lowercase()) {
        "electronics" -> Color(0xFF60A5FA)
        "mobile phones" -> Color(0xFFF43F5E)
        "apparel" -> Color(0xFFC084FC)
        "groceries" -> Color(0xFF00FF87)
        "home & kitchen" -> Color(0xFFFBBF24)
        "office" -> Color(0xFF22D3EE)
        else -> Color(0xFF94A3B8)
    }
}

@Composable
fun StylizedULogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                color = SlateSurface,
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        NeonEmerald.copy(alpha = 0.5f),
                        Color(0xFF10B981).copy(alpha = 0.5f)
                    )
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val strokeWidth = width * 0.22f
            val padding = strokeWidth / 2f

            val path = Path().apply {
                moveTo(padding, padding)
                lineTo(padding, height - width / 2f)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(
                        left = padding,
                        top = height - (width - padding * 2f) - padding,
                        right = width - padding,
                        bottom = height - padding
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                lineTo(width - padding, padding)
            }

            val gradient = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF00FF87),
                    Color(0xFF10B981)
                )
            )

            drawPath(
                path = path,
                brush = gradient,
                style = Stroke(
                    width = strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
