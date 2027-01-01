package com.m55posecamera.ui

import android.content.Intent
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.m55posecamera.ai.PoseTemplate
import com.m55posecamera.ai.SceneAnalyzer
import com.m55posecamera.camera.CameraExtensionType
import com.m55posecamera.camera.CaptureSpeedMode
import com.m55posecamera.camera.LensPreset
import com.m55posecamera.camera.M55CameraController
import com.m55posecamera.sensor.DeviceMotionTracker
import com.m55posecamera.ui.components.HardwareDiagnosticsSheet
import com.m55posecamera.ui.components.PoseLibrarySheet
import com.m55posecamera.ui.components.ProControlsPanel
import com.m55posecamera.ui.overlay.PoseThumbnailCanvas
import com.m55posecamera.ui.overlay.ViewfinderGuideOverlay
import com.m55posecamera.ui.theme.AccentCyan
import com.m55posecamera.ui.theme.AccentEmerald
import com.m55posecamera.ui.theme.AccentGold
import com.m55posecamera.ui.theme.CameraBlack
import com.m55posecamera.ui.theme.SurfaceDark
import com.m55posecamera.ui.theme.SurfaceElevated
import com.m55posecamera.ui.theme.TextPrimary
import com.m55posecamera.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    cameraController: M55CameraController,
    sceneAnalyzer: SceneAnalyzer,
    motionTracker: DeviceMotionTracker,
    isCameraReady: Boolean
) {
    val uiState by viewModel.uiState.collectAsState()
    val motionState by motionTracker.motionState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var focusTapPoint by remember { mutableStateOf<Offset?>(null) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var showOpacitySlider by remember { mutableStateOf(false) }

    // Auto-clear toast status banner after 2.6 seconds
    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2600)
            viewModel.clearStatus()
        }
    }

    // Auto-hide focus ring after 1.1 seconds
    LaunchedEffect(focusTapPoint) {
        if (focusTapPoint != null) {
            delay(1100)
            focusTapPoint = null
        }
    }

    // Rebind camera only when lens facing, extension, capture speed mode, or Pro toggle changes
    LaunchedEffect(
        isCameraReady,
        previewViewRef,
        uiState.activeLens.isFront,
        uiState.activeExtension,
        uiState.captureSpeedMode,
        uiState.proSettings.isProMode
    ) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!isCameraReady) return@LaunchedEffect

        sceneAnalyzer.resetSceneHistory()
        cameraController.bindCamera(
            lifecycleOwner = lifecycleOwner,
            previewView = pv,
            lensPreset = uiState.activeLens,
            extensionType = uiState.activeExtension,
            captureSpeedMode = uiState.captureSpeedMode,
            proSettings = uiState.proSettings,
            analyzer = sceneAnalyzer,
            onDiagnosticsUpdated = viewModel::onDiagnosticsUpdated,
            onZoomUpdated = viewModel::onZoomUpdated,
            onError = viewModel::showStatus
        )
    }

    // Smoothly change zoom when switching rear presets (0.6x / 1x / 2x) without rebinding!
    LaunchedEffect(uiState.activeLens) {
        if (!uiState.activeLens.isFront && isCameraReady) {
            val applied = cameraController.setZoomRatio(uiState.activeLens.targetZoom)
            viewModel.onZoomUpdated(applied)
        }
    }

    // Apply live Pro settings / OIS / Flash via Camera2 Interop without rebinding!
    LaunchedEffect(uiState.proSettings) {
        if (isCameraReady) {
            cameraController.applyProSettings(
                settings = uiState.proSettings,
                allowCamera2InteropOverrides = uiState.activeExtension == CameraExtensionType.NONE
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CameraBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // === 1. TOP UTILITY BAR ===
        TopCameraBar(
            flashMode = uiState.proSettings.flashMode,
            showGrid = uiState.showGrid,
            showLeveler = uiState.showLeveler,
            speedMode = uiState.captureSpeedMode,
            isPoseVisible = uiState.isPoseOverlayVisible,
            onCycleFlash = viewModel::cycleFlashMode,
            onToggleGrid = viewModel::toggleGrid,
            onToggleLeveler = viewModel::toggleLeveler,
            onToggleSpeed = viewModel::toggleCaptureSpeedMode,
            onTogglePose = viewModel::togglePoseOverlay,
            onOpenDiagnostics = { viewModel.setShowDiagnostics(true) }
        )

        // === 2. LIVE 4:3 FULL-SENSOR VIEWFINDER (MATCHES M55 5G 50MP NATIVE SENSOR) ===
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
                    .pointerInput(previewViewRef) {
                        detectTapGestures { offset ->
                            previewViewRef?.let { pv ->
                                focusTapPoint = offset
                                cameraController.tapToFocus(offset.x, offset.y, pv)
                            }
                        }
                    }
                    .pointerInput(uiState.zoomRatio) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            if (zoomChange != 1f) {
                                val nextZoom = cameraController.setZoomRatio(uiState.zoomRatio * zoomChange)
                                viewModel.onZoomUpdated(nextZoom)
                            }
                        }
                    }
            ) {
                // Hardware-accelerated SurfaceView Preview (Performance Mode for 60fps on Adreno 644)
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            previewViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Artistic Vector Pose Overlay + 3x3 Grid + Hardware Horizon Leveler
                ViewfinderGuideOverlay(
                    silhouetteType = uiState.selectedPose?.silhouetteType,
                    showPoseOverlay = uiState.isPoseOverlayVisible,
                    mirrored = uiState.isPoseMirrored,
                    opacity = uiState.poseOpacity,
                    showGrid = uiState.showGrid,
                    showLeveler = uiState.showLeveler,
                    motionState = motionState
                )

                // Tap-to-focus reticle
                focusTapPoint?.let { pt ->
                    val halfPx = with(density) { 28.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pt.x - halfPx).roundToInt(),
                                    (pt.y - halfPx).roundToInt()
                                )
                            }
                            .size(56.dp)
                            .border(2.dp, AccentGold, CircleShape)
                    )
                }

                // AI Smart Scene Detection Pill at top of viewfinder
                AiSceneBanner(
                    sceneText = uiState.sceneResult.sceneDisplayName,
                    inferenceMs = uiState.sceneResult.inferenceTimeMs,
                    suggestedExt = uiState.sceneResult.suggestedExtension,
                    activeExt = uiState.activeExtension,
                    availableExts = uiState.diagnostics.availableExtensions,
                    isSteady = motionState.isSteady,
                    oisActive = uiState.diagnostics.oisSupported && uiState.proSettings.oisEnabled,
                    onApplySuggestedExt = viewModel::applyAiSuggestedExtension,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp, start = 10.dp, end = 10.dp)
                )

                // Quick pose controls (Mirror + Opacity) on right edge when pose is visible
                if (uiState.isPoseOverlayVisible && uiState.selectedPose != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.48f))
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(
                            onClick = viewModel::toggleMirrorPose,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "Lật mẫu dáng",
                                tint = if (uiState.isPoseMirrored) AccentGold else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { showOpacitySlider = !showOpacitySlider },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Độ mờ khung dáng",
                                tint = if (showOpacitySlider) AccentGold else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom area inside viewfinder: Pose Coaching Tip + Opacity Slider + Lens Pills
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Optional Opacity Slider
                    AnimatedVisibility(visible = showOpacitySlider && uiState.isPoseOverlayVisible) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp)
                        ) {
                            Text("Độ rõ dáng", color = TextSecondary, fontSize = 11.sp)
                            Slider(
                                value = uiState.poseOpacity,
                                onValueChange = viewModel::setPoseOpacity,
                                valueRange = 0.2f..1.0f,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentGold,
                                    activeTrackColor = AccentGold
                                )
                            )
                        }
                    }

                    // Active Pose Coaching Tip Banner
                    val activePose = uiState.selectedPose
                    if (uiState.isPoseOverlayVisible && activePose != null && uiState.showPoseTipCard) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .clickable { viewModel.togglePoseTipCard() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activePose.name,
                                    color = AccentGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activePose.subjectTip,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }

                    // Lens selector pills (0.6x / 1x / 2x) when using rear cameras
                    if (!uiState.activeLens.isFront) {
                        LensSelectorRow(
                            activeLens = uiState.activeLens,
                            currentZoom = uiState.zoomRatio,
                            supportsUltraWide = uiState.diagnostics.supportsUltraWideZoom,
                            onSelectLens = viewModel::selectLens
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.6f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Camera trước 50MP Selfie",
                                color = AccentGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Brief white shutter flash animation
                androidx.compose.animation.AnimatedVisibility(
                    visible = showShutterFlash,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.45f))
                    )
                }

                // Toast status message
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.statusMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black.copy(alpha = 0.82f))
                            .border(1.dp, AccentGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = uiState.statusMessage.orEmpty(),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // === 3. COLLAPSIBLE PRO CONTROLS PANEL ===
        AnimatedVisibility(visible = uiState.proSettings.isProMode) {
            ProControlsPanel(
                settings = uiState.proSettings,
                diagnostics = uiState.diagnostics,
                onSettingsChanged = viewModel::updateProSettings,
                onResetPro = viewModel::resetProSettings,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // === 4. AI-SUGGESTED POSE CAROUSEL ===
        PoseSuggestionCarousel(
            poses = uiState.sceneResult.recommendedPoses,
            selectedPoseId = uiState.selectedPose?.id,
            isOverlayVisible = uiState.isPoseOverlayVisible,
            onSelectPose = { pose -> viewModel.selectPose(pose, applyCameraPreset = false) },
            onOpenLibrary = { viewModel.setShowPoseLibrary(true) }
        )

        // === 5. SAMSUNG EXTENSIONS & PRO MODE STRIP ===
        ExtensionModeStrip(
            availableExtensions = uiState.diagnostics.availableExtensions,
            activeExtension = uiState.activeExtension,
            isProMode = uiState.proSettings.isProMode,
            onSelectExtension = viewModel::selectExtension,
            onToggleProMode = viewModel::toggleProMode
        )

        // === 6. SHUTTER CONTROL DECK ===
        ShutterDeck(
            isCapturing = uiState.isCapturing,
            hasSavedPhoto = uiState.lastCapturedUri != null,
            onOpenGallery = {
                val uri = uiState.lastCapturedUri
                if (uri != null) {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "image/jpeg")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { viewModel.showStatus("Mở thư viện ảnh để xem ảnh trong DCIM/M55PoseCam") }
                } else {
                    viewModel.showStatus("Chưa có ảnh nào được chụp trong phiên này")
                }
            },
            onShutterClick = {
                if (uiState.isCapturing) return@ShutterDeck
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.setCapturing(true)
                showShutterFlash = true
                cameraController.capturePhoto(
                    onSaved = { uri ->
                        showShutterFlash = false
                        viewModel.onPhotoSaved(uri)
                    },
                    onError = { err ->
                        showShutterFlash = false
                        viewModel.showStatus(err)
                    }
                )
            },
            onFlipCamera = viewModel::toggleFrontBackCamera
        )
    }

    // === BOTTOM SHEETS ===
    if (uiState.showPoseLibrary) {
        PoseLibrarySheet(
            selectedPoseId = uiState.selectedPose?.id,
            detectedCategory = uiState.sceneResult.detectedCategory,
            onSelectPose = { pose, applyPreset -> viewModel.selectPose(pose, applyPreset) },
            onDismiss = { viewModel.setShowPoseLibrary(false) }
        )
    }

    if (uiState.showDiagnostics) {
        HardwareDiagnosticsSheet(
            diagnostics = uiState.diagnostics,
            aiInferenceMs = uiState.sceneResult.inferenceTimeMs,
            onDismiss = { viewModel.setShowDiagnostics(false) }
        )
    }
}

