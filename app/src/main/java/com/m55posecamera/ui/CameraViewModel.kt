package com.m55posecamera.ui

import android.net.Uri
import androidx.camera.core.ImageCapture
import androidx.lifecycle.ViewModel
import com.m55posecamera.ai.PoseTemplate
import com.m55posecamera.ai.PoseTemplateCatalog
import com.m55posecamera.ai.SceneAnalysisResult
import com.m55posecamera.camera.CameraExtensionType
import com.m55posecamera.camera.CaptureSpeedMode
import com.m55posecamera.camera.DeviceCameraDiagnostics
import com.m55posecamera.camera.LensPreset
import com.m55posecamera.camera.ProCameraSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CameraUiState(
    val activeLens: LensPreset = LensPreset.MAIN_1X,
    val zoomRatio: Float = 1.0f,
    val activeExtension: CameraExtensionType = CameraExtensionType.NONE,
    val captureSpeedMode: CaptureSpeedMode = CaptureSpeedMode.MAX_QUALITY,
    val proSettings: ProCameraSettings = ProCameraSettings(),
    val diagnostics: DeviceCameraDiagnostics = DeviceCameraDiagnostics(),
    val sceneResult: SceneAnalysisResult = SceneAnalysisResult(),
    val selectedPose: PoseTemplate? = PoseTemplateCatalog.allPoses.first(),
    val isPoseOverlayVisible: Boolean = true,
    val isPoseMirrored: Boolean = false,
    val poseOpacity: Float = 0.78f,
    val showPoseTipCard: Boolean = true,
    val showGrid: Boolean = true,
    val showLeveler: Boolean = true,
    val isCapturing: Boolean = false,
    val lastCapturedUri: Uri? = null,
    val statusMessage: String? = null,
    val showPoseLibrary: Boolean = false,
    val showDiagnostics: Boolean = false
)

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    // Tracks whether user manually pinned a pose; if false, we keep selected pose synced with top AI pick only on camera flip
    private var userPinnedPose = false

    fun onDiagnosticsUpdated(diagnostics: DeviceCameraDiagnostics) {
        _uiState.update { state ->
            val validExt = if (state.activeExtension in diagnostics.availableExtensions) {
                state.activeExtension
            } else {
                CameraExtensionType.NONE
            }
            state.copy(
                diagnostics = diagnostics,
                activeExtension = validExt
            )
        }
    }

    fun onZoomUpdated(ratio: Float) {
        _uiState.update { it.copy(zoomRatio = ratio) }
    }

    fun onSceneAnalyzed(result: SceneAnalysisResult) {
        _uiState.update { state ->
            val updatedPose = if (!userPinnedPose && state.selectedPose == null && result.recommendedPoses.isNotEmpty()) {
                result.recommendedPoses.first()
            } else {
                state.selectedPose
            }
            state.copy(
                sceneResult = result,
                selectedPose = updatedPose
            )
        }
    }

    fun selectLens(lens: LensPreset) {
        _uiState.update { state ->
            // When flipping between front & rear camera, pick the most natural pose for that lens
            val nextPose = if (lens.isFront != state.activeLens.isFront) {
                userPinnedPose = false
                if (lens.isFront) {
                    PoseTemplateCatalog.allPoses.firstOrNull { it.recommendedLens == LensPreset.FRONT_50MP }
                } else {
                    PoseTemplateCatalog.allPoses.firstOrNull { it.recommendedLens != LensPreset.FRONT_50MP }
                }
            } else {
                state.selectedPose
            }

            state.copy(
                activeLens = lens,
                zoomRatio = lens.targetZoom,
                selectedPose = nextPose
            )
        }
    }

    fun toggleFrontBackCamera() {
        val current = _uiState.value.activeLens
        selectLens(if (current.isFront) LensPreset.MAIN_1X else LensPreset.FRONT_50MP)
    }

    fun selectExtension(extension: CameraExtensionType) {
        _uiState.update { state ->
            state.copy(
                activeExtension = extension,
                proSettings = if (extension != CameraExtensionType.NONE) {
                    state.proSettings.copy(isProMode = false)
                } else {
                    state.proSettings
                }
            )
        }
    }

    fun toggleProMode() {
        _uiState.update { state ->
            val enablePro = !state.proSettings.isProMode
            state.copy(
                activeExtension = if (enablePro) CameraExtensionType.NONE else state.activeExtension,
                proSettings = state.proSettings.copy(isProMode = enablePro)
            )
        }
    }

    fun updateProSettings(settings: ProCameraSettings) {
        _uiState.update { it.copy(proSettings = settings) }
    }

    fun resetProSettings() {
        _uiState.update { state ->
            state.copy(
                proSettings = ProCameraSettings(
                    isProMode = state.proSettings.isProMode,
                    oisEnabled = true,
                    flashMode = state.proSettings.flashMode
                )
            )
        }
    }

    fun toggleCaptureSpeedMode() {
        _uiState.update { state ->
            val next = if (state.captureSpeedMode == CaptureSpeedMode.MAX_QUALITY) {
                CaptureSpeedMode.ZERO_SHUTTER_LAG
            } else {
                CaptureSpeedMode.MAX_QUALITY
            }
            val msg = if (next == CaptureSpeedMode.ZERO_SHUTTER_LAG) {
                "Bật Siêu tốc ZSL (bắt khoảnh khắc tức thì)"
            } else {
                "Bật HQ Tối đa chi tiết (50MP Spectra ISP)"
            }
            state.copy(captureSpeedMode = next, statusMessage = msg)
        }
    }

    fun cycleFlashMode() {
        _uiState.update { state ->
            val nextFlash = when (state.proSettings.flashMode) {
                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                else -> ImageCapture.FLASH_MODE_OFF
            }
            state.copy(proSettings = state.proSettings.copy(flashMode = nextFlash))
        }
    }

    fun selectPose(pose: PoseTemplate, applyCameraPreset: Boolean = false) {
        userPinnedPose = true
        _uiState.update { state ->
            var nextLens = state.activeLens
            var nextExt = state.activeExtension
            var nextPro = state.proSettings

            if (applyCameraPreset) {
                nextLens = if (
                    pose.recommendedLens == LensPreset.ULTRA_WIDE &&
                    !state.diagnostics.supportsUltraWideZoom
                ) {
                    LensPreset.MAIN_1X
                } else {
                    pose.recommendedLens
                }
                if (pose.recommendedExtension in state.diagnostics.availableExtensions) {
                    nextExt = pose.recommendedExtension
                    nextPro = nextPro.copy(isProMode = false)
                }
            }

            state.copy(
                selectedPose = pose,
                isPoseOverlayVisible = true,
                showPoseTipCard = true,
                activeLens = nextLens,
                activeExtension = nextExt,
                proSettings = nextPro
            )
        }
    }

    fun applyAiSuggestedExtension() {
        val state = _uiState.value
        val suggested = state.sceneResult.suggestedExtension ?: return
        if (suggested in state.diagnostics.availableExtensions) {
            selectExtension(suggested)
            showStatus("Đã bật ${suggested.displayName} theo gợi ý AI")
        } else {
            showStatus("Chế độ ${suggested.shortLabel} không được firmware mở trên ống kính này")
        }
    }

    fun togglePoseOverlay() {
        _uiState.update { it.copy(isPoseOverlayVisible = !it.isPoseOverlayVisible) }
    }

    fun toggleMirrorPose() {
        _uiState.update { it.copy(isPoseMirrored = !it.isPoseMirrored) }
    }

    fun setPoseOpacity(opacity: Float) {
        _uiState.update { it.copy(poseOpacity = opacity.coerceIn(0.2f, 1f)) }
    }

    fun togglePoseTipCard() {
        _uiState.update { it.copy(showPoseTipCard = !it.showPoseTipCard) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleLeveler() {
        _uiState.update { it.copy(showLeveler = !it.showLeveler) }
    }

    fun setCapturing(capturing: Boolean) {
        _uiState.update { it.copy(isCapturing = capturing) }
    }

    fun onPhotoSaved(uri: Uri) {
        _uiState.update {
            it.copy(
                isCapturing = false,
                lastCapturedUri = uri,
                statusMessage = "Đã lưu ảnh vào DCIM/M55PoseCam"
            )
        }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message, isCapturing = false) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setShowPoseLibrary(show: Boolean) {
        _uiState.update { it.copy(showPoseLibrary = show) }
    }

    fun setShowDiagnostics(show: Boolean) {
        _uiState.update { it.copy(showDiagnostics = show) }
    }
}
