package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.background.EquationOcrProcessor
import com.example.math.ExpressionEngine
import com.example.math.RelationParseResult
import com.example.math.ScannedEquationKind
import com.example.math.ScannerTarget
import com.example.ui.ScannerUiState
import com.example.ui.theme.DarkOutlineVariant
import com.example.ui.theme.DarkOnSurface
import com.example.ui.theme.DarkOnSurfaceVariant
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkPrimaryContainer
import com.example.ui.theme.DarkSurfaceContainer
import com.example.ui.theme.DarkSurfaceContainerLow
import com.example.ui.theme.DarkSurfaceContainerLowest
import com.example.ui.theme.LightOnPrimary
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private data class ScannerSamplePreset(
    val displayLabel: String,
    val ocrPayload: String,
)

private val textbookSamples = listOf(
    ScannerSamplePreset("y ≤ x² − 2", "y ≤ x² − 2"),
    ScannerSamplePreset("x² + y² < 9", "x² + y² < 9"),
    ScannerSamplePreset("y = v₀sinθ·t − ½gt²", "y = v₀sinθ·t − ½gt²"),
    ScannerSamplePreset("V(r) = kq / r", "V(r) = kq / r"),
    ScannerSamplePreset("N(t) = N₀e⁻ˡᵗ", "N(t) = N₀e^(-λt)"),
    ScannerSamplePreset("z = sin(x)cos(y)", "z = sin(x)cos(y)"),
    ScannerSamplePreset("sin²(x) + cos(2x)", "f(x) = sin²(x) + cos(2x)"),
    ScannerSamplePreset("e⁻⁰·²ˣsin(3x)", "y = exp(-0.2*x)*sin(3x)"),
)