@Composable
private fun TopCameraBar(
    flashMode: Int,
    showGrid: Boolean,
    showLeveler: Boolean,
    speedMode: CaptureSpeedMode,
    isPoseVisible: Boolean,
    onCycleFlash: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLeveler: () -> Unit,
    onToggleSpeed: () -> Unit,
    onTogglePose: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val flashIcon: ImageVector = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
        ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
        else -> Icons.Rounded.FlashOff
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCycleFlash) {
            Icon(
                imageVector = flashIcon,
                contentDescription = "Flash",
                tint = if (flashMode != ImageCapture.FLASH_MODE_OFF) AccentGold else TextPrimary
            )
        }

        IconButton(onClick = onToggleGrid) {
            Icon(
                imageVector = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                contentDescription = "Lưới 3x3",
                tint = if (showGrid) AccentGold else TextSecondary
            )
        }

        IconButton(onClick = onToggleLeveler) {
            Icon(
                imageVector = Icons.Rounded.Straighten,
                contentDescription = "Thước cân bằng",
                tint = if (showLeveler) AccentEmerald else TextSecondary
            )
        }

        // Capture Speed Mode badge (HQ vs ZSL)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (speedMode == CaptureSpeedMode.ZERO_SHUTTER_LAG) AccentCyan.copy(alpha = 0.22f)
                    else AccentGold.copy(alpha = 0.2f)
                )
                .clickable { onToggleSpeed() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = speedMode.shortBadge,
                color = if (speedMode == CaptureSpeedMode.ZERO_SHUTTER_LAG) AccentCyan else AccentGold,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        IconButton(onClick = onTogglePose) {
            Icon(
                imageVector = if (isPoseVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = "Ẩn/Hiện khung dáng",
                tint = if (isPoseVisible) AccentGold else TextSecondary
            )
        }

        // M55 Hardware Diagnostics pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceElevated)
                .clickable { onOpenDiagnostics() }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Thông số M55",
                tint = AccentGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "M55",
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AiSceneBanner(
    sceneText: String,
    inferenceMs: Long,
    suggestedExt: CameraExtensionType?,
    activeExt: CameraExtensionType,
    availableExts: List<CameraExtensionType>,
    isSteady: Boolean,
    oisActive: Boolean,
    onApplySuggestedExt: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.62f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = AccentGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = sceneText,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (oisActive) {
                Text(
                    text = if (isSteady) "• OIS" else "• Rung",
                    color = if (isSteady) AccentEmerald else AccentGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (inferenceMs > 0) {
                Text(
                    text = "${inferenceMs}ms",
                    color = TextSecondary,
                    fontSize = 9.sp
                )
            }
        }

        // One-tap AI Extension recommendation pill if a better Samsung Extension is supported
        if (
            suggestedExt != null &&
            suggestedExt != CameraExtensionType.NONE &&
            suggestedExt != activeExt &&
            suggestedExt in availableExts
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentGold.copy(alpha = 0.92f))
                    .clickable { onApplySuggestedExt() }
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "AI gợi ý: Bật ${suggestedExt.displayName}",
                    color = Color.Black,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LensSelectorRow(
    activeLens: LensPreset,
    currentZoom: Float,
    supportsUltraWide: Boolean,
    onSelectLens: (LensPreset) -> Unit
) {
    val lenses = buildList {
        if (supportsUltraWide) add(LensPreset.ULTRA_WIDE)
        add(LensPreset.MAIN_1X)
        add(LensPreset.PORTRAIT_2X)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        lenses.forEach { lens ->
            val selected = lens == activeLens
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (selected) AccentGold else Color.White.copy(alpha = 0.14f))
                    .clickable { onSelectLens(lens) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selected) String.format("%.1fx", currentZoom).replace(".0x", "x") else lens.label,
                    color = if (selected) Color.Black else TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun PoseSuggestionCarousel(
    poses: List<PoseTemplate>,
    selectedPoseId: String?,
    isOverlayVisible: Boolean,
    onSelectPose: (PoseTemplate) -> Unit,
    onOpenLibrary: () -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Button to open full 19-pose library
        item {
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceElevated)
                    .clickable { onOpenLibrary() }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Collections,
                    contentDescription = "Thư viện dáng",
                    tint = AccentGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tất cả",
                    color = TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        items(poses, key = { it.id }) { pose ->
            val isSelected = isOverlayVisible && pose.id == selectedPoseId
            Column(
                modifier = Modifier
                    .width(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) AccentGold.copy(alpha = 0.2f) else SurfaceDark)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) AccentGold else Color.White.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectPose(pose) }
                    .padding(vertical = 5.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PoseThumbnailCanvas(
                    silhouetteType = pose.silhouetteType,
                    isSelected = isSelected,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = pose.name,
                    color = if (isSelected) AccentGold else TextPrimary,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExtensionModeStrip(
    availableExtensions: List<CameraExtensionType>,
    activeExtension: CameraExtensionType,
    isProMode: Boolean,
    onSelectExtension: (CameraExtensionType) -> Unit,
    onToggleProMode: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pro Mode toggle
        ModePill(
            label = "PRO",
            isSelected = isProMode,
            highlightColor = AccentCyan,
            onClick = onToggleProMode
        )

        availableExtensions.forEach { ext ->
            val selected = !isProMode && ext == activeExtension
            ModePill(
                label = ext.shortLabel,
                isSelected = selected,
                highlightColor = AccentGold,
                onClick = { onSelectExtension(ext) }
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    isSelected: Boolean,
    highlightColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) highlightColor.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (isSelected) highlightColor else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) highlightColor else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
        )
    }
}

@Composable
private fun ShutterDeck(
    isCapturing: Boolean,
    hasSavedPhoto: Boolean,
    onOpenGallery: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gallery shortcut
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
                .border(
                    width = 1.5.dp,
                    color = if (hasSavedPhoto) AccentGold else Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                )
                .clickable { onOpenGallery() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = "Xem ảnh vừa chụp",
                tint = if (hasSavedPhoto) AccentGold else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }

        // Tactile Pro Shutter Button
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(4.dp, Color.White, CircleShape)
                .clickable(enabled = !isCapturing) { onShutterClick() }
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(if (isCapturing) AccentGold else Color.White)
            )
        }

        // Rear 50MP OIS <-> Front 50MP Selfie flip button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SurfaceElevated)
                .clickable { onFlipCamera() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.FlipCameraAndroid,
                contentDescription = "Chuyển camera trước 50MP / sau 50MP",
                tint = TextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
