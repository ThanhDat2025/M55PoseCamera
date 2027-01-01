package com.m55posecamera.camera

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalZeroShutterLag
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * High-performance still-photography controller tuned for Galaxy M55 5G:
 * - Zero video-capture overhead (only Preview + Max-Quality/ZSL ImageCapture + Async AI ImageAnalysis).
 * - Uses CameraX Vendor Extensions (Samsung Auto/HDR/Night/Bokeh/Retouch) when selected.
 * - Uses Camera2 Interop for OIS lock-on, Spectra ISP high-quality NR/Edge processing, and live Pro controls.
 */
class M55CameraController(
    private val context: Context
) {
    private var cameraProvider: ProcessCameraProvider? = null
    private var extensionsManager: ExtensionsManager? = null
    private var activeCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null

    // Dedicated executors so AI analysis & photo saving never stall the UI or 60fps viewfinder
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val captureExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private var currentDiagnostics: DeviceCameraDiagnostics = DeviceCameraDiagnostics()

    fun initialize(
        onReady: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val extFuture = ExtensionsManager.getInstanceAsync(context, provider)
                extFuture.addListener({
                    try {
                        extensionsManager = extFuture.get()
                    } catch (e: Exception) {
                        Log.w(TAG, "ExtensionsManager unavailable on this firmware", e)
                        extensionsManager = null
                    }
                    onReady()
                }, mainExecutor)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to initialize ProcessCameraProvider", e)
                onError(e)
            }
        }, mainExecutor)
    }

    /**
     * Binds Preview + ImageCapture + optional ImageAnalysis with optimal Galaxy M55 5G parameters.
     */
    @OptIn(ExperimentalZeroShutterLag::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lensPreset: LensPreset,
        extensionType: CameraExtensionType,
        captureSpeedMode: CaptureSpeedMode,
        proSettings: ProCameraSettings,
        analyzer: ImageAnalysis.Analyzer?,
        onDiagnosticsUpdated: (DeviceCameraDiagnostics) -> Unit,
        onZoomUpdated: (Float) -> Unit,
        onError: (String) -> Unit
    ) {
        val provider = cameraProvider ?: return
        val baseSelector = if (lensPreset.isFront) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val effectiveExtension = if (
            !proSettings.isProMode &&
            extensionType != CameraExtensionType.NONE &&
            extensionsManager?.isExtensionAvailable(baseSelector, extensionType.extensionMode) == true
        ) {
            extensionType
        } else {
            CameraExtensionType.NONE
        }

        val finalSelector = if (effectiveExtension != CameraExtensionType.NONE) {
            extensionsManager!!.getExtensionEnabledCameraSelector(
                baseSelector,
                effectiveExtension.extensionMode
            )
        } else {
            baseSelector
        }

        // 4:3 matches the full native aspect ratio of Galaxy M55 5G's 50MP sensors (no sensor cropping!)
        val highResStillSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
            .build()

        val previewSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()

        val preview = Preview.Builder()
            .setResolutionSelector(previewSelector)
            .build()
            .also { it.surfaceProvider = previewView.surfaceProvider }

        // Determine capture mode: ZSL only when no heavy multi-frame extension is active
        val requestedCaptureMode = if (
            captureSpeedMode == CaptureSpeedMode.ZERO_SHUTTER_LAG &&
            effectiveExtension == CameraExtensionType.NONE
        ) {
            ImageCapture.CAPTURE_MODE_ZERO_SHUTTER_LAG
        } else {
            ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
        }

        val captureUseCase = ImageCapture.Builder()
            .setCaptureMode(requestedCaptureMode)
            .setResolutionSelector(highResStillSelector)
            .setJpegQuality(98) // Near-lossless JPEG fidelity
            .setFlashMode(proSettings.flashMode)
            .build()

        // Compact 480x640 YUV stream for ultra-fast offline ML Kit analysis without dropping preview FPS
        val analysisUseCase = if (analyzer != null) {
            val analysisResolution = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(480, 640),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                )
                .build()

            ImageAnalysis.Builder()
                .setResolutionSelector(analysisResolution)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                .build()
                .also { it.setAnalyzer(analysisExecutor, analyzer) }
        } else {
            null
        }

        try {
            provider.unbindAll()

            // Some OEM extensions restrict concurrent ImageAnalysis; bind gracefully with fallback
            val (camera, boundCapture, boundAnalysis) = try {
                val bound = if (analysisUseCase != null) {
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        finalSelector,
                        preview,
                        captureUseCase,
                        analysisUseCase
                    )
                } else {
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        finalSelector,
                        preview,
                        captureUseCase
                    )
                }
                Triple(bound, captureUseCase, analysisUseCase)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Extension restricted ImageAnalysis or ZSL; retrying safe combination", e)
                val fallbackCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setResolutionSelector(highResStillSelector)
                    .setJpegQuality(98)
                    .setFlashMode(proSettings.flashMode)
                    .build()
                val bound = provider.bindToLifecycle(
                    lifecycleOwner,
                    finalSelector,
                    preview,
                    fallbackCapture
                )
                Triple(bound, fallbackCapture, null)
            }

            activeCamera = camera
            imageCapture = boundCapture
            imageAnalysis = boundAnalysis

            // Inspect real hardware capabilities for this lens
            val diagnostics = M55HardwareInspector.inspect(
                context = context,
                cameraInfo = camera.cameraInfo,
                baseSelector = baseSelector,
                extensionsManager = extensionsManager
            )
            currentDiagnostics = diagnostics
            onDiagnosticsUpdated(diagnostics)

            // Apply initial target zoom ratio for lens preset (e.g., 0.6x Ultra-Wide, 1x Main, 2x Portrait)
            val clampedZoom = lensPreset.targetZoom.coerceIn(
                diagnostics.minZoomRatio,
                diagnostics.maxZoomRatio
            )
            camera.cameraControl.setZoomRatio(clampedZoom)
            onZoomUpdated(clampedZoom)

            // Apply OIS + Qualcomm Spectra ISP quality hints + Pro settings
            applyProSettings(proSettings, effectiveExtension == CameraExtensionType.NONE)
        } catch (e: Exception) {
            Log.e(TAG, "Error binding camera use cases", e)
            onError("Không thể khởi động camera: ${e.localizedMessage ?: "Lỗi phần cứng"}")
        }
    }

    /**
     * Applies OIS, high-quality ISP flags, and live Pro controls via Camera2 Interop
     * without rebinding the camera pipeline.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun applyProSettings(
        settings: ProCameraSettings,
        allowCamera2InteropOverrides: Boolean = true
    ) {
        val camera = activeCamera ?: return
        imageCapture?.flashMode = settings.flashMode

        // Exposure compensation works cleanly in Auto mode
        val evRange = currentDiagnostics.evRange
        if (evRange.first < evRange.last && settings.manualIso == null && settings.manualExposureNs == null) {
            val clampedEv = settings.evIndex.coerceIn(evRange.first, evRange.last)
            camera.cameraControl.setExposureCompensationIndex(clampedEv)
        }

        if (!allowCamera2InteropOverrides) return

        val c2Control = Camera2CameraControl.from(camera.cameraControl)
        val builder = CaptureRequestOptions.Builder()

        // Always prioritize Optical Image Stabilization (OIS) on M55 5G main sensor for crisp still shots
        if (currentDiagnostics.oisSupported) {
            builder.setCaptureRequestOption(
                CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE,
                if (settings.oisEnabled) {
                    CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_ON
                } else {
                    CaptureRequest.LENS_OPTICAL_STABILIZATION_MODE_OFF
                }
            )
        }
        // Disable video EIS so still photos never get cropped or warped
        builder.setCaptureRequestOption(
            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE,
            CaptureRequest.CONTROL_VIDEO_STABILIZATION_MODE_OFF
        )

        // Maximize Qualcomm Spectra ISP still-image fidelity
        builder.setCaptureRequestOption(
            CaptureRequest.EDGE_MODE,
            CaptureRequest.EDGE_MODE_HIGH_QUALITY
        )
        builder.setCaptureRequestOption(
            CaptureRequest.NOISE_REDUCTION_MODE,
            CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
        )
        builder.setCaptureRequestOption(
            CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
            CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
        )

        if (settings.isProMode) {
            // Manual Exposure (ISO + Shutter Speed) if supported by M55 5G HAL
            val manualIso = settings.manualIso
            val manualExp = settings.manualExposureNs
            if (currentDiagnostics.manualSensorSupported && (manualIso != null || manualExp != null)) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_OFF
                )
                val isoRange = currentDiagnostics.isoRange
                val expRange = currentDiagnostics.exposureTimeRangeNs
                val targetIso = (manualIso ?: 200).let {
                    if (isoRange != null) it.coerceIn(isoRange.first, isoRange.last) else it
                }
                val targetExp = (manualExp ?: 16_666_666L).let { // default 1/60s
                    if (expRange != null) it.coerceIn(expRange.first, expRange.last) else it
                }
                builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, targetIso)
                builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, targetExp)
            } else {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON
                )
            }

            // Manual Focus Distance
            val mf = settings.manualFocusDistance
            if (currentDiagnostics.supportsManualFocus && mf != null) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_OFF
                )
                builder.setCaptureRequestOption(
                    CaptureRequest.LENS_FOCUS_DISTANCE,
                    mf.coerceIn(0f, currentDiagnostics.minFocusDistance)
                )
            } else {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
            }

            // White Balance preset
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                settings.whiteBalance.camera2Mode
            )
        } else {
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CaptureRequest.CONTROL_AE_MODE_ON
            )
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                CaptureRequest.CONTROL_AWB_MODE_AUTO
            )
        }

        c2Control.setCaptureRequestOptions(builder.build())
    }

    fun setZoomRatio(ratio: Float): Float {
        val camera = activeCamera ?: return ratio
        val clamped = ratio.coerceIn(
            currentDiagnostics.minZoomRatio,
            currentDiagnostics.maxZoomRatio
        )
        camera.cameraControl.setZoomRatio(clamped)
        return clamped
    }

    fun tapToFocus(x: Float, y: Float, previewView: PreviewView) {
        val camera = activeCamera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    /**
     * Captures a high-resolution still JPEG directly into DCIM/M55PoseCam via MediaStore.
     */
    fun capturePhoto(
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError("Camera chưa sẵn sàng")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
            .format(System.currentTimeMillis())
        val filename = "M55_POSE_$timestamp.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/M55PoseCam")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        capture.takePicture(
            outputOptions,
            captureExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val uri = outputFileResults.savedUri
                    ContextCompat.getMainExecutor(context).execute {
                        if (uri != null) {
                            onSaved(uri)
                        } else {
                            onError("Đã lưu ảnh nhưng không lấy được đường dẫn")
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed", exception)
                    ContextCompat.getMainExecutor(context).execute {
                        onError("Chụp thất bại: ${exception.localizedMessage ?: "Lỗi cảm biến"}")
                    }
                }
            }
        )
    }

    fun shutdown() {
        cameraProvider?.unbindAll()
        analysisExecutor.shutdown()
        captureExecutor.shutdown()
    }

    companion object {
        private const val TAG = "M55CameraController"
    }
}
