package com.m55posecamera.camera

import androidx.camera.core.ImageCapture
import androidx.camera.extensions.ExtensionMode

/**
 * Samsung / OEM vendor extensions probed dynamically via CameraX ExtensionsManager.
 */
enum class CameraExtensionType(
    val displayName: String,
    val shortLabel: String,
    val extensionMode: Int
) {
    NONE("Tiêu chuẩn", "Chuẩn", ExtensionMode.NONE),
    AUTO("AI Tự động", "Auto", ExtensionMode.AUTO),
    HDR("HDR Dải rộng", "HDR", ExtensionMode.HDR),
    NIGHT("Chụp Đêm", "Đêm", ExtensionMode.NIGHT),
    BOKEH("Xóa phông", "Bokeh", ExtensionMode.BOKEH),
    FACE_RETOUCH("Làm đẹp", "Da đẹp", ExtensionMode.FACE_RETOUCH)
}

/**
 * Still-capture priority strategy:
 * - MAX_QUALITY: prioritizes Qualcomm Spectra multi-frame detail & sharpness.
 * - ZERO_SHUTTER_LAG: uses hardware ring-buffer capture for instant action/pose freezing.
 */
enum class CaptureSpeedMode(
    val label: String,
    val shortBadge: String
) {
    MAX_QUALITY("Tối đa chi tiết", "HQ"),
    ZERO_SHUTTER_LAG("Siêu tốc ZSL", "ZSL")
}

/**
 * Lens presets matched to Galaxy M55 5G hardware:
 * 8MP Ultra-Wide (0.6x), 50MP OIS Main (1x), 2x Portrait Crop, 50MP Front Selfie.
 */
enum class LensPreset(
    val label: String,
    val description: String,
    val targetZoom: Float,
    val isFront: Boolean = false
) {
    ULTRA_WIDE("0.6x", "Góc siêu rộng 123°", 0.6f, false),
    MAIN_1X("1x", "Chính 50MP OIS", 1.0f, false),
    PORTRAIT_2X("2x", "Chân dung 2x", 2.0f, false),
    FRONT_50MP("Selfie", "Camera trước 50MP", 1.0f, true)
}

/**
 * Hardware AWB presets mapped directly to Camera2 CaptureRequest.CONTROL_AWB_MODE_*.
 */
enum class WhiteBalancePreset(
    val label: String,
    val camera2Mode: Int
) {
    AUTO("Tự động", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_AUTO),
    DAYLIGHT("Nắng", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY("Nhiều mây", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    SHADE("Bóng râm", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_SHADE),
    TUNGSTEN("Đèn vàng", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT("Đèn trắng", android.hardware.camera2.CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT)
}

/**
 * Pro manual parameters applied in real time via Camera2CameraControl without rebinding the camera.
 */
data class ProCameraSettings(
    val isProMode: Boolean = false,
    val evIndex: Int = 0,
    val manualIso: Int? = null,
    val manualExposureNs: Long? = null,
    val manualFocusDistance: Float? = null,
    val whiteBalance: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val oisEnabled: Boolean = true,
    val flashMode: Int = ImageCapture.FLASH_MODE_OFF
)

/**
 * Runtime-inspected capabilities of the current device's camera HAL (specifically helpful on Galaxy M55 5G).
 */
data class DeviceCameraDiagnostics(
    val deviceModel: String = "Đang kiểm tra...",
    val socName: String = "Đang kiểm tra...",
    val hardwareLevel: String = "N/A",
    val activeCameraId: String = "-",
    val maxStillResolution: String = "-",
    val maxMegapixels: Double = 0.0,
    val oisSupported: Boolean = false,
    val zslSupported: Boolean = false,
    val manualSensorSupported: Boolean = false,
    val isoRange: IntRange? = null,
    val exposureTimeRangeNs: LongRange? = null,
    val minFocusDistance: Float = 0f,
    val evRange: IntRange = 0..0,
    val evStep: Float = 0.1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val availableExtensions: List<CameraExtensionType> = listOf(CameraExtensionType.NONE),
    val availableBackCameraCount: Int = 1,
    val availableFrontCameraCount: Int = 1
) {
    val supportsManualFocus: Boolean
        get() = minFocusDistance > 0f

    val supportsUltraWideZoom: Boolean
        get() = minZoomRatio < 0.95f
}