@Composable
fun EquationScannerOverlay(
    scannerState: ScannerUiState,
    onClose: () -> Unit,
    onToggleFlash: () -> Unit,
    onRetake: () -> Unit,
    onLiveHintChange: (String?) -> Unit,
    onScanSample: (String) -> Unit,
    onCaptureBitmap: (Bitmap) -> Unit,
    onPickPhotoUri: (Uri) -> Unit,
    onSelectCandidate: (Int) -> Unit,
    onUpdateEditedExpression: (String) -> Unit,
    onApplyEquation: (addAsNewCurve: Boolean) -> Unit,
    onOpenIn3D: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = true) {
        onClose()
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUnavailable by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickPhotoUri(uri)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(scannerState.flashEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(scannerState.flashEnabled)
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var lastLiveScanMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(hasCameraPermission, lifecycleOwner) {
        if (!hasCameraPermission) {
            onDispose { }
        } else {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val listener = Runnable {
                try {
                    val provider = providerFuture.get()
                    cameraProviderRef = provider

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        val now = System.currentTimeMillis()
                        if (now - lastLiveScanMs < 950L || scannerState.isProcessing || scannerState.hasResult) {
                            imageProxy.close()
                            return@setAnalyzer
                        }
                        lastLiveScanMs = now
                        val bitmap = try {
                            EquationOcrProcessor.imageProxyToUprightBitmap(imageProxy)
                        } finally {
                            imageProxy.close()
                        }
                        if (bitmap != null) {
                            coroutineScope.launch(Dispatchers.Default) {
                                val outcome = EquationOcrProcessor.recognizeFromBitmap(
                                    bitmap = bitmap,
                                    cropCenterRoi = true,
                                    allowFallbackPasses = false,
                                )
                                onLiveHintChange(outcome.candidates.firstOrNull()?.expression)
                            }
                        }
                    }

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        capture,
                        analysis,
                    )
                    imageCapture = capture
                    boundCamera = camera
                    cameraUnavailable = false
                } catch (_: Exception) {
                    cameraUnavailable = true
                    imageCapture = null
                    boundCamera = null
                }
            }
            providerFuture.addListener(listener, mainExecutor)

            onDispose {
                runCatching { cameraProviderRef?.unbindAll() }
                boundCamera = null
                imageCapture = null
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scanner_beam")
    val beamFraction by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beam_fraction",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkSurfaceContainerLowest)
            .safeDrawingPadding()
            .testTag("equation_scanner_overlay"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Camera Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScannerCircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_back),
                    active = false,
                    onClick = onClose,
                    testTag = "scanner_close_button",
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.scanner_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = DarkOnSurface,
                    )
                    Text(
                        text = stringResource(R.string.scanner_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = DarkOnSurfaceVariant,
                    )
                }

                ScannerCircleIconButton(
                    icon = if (scannerState.flashEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = "Toggle flash",
                    active = scannerState.flashEnabled,
                    onClick = onToggleFlash,
                    testTag = "scanner_flash_button",
                )
            }

            // Middle Scrollable Content (Viewfinder + Samples + Result)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 4:3 Viewfinder Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(DarkSurfaceContainerLow)
                        .border(1.dp, DarkOutlineVariant, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasCameraPermission && !cameraUnavailable) {
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (scannerState.liveHintExpression != null && !scannerState.isProcessing && !scannerState.hasResult) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DarkSurfaceContainerLowest.copy(alpha = 0.84f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(14.dp)
                                    .border(1.dp, DarkPrimary.copy(alpha = 0.55f), RoundedCornerShape(999.dp)),
                            ) {
                                val hint = scannerState.liveHintExpression.orEmpty()
                                val hintText = if (hint.contains('=') || hint.contains('<') || hint.contains('>')) {
                                    hint
                                } else {
                                    "f(x) = $hint"
                                }
                                Text(
                                    text = formatMathAnnotatedString(hintText),
                                    style = MonoSmallStyle,
                                    color = DarkOnSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    } else {
                        // Clean fallback when camera permission is denied or device has no hardware camera
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = stringResource(R.string.cd_scan_equation),
                                tint = DarkPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (!hasCameraPermission) {
                                    "Allow camera access or upload a book page photo to extract equations."
                                } else {
                                    "Camera preview unavailable on this device. Pick a textbook photo or tap a formula below."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = DarkOnSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!hasCameraPermission) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = DarkPrimaryContainer,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(role = Role.Button) { permissionLauncher.launch(Manifest.permission.CAMERA) }
                                            .testTag("scanner_grant_permission_button"),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.scanner_grant_camera),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LightOnPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DarkSurfaceContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .border(1.dp, DarkOutlineVariant, RoundedCornerShape(999.dp))
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button) {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("scanner_fallback_pick_photo"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.scanner_pick_photo),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DarkOnSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Corner Framing Brackets & Laser Sweep Beam
                    ScannerFramingOverlay(
                        beamFraction = beamFraction,
                        showBeam = !scannerState.isProcessing && !scannerState.hasResult,
                        bracketColor = DarkPrimary,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                    )

                    // Processing Scrim
                    if (scannerState.isProcessing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DarkSurfaceContainerLowest.copy(alpha = 0.88f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = DarkPrimary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = stringResource(R.string.scanner_processing),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkOnSurface,
                                )
                                if (scannerState.processingStep.isNotEmpty()) {
                                    Text(
                                        text = scannerState.processingStep,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DarkOnSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { scannerState.progress.coerceIn(0f, 1f) },
                                    color = DarkPrimary,
                                    trackColor = DarkSurfaceContainer,
                                    modifier = Modifier
                                        .width(196.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                            }
                        }
                    }
                }

                // Sample Quick-Test Strip (shown before result so student can test or compare)
                if (!scannerState.hasResult && !scannerState.isProcessing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        textbookSamples.forEachIndexed { idx, preset ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DarkSurfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, DarkOutlineVariant, RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) { onScanSample(preset.ocrPayload) }
                                    .testTag("scanner_sample_$idx"),
                            ) {
                                Text(
                                    text = preset.displayLabel,
                                    style = MonoSmallStyle,
                                    color = DarkOnSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // Error Banner (when no valid equation found or syntax edit fails)
                if (scannerState.errorMessage != null && !scannerState.isProcessing) {
                    var showErrorRaw by remember(scannerState.rawRecognizedText) { mutableStateOf(false) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = scannerState.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button, onClick = onRetake),
                                ) {
                                    Text(
                                        text = stringResource(R.string.scanner_retake),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onError,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            if (scannerState.rawRecognizedText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(role = Role.Button) { showErrorRaw = !showErrorRaw }
                                        .testTag("scanner_raw_ocr_toggle"),
                                ) {
                                    Text(
                                        text = if (showErrorRaw) "Hide Raw OCR" else "Show Raw OCR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                if (showErrorRaw) {
                                    Text(
                                        text = scannerState.rawRecognizedText,
                                        style = MonoSmallStyle,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Recognized Result Card + Multi-Equation Book Page Picker
                if (scannerState.hasResult && !scannerState.isProcessing) {
                    val selectedCandidate = scannerState.selectedCandidate
                    val isSurface3D = selectedCandidate?.kind == ScannedEquationKind.SURFACE_3D
                    val activeExpr = scannerState.editedExpression
                    val editValidationError = remember(activeExpr, isSurface3D) {
                        if (activeExpr.isBlank()) {
                            "Expression cannot be empty"
                        } else {
                            val checkExpr = if (isSurface3D) {
                                activeExpr.trim().replace(Regex("^z\\s*=\\s*", RegexOption.IGNORE_CASE), "")
                            } else {
                                activeExpr
                            }
                            (ExpressionEngine.parseRelation(checkExpr) as? RelationParseResult.Error)?.message
                        }
                    }
                    val formattedDisplay = remember(activeExpr, selectedCandidate) {
                        val trimmed = activeExpr.trim()
                        if (trimmed.contains("=") || trimmed.contains("<") || trimmed.contains(">")) {
                            trimmed
                        } else {
                            "f(x) = ${trimmed.ifEmpty { "…" }}"
                        }
                    }
                    val kindBadgeText = remember(selectedCandidate) {
                        if (selectedCandidate == null) {
                            null
                        } else if (selectedCandidate.kind == ScannedEquationKind.PHYSICS && !selectedCandidate.category.isNullOrBlank()) {
                            "${selectedCandidate.kind.badge} · ${selectedCandidate.category}"
                        } else {
                            selectedCandidate.kind.badge
                        }
                    }
                    var showRawOcr by remember(scannerState.rawRecognizedText) { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DarkSurfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DarkOutlineVariant, RoundedCornerShape(16.dp))
                            .testTag("scanner_result_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = stringResource(R.string.scanner_recognized),
                                        tint = DarkPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.scanner_recognized),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DarkPrimary,
                                    )
                                    if (kindBadgeText != null) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = DarkPrimaryContainer.copy(alpha = 0.24f),
                                            modifier = Modifier
                                                .border(1.dp, DarkPrimary.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                                                .testTag("scanner_kind_badge"),
                                        ) {
                                            Text(
                                                text = kindBadgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DarkPrimary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${selectedCandidate?.confidencePercent ?: 96}%",
                                    style = MonoSmallStyle,
                                    color = DarkOnSurfaceVariant,
                                )
                            }

                            // Variable mapping hint for physics / universal formulas
                            if (!selectedCandidate?.variableMappingNote.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = DarkSurfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, DarkPrimary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                        .testTag("scanner_mapping_note"),
                                ) {
                                    Text(
                                        text = "Mapped: ${selectedCandidate.variableMappingNote}",
                                        style = MonoSmallStyle,
                                        color = DarkPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            // Multi-Equation Picker (when OCR finds multiple equations on a book page)
                            if (scannerState.candidates.size > 1) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Pick an equation from page (${scannerState.candidates.size} found):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DarkOnSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        scannerState.candidates.forEachIndexed { idx, candidate ->
                                            val selected = idx == scannerState.selectedCandidateIndex
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) DarkPrimaryContainer else DarkSurfaceContainerLow,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .border(
                                                        1.dp,
                                                        if (selected) DarkPrimary else DarkOutlineVariant,
                                                        RoundedCornerShape(999.dp),
                                                    )
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable(role = Role.Button) { onSelectCandidate(idx) }
                                                    .testTag("scanner_candidate_$idx"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = candidate.kind.badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) LightOnPrimary.copy(alpha = 0.85f) else DarkPrimary,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        text = formatMathAnnotatedString(candidate.expression),
                                                        style = MonoSmallStyle,
                                                        color = if (selected) LightOnPrimary else DarkOnSurface,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Formatted preview + inline editor box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DarkSurfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, DarkOutlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    if (selectedCandidate != null &&
                                        selectedCandidate.displayExpression.isNotBlank() &&
                                        selectedCandidate.displayExpression.replace(" ", "") !=
                                            activeExpr.replace(" ", "")
                                    ) {
                                        Text(
                                            text = "Scanned: ${selectedCandidate.displayExpression}",
                                            style = MonoSmallStyle,
                                            color = DarkOnSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = formatMathAnnotatedString(formattedDisplay),
                                        style = MonoMediumStyle,
                                        color = DarkOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    BasicTextField(
                                        value = activeExpr,
                                        onValueChange = onUpdateEditedExpression,
                                        singleLine = true,
                                        textStyle = MonoSmallStyle.copy(color = DarkOnSurfaceVariant),
                                        cursorBrush = SolidColor(DarkPrimary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("scanner_result_input"),
                                        decorationBox = { inner ->
                                            if (activeExpr.isEmpty()) {
                                                Text(
                                                    text = "Edit equation if needed",
                                                    style = MonoSmallStyle,
                                                    color = DarkOnSurfaceVariant,
                                                )
                                            }
                                            inner()
                                        },
                                    )
                                }
                            }

                            if (editValidationError != null) {
                                Text(
                                    text = editValidationError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            // Collapsible raw OCR text preview
                            if (scannerState.rawRecognizedText.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = DarkSurfaceContainerLow,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) { showRawOcr = !showRawOcr }
                                            .testTag("scanner_raw_ocr_toggle"),
                                    ) {
                                        Text(
                                            text = if (showRawOcr) "Hide Raw OCR" else "View Raw OCR",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkOnSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                    if (showRawOcr) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = DarkSurfaceContainerLowest,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, DarkOutlineVariant, RoundedCornerShape(8.dp)),
                                        ) {
                                            Text(
                                                text = scannerState.rawRecognizedText,
                                                style = MonoSmallStyle,
                                                color = DarkOnSurfaceVariant,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Action Row: Retake + Plot/Insert (or Open in 3D Studio)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DarkSurfaceContainerLow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .border(1.dp, DarkOutlineVariant, RoundedCornerShape(999.dp))
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button, onClick = onRetake)
                                        .testTag("scanner_retake_button"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.scanner_retake),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = DarkOnSurface,
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DarkPrimaryContainer,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button, enabled = editValidationError == null) {
                                            if (isSurface3D) onOpenIn3D() else onApplyEquation(false)
                                        }
                                        .testTag("scanner_apply_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = when {
                                                isSurface3D -> "Open in 3D Studio"
                                                scannerState.target == ScannerTarget.HOME_TO_STUDIO ->
                                                    stringResource(R.string.scanner_plot_studio)
                                                else -> stringResource(R.string.scanner_insert_plot)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = LightOnPrimary,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = LightOnPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }

                            if (scannerState.target == ScannerTarget.ACTIVE_STUDIO_CURVE && !isSurface3D) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DarkSurfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .border(1.dp, DarkOutlineVariant, RoundedCornerShape(999.dp))
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button, enabled = editValidationError == null) {
                                            onApplyEquation(true)
                                        }
                                        .testTag("scanner_add_curve_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = DarkPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Add as New Curve in Studio",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DarkPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Camera Bar (Photo Picker, Shutter, Auto-Detect Info)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScannerCircleIconButton(
                    icon = Icons.Outlined.PhotoLibrary,
                    contentDescription = stringResource(R.string.scanner_pick_photo),
                    active = false,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    testTag = "scanner_gallery_button",
                )

                // Large Shutter Button
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .border(3.5.dp, LightOnPrimary, CircleShape)
                        .clickable(role = Role.Button, enabled = !scannerState.isProcessing) {
                            val cap = imageCapture
                            if (hasCameraPermission && !cameraUnavailable && cap != null) {
                                cap.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val bmp = try {
                                                EquationOcrProcessor.imageProxyToUprightBitmap(image)
                                            } finally {
                                                image.close()
                                            }
                                            if (bmp != null) {
                                                onCaptureBitmap(bmp)
                                            } else {
                                                onScanSample(
                                                    scannerState.liveHintExpression
                                                        ?: textbookSamples.first().ocrPayload
                                                )
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            onScanSample(
                                                scannerState.liveHintExpression
                                                    ?: textbookSamples.first().ocrPayload
                                            )
                                        }
                                    },
                                )
                            } else if (!hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                onScanSample(
                                    scannerState.liveHintExpression ?: textbookSamples.first().ocrPayload
                                )
                            }
                        }
                        .testTag("scanner_capture_button")
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(LightOnPrimary)
                    )
                }

                ScannerCircleIconButton(
                    icon = Icons.Outlined.AutoAwesome,
                    contentDescription = "Auto-detect book equation",
                    active = scannerState.liveHintExpression != null,
                    onClick = {
                        val expr = scannerState.liveHintExpression ?: textbookSamples.first().ocrPayload
                        onScanSample(expr)
                    },
                    testTag = "scanner_auto_hint_button",
                )
            }
        }
    }
}

@Composable
private fun ScannerCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (active) DarkPrimaryContainer else DarkSurfaceContainer)
            .border(1.dp, if (active) DarkPrimary else DarkOutlineVariant, CircleShape)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) LightOnPrimary else DarkOnSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ScannerFramingOverlay(
    beamFraction: Float,
    showBeam: Boolean,
    bracketColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val len = 24.dp.toPx()
        val stroke = 2.5.dp.toPx()
        val w = size.width
        val h = size.height

        // Top-left
        drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), strokeWidth = stroke, cap = StrokeCap.Round)
        // Top-right
        drawLine(bracketColor, Offset(w - len, 0f), Offset(w, 0f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(w, 0f), Offset(w, len), strokeWidth = stroke, cap = StrokeCap.Round)
        // Bottom-left
        drawLine(bracketColor, Offset(0f, h - len), Offset(0f, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(0f, h), Offset(len, h), strokeWidth = stroke, cap = StrokeCap.Round)
        // Bottom-right
        drawLine(bracketColor, Offset(w - len, h), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(bracketColor, Offset(w, h - len), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)

        if (showBeam) {
            val y = h * beamFraction
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, bracketColor, Color.Transparent),
                ),
                start = Offset(8.dp.toPx(), y),
                end = Offset(w - 8.dp.toPx(), y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
