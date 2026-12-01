package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.BarcodeClassification
import com.example.domain.BarcodePayloadAnalyzer
import com.example.domain.Carrier
import com.example.scanner.ZxingBarcodeAnalyzer
import com.example.ui.components.AppDarkBackground
import com.example.ui.components.AppTopBar
import com.example.ui.theme.AlmadarGreenEnd
import com.example.ui.theme.BarcodeCardStart
import com.example.ui.theme.LibyanaPinkEnd
import com.example.ui.theme.NavyBgDeep
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PrimaryCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.concurrent.Executors

@Composable
fun BarcodeScannerScreen(
    onBackClick: () -> Unit,
    onManualEntryClick: () -> Unit,
    onUseScannedCodeWithCarrier: (Carrier, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedOnce by remember { mutableStateOf(false) }
    var isScanningActive by remember { mutableStateOf(true) }
    var isTorchOn by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf(false) }
    var scannedClassification by remember { mutableStateOf<BarcodeClassification?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            isScanningActive = true
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !hasRequestedOnce) {
            hasRequestedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    hasCameraPermission = granted
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    isTorchOn = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    AppDarkBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AppTopBar(
                title = stringResource(R.string.scanner_screen_title),
                onBackClick = onBackClick,
                backTestTag = "scanner_back_button",
                trailingContent = {
                    if (hasCameraPermission && isScanningActive && scannedClassification == null && !cameraError) {
                        IconButton(
                            onClick = { isTorchOn = !isTorchOn },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("torch_toggle_button")
                                .clip(CircleShape)
                                .background(NavySurfaceElevated.copy(alpha = 0.75f))
                                .border(1.dp, NavyBorder.copy(alpha = 0.6f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isTorchOn) {
                                    Icons.Rounded.FlashlightOn
                                } else {
                                    Icons.Rounded.FlashlightOff
                                },
                                contentDescription = stringResource(R.string.scanner_torch_toggle),
                                tint = if (isTorchOn) BarcodeCardStart else TextPrimary
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            )

            if (!hasCameraPermission) {
                CameraPermissionDeniedContent(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onOpenSettings = {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(settingsIntent) }
                    },
                    onManualEntryClick = onManualEntryClick,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(NavySurface)
                        .border(1.dp, NavyBorder.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                ) {
                    if (cameraError) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = StatusError,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.scanner_camera_error),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        CameraBarcodePreview(
                            isScanningActive = isScanningActive && scannedClassification == null,
                            isTorchOn = isTorchOn,
                            onBarcodeDecoded = { rawText, formatName ->
                                val classification = BarcodePayloadAnalyzer.analyze(
                                    rawText = rawText,
                                    formatName = formatName
                                )
                                scannedClassification = classification
                                isScanningActive = false
                                isTorchOn = false
                            },
                            onCameraError = {
                                cameraError = true
                            }
                        )

                        ScannerViewfinderOverlay(
                            isScanningActive = isScanningActive && scannedClassification == null
                        )
                    }

                    // Status pill at top of preview
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(14.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NavyBgDeep.copy(alpha = 0.82f))
                            .border(1.dp, NavyBorder.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (isScanningActive && scannedClassification == null) {
                                stringResource(R.string.scanner_instruction)
                            } else {
                                stringResource(R.string.scanner_paused_notice)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Scanned result review card
                AnimatedVisibility(visible = scannedClassification != null) {
                    scannedClassification?.let { classification ->
                        ScannedResultReviewCard(
                            classification = classification,
                            onUseWithLibyana = {
                                onUseScannedCodeWithCarrier(
                                    Carrier.LIBYANA,
                                    classification.rawText
                                )
                            },
                            onUseWithAlmadar = {
                                onUseScannedCodeWithCarrier(
                                    Carrier.ALMADAR,
                                    classification.rawText
                                )
                            },
                            onRescan = {
                                scannedClassification = null
                                isScanningActive = true
                            }
                        )
                    }
                }

                // Bottom action controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (scannedClassification != null) {
                                scannedClassification = null
                                isScanningActive = true
                            } else {
                                isScanningActive = !isScanningActive
                                if (!isScanningActive) {
                                    isTorchOn = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScanningActive && scannedClassification == null) {
                                StatusError.copy(alpha = 0.9f)
                            } else {
                                PrimaryCyan
                            },
                            contentColor = NavyBgDeep
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("stop_scanning_button")
                    ) {
                        Icon(
                            imageVector = if (isScanningActive && scannedClassification == null) {
                                Icons.Rounded.PauseCircle
                            } else {
                                Icons.Rounded.PlayCircle
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isScanningActive && scannedClassification == null) {
                                stringResource(R.string.scanner_stop_button)
                            } else {
                                stringResource(R.string.scanner_resume_button)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onManualEntryClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_entry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.scanner_manual_entry_button),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraBarcodePreview(
    isScanningActive: Boolean,
    isTorchOn: Boolean,
    onBarcodeDecoded: (rawText: String, formatName: String) -> Unit,
    onCameraError: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var scanningActiveState by remember { mutableStateOf(isScanningActive) }
    scanningActiveState = isScanningActive

    val analyzer = remember {
        ZxingBarcodeAnalyzer(
            isScanningEnabled = { scanningActiveState },
            onBarcodeDecoded = { decoded ->
                mainExecutor.execute {
                    onBarcodeDecoded(decoded.rawText, decoded.formatName)
                }
            }
        )
    }

    LaunchedEffect(isScanningActive) {
        if (isScanningActive) {
            analyzer.resetDeduplication()
        }
    }

    LaunchedEffect(boundCamera, isTorchOn) {
        runCatching {
            val cam = boundCamera
            if (cam != null && cam.cameraInfo.hasFlashUnit()) {
                cam.cameraControl.enableTorch(isTorchOn)
            }
        }
    }

    DisposableEffect(lifecycleOwner, isScanningActive) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                provider = cameraProvider
                cameraProvider.unbindAll()

                if (!isScanningActive) {
                    boundCamera = null
                    return@Runnable
                }

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply {
                        setAnalyzer(analysisExecutor, analyzer)
                    }

                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
                boundCamera = camera
            } catch (_: Exception) {
                onCameraError()
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            runCatching {
                boundCamera?.cameraControl?.enableTorch(false)
                provider?.unbindAll()
            }
            boundCamera = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun ScannerViewfinderOverlay(isScanningActive: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val lineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line_progress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val boxWidth = size.width * 0.78f
        val boxHeight = size.height * 0.34f
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f

        // Subtle scrim outside frame
        drawRect(
            color = Color.Black.copy(alpha = 0.38f),
            size = Size(size.width, top)
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(0f, top + boxHeight),
            size = Size(size.width, size.height - (top + boxHeight))
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(0f, top),
            size = Size(left, boxHeight)
        )
        drawRect(
            color = Color.Black.copy(alpha = 0.38f),
            topLeft = Offset(left + boxWidth, top),
            size = Size(left, boxHeight)
        )

        drawRoundRect(
            color = if (isScanningActive) PrimaryCyan else StatusWarning,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = 4f)
        )

        if (isScanningActive) {
            val lineY = top + 16f + (boxHeight - 32f) * lineProgress
            drawLine(
                color = BarcodeCardStart,
                start = Offset(left + 16f, lineY),
                end = Offset(left + boxWidth - 16f, lineY),
                strokeWidth = 4f
            )
        }
    }
}

@Composable
private fun ScannedResultReviewCard(
    classification: BarcodeClassification,
    onUseWithLibyana: () -> Unit,
    onUseWithAlmadar: () -> Unit,
    onRescan: () -> Unit
) {
    val isNumeric = classification is BarcodeClassification.NumericCandidate
    val borderColor = if (isNumeric) StatusSuccess else StatusWarning

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(NavySurface)
            .border(1.dp, borderColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .testTag("scanner_result_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.QrCodeScanner,
                contentDescription = null,
                tint = borderColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.scanner_result_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "${stringResource(R.string.scanner_result_format_label)} ${classification.formatName}",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Always show raw decoded text as-is
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavySurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = classification.rawText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.testTag("scanned_raw_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (isNumeric) {
            Text(
                text = stringResource(R.string.scanner_result_numeric_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusSuccess
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.scanner_choose_carrier_label),
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUseWithLibyana,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LibyanaPinkEnd,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("use_scanned_libyana_button")
                ) {
                    Text(
                        text = stringResource(R.string.scanner_use_with_libyana),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onUseWithAlmadar,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlmadarGreenEnd,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("use_scanned_almadar_button")
                ) {
                    Text(
                        text = stringResource(R.string.scanner_use_with_almadar),
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.scanner_result_non_numeric_warning),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusWarning,
                modifier = Modifier.testTag("non_numeric_warning_text")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onRescan,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("rescan_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = PrimaryCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.scanner_rescan_button),
                color = PrimaryCyan,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CameraPermissionDeniedContent(
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onManualEntryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(NavySurfaceElevated)
                .border(1.dp, NavyBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = PrimaryCyan,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.scanner_permission_title),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.scanner_permission_body),
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryCyan,
                contentColor = NavyBgDeep
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("request_camera_permission_button")
        ) {
            Text(
                text = stringResource(R.string.scanner_permission_grant_button),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("open_app_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.scanner_permission_settings_button),
                color = TextPrimary,
                style = MaterialTheme.typography.labelLarge
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onManualEntryClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("manual_entry_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = BarcodeCardStart,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.scanner_manual_entry_button),
                color = BarcodeCardStart,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
