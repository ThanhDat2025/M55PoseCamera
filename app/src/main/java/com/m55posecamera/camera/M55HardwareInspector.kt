package com.m55posecamera.camera

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalZeroShutterLag
import androidx.camera.extensions.ExtensionsManager
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Inspects real Camera2 & CameraX Vendor Extension capabilities exposed by the device firmware
 * (e.g. Samsung Galaxy M55 5G Snapdragon 7 Gen 1 + Spectra ISP).
 */
object M55HardwareInspector {

    @OptIn(ExperimentalCamera2Interop::class, ExperimentalZeroShutterLag::class)
    fun inspect(
        context: Context,
        cameraInfo: CameraInfo,
        baseSelector: CameraSelector,
        extensionsManager: ExtensionsManager?
    ): DeviceCameraDiagnostics {
        val c2Info = Camera2CameraInfo.from(cameraInfo)
        val cameraId = c2Info.cameraId

        val hwLevelInt = c2Info.getCameraCharacteristic(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
        val hwLevel = when (hwLevelInt) {
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3 (Full Pro + RAW/YUV)"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL (Hỗ trợ Pro đầy đủ)"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED (Hỗ trợ một phần Pro)"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
            else -> "UNKNOWN"
        }

        // Max JPEG still resolution
        val streamConfig = c2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val jpegSizes = streamConfig?.getOutputSizes(ImageFormat.JPEG).orEmpty()
        val bestSize = jpegSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }
        val maxResLabel = bestSize?.let { "${it.width} × ${it.height}" } ?: "N/A"
        val maxMp = bestSize?.let {
            ((it.width.toDouble() * it.height.toDouble()) / 1_000_000.0 * 10.0).roundToInt() / 10.0
        } ?: 0.0

        // OIS (Optical Image Stabilization — Galaxy M55 5G rear main 50MP has hardware OIS)
        val oisModes = c2Info.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION
        )
        val oisSupported = oisModes?.contains(
            CameraCharacteristics.LENS_OPTICAL_STABILIZATION_MODE_ON
        ) == true

        // Manual Sensor (ISO & Shutter Speed)
        val capabilities = c2Info.getCameraCharacteristic(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
        )
        val manualSensorSupported = capabilities?.contains(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
        ) == true

        val isoRange = c2Info.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE
        )?.let { it.lower..it.upper }

        val exposureRange = c2Info.getCameraCharacteristic(
            CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE
        )?.let { it.lower..it.upper }

        val minFocusDistance = c2Info.getCameraCharacteristic(
            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
        ) ?: 0f

        // EV compensation range from CameraX ExposureState
        val exposureState = cameraInfo.exposureState
        val evRange = if (exposureState.isExposureCompensationSupported) {
            exposureState.exposureCompensationRange.lower..exposureState.exposureCompensationRange.upper
        } else {
            0..0
        }
        val evStep = exposureState.exposureCompensationStep.toFloat()

        // Zoom bounds
        val zoomState = cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1f
        val maxZoom = zoomState?.maxZoomRatio ?: 1f

        // ZSL support
        val zslSupported = cameraInfo.isZslSupported

        // Probe available Samsung / OEM CameraX Vendor Extensions
        val availableExtensions = buildList {
            add(CameraExtensionType.NONE)
            if (extensionsManager != null) {
                for (ext in CameraExtensionType.entries) {
                    if (ext == CameraExtensionType.NONE) continue
                    val supported = runCatching {
                        extensionsManager.isExtensionAvailable(baseSelector, ext.extensionMode)
                    }.getOrDefault(false)
                    if (supported) add(ext)
                }
            }
        }

        // Count physical/logical cameras via CameraManager
        var backCount = 0
        var frontCount = 0
        runCatching {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            for (id in manager.cameraIdList) {
                val facing = manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) backCount++
                if (facing == CameraCharacteristics.LENS_FACING_FRONT) frontCount++
            }
        }

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}".trim()
        } else {
            Build.HARDWARE
        }

        return DeviceCameraDiagnostics(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            socName = socModel,
            hardwareLevel = hwLevel,
            activeCameraId = cameraId,
            maxStillResolution = maxResLabel,
            maxMegapixels = maxMp,
            oisSupported = oisSupported,
            zslSupported = zslSupported,
            manualSensorSupported = manualSensorSupported,
            isoRange = isoRange,
            exposureTimeRangeNs = exposureRange,
            minFocusDistance = minFocusDistance,
            evRange = evRange,
            evStep = evStep,
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            availableExtensions = availableExtensions,
            availableBackCameraCount = backCount,
            availableFrontCameraCount = frontCount
        )
    }

    /**
     * Formats shutter speed in nanoseconds into classic photographer notation (e.g. "1/125s", "0.5s").
     */
    fun formatShutterSpeed(exposureNs: Long): String {
        val seconds = exposureNs / 1_000_000_000.0
        return if (seconds >= 0.35) {
            String.format(Locale.US, "%.1fs", seconds)
        } else {
            val denominator = (1.0 / seconds).roundToInt().coerceAtLeast(1)
            "1/${denominator}s"
        }
    }
}
