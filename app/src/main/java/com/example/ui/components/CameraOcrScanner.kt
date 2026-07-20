@file:OptIn(com.google.accompanist.permissions.ExperimentalPermissionsApi::class)
package com.example.ui.components

import android.Manifest
import android.content.Context
import android.util.Log
import kotlin.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.theme.NeonTeal
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.SlateDark
import com.example.ui.theme.SlateSurface
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.Executors
import kotlin.random.Random

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraOcrScanner(
    onPriceSelected: (Double) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateDark)
            .testTag("camera_ocr_scanner_root")
    ) {
        if (cameraPermissionState.status.isGranted) {
            CameraPreviewAndScanner(
                onPriceSelected = onPriceSelected,
                onClose = onClose
            )
        } else {
            PermissionDeniedView(
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onClose = onClose
            )
        }
    }
}

@Composable
fun CameraPreviewAndScanner(
    onPriceSelected: (Double) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    
    var detectedPrices by remember { mutableStateOf<List<Double>>(emptyList()) }
    var isCameraActive by remember { mutableStateOf(true) }

    // Clean up Executor
    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isCameraActive) {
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

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also {
                                    it.setAnalyzer(cameraExecutor, PriceOcrAnalyzer { prices ->
                                        if (prices.isNotEmpty()) {
                                            // Update UI on main thread
                                            val currentList = detectedPrices.toMutableSet()
                                            currentList.addAll(prices)
                                            detectedPrices = currentList.toList().take(8)
                                        }
                                    })
                                }

                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                imageAnalysis
                            )
                        } catch (e: Exception) {
                            Log.e("CameraOcrScanner", "Use case binding failed", e)
                            // On virtual environments, binding may fail. Let user know, but let simulation run.
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Stunning Dark/Translucent Mask Overlay with Target Reticle
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
        ) {
            // Target Reticle Box
            Box(
                modifier = Modifier
                    .size(280.dp, 160.dp)
                    .align(Alignment.Center)
                    .border(2.dp, NeonTeal, RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.2f))
            ) {
                // Focus Corners
                Text(
                    text = "ALIGN PRICE TAG HERE",
                    color = NeonTeal,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Top Navigation and Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    .testTag("close_scanner_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close Scanner",
                    tint = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PRICE OCR SCANNER",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Point camera at label with decimal price",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Simple Spacer to keep title centered
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Simulation Option (Crucial for testing on virtual cameras/emulators)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 100.dp)
        ) {
            Button(
                onClick = {
                    val simulatedPrices = listOf(
                        4.99, 12.50, 19.99, 24.95, 39.00, 49.99, 129.99, 1.49
                    ).shuffled().take(Random.nextInt(1, 3))
                    val currentList = detectedPrices.toMutableSet()
                    currentList.addAll(simulatedPrices)
                    detectedPrices = currentList.toList().take(8)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralAccent.copy(alpha = 0.85f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.testTag("simulate_ocr_detection_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Simulate",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simulate Tag Detect", fontSize = 12.sp)
            }
        }

        // Bottom Results Panel
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateSurface.copy(alpha = 0.95f)),
                shape = RoundedCornerShape(24.dp),
                border = borderStroke(1.dp, NeonTeal.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "DETECTED PRICE CANDIDATES",
                        color = NeonTeal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (detectedPrices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Scanning live feed for pricing numbers...\n(e.g. 19.99, $4.50)",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(detectedPrices) { price ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(NeonTeal.copy(alpha = 0.15f))
                                        .border(
                                            width = 1.5.dp,
                                            color = NeonTeal,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onPriceSelected(price) }
                                        .padding(horizontal = 18.dp, vertical = 10.dp)
                                        .testTag("price_chip_${price.toString().replace(".", "_")}")
                                ) {
                                    Text(
                                        text = "$${String.format("%.2f", price)}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Tap on a price to select and import it",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PermissionDeniedView(
    onRequestPermission: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = "Camera Required",
            tint = CoralAccent,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Camera Permission Required",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "This application needs camera access to perform on-device OCR price scanning.",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(containerColor = NeonTeal, contentColor = SlateDark),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("request_permission_button")
        ) {
            Text("Grant Camera Permission", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(
            onClick = onClose,
            modifier = Modifier.testTag("cancel_permission_button")
        ) {
            Text("Cancel and Enter Manually", color = Color.White.copy(alpha = 0.8f))
        }
    }
}

// Custom Helper for safe BorderStroke in Compose
fun borderStroke(width: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color): androidx.compose.foundation.BorderStroke {
    return androidx.compose.foundation.BorderStroke(width, color)
}

// Price recognition Frame Analyzer utilizing Google ML Kit Vision Text recognition
class PriceOcrAnalyzer(
    private val onPricesDetected: (List<Double>) -> Unit
) : ImageAnalysis.Analyzer {

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val prices = extractPricesFromText(visionText.text)
                    if (prices.isNotEmpty()) {
                        onPricesDetected(prices)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("PriceOcrAnalyzer", "OCR Processing failed", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun extractPricesFromText(text: String): List<Double> {
        // Look for expressions like 19.99, 4.50, $24.95, £10.00
        val regex = """[$\u00A3\u20AC\u00A5]?\s*(\d+\.\d{2})\b""".toRegex()
        return regex.findAll(text).mapNotNull { matchResult ->
            matchResult.groupValues[1].toDoubleOrNull()
        }.distinct().toList()
    }
}
