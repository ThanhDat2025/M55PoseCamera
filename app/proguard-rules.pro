# Keep CameraX & CameraX Vendor Extensions classes intact
-keep class androidx.camera.** { *; }
-keep class androidx.camera.extensions.** { *; }

# Keep ML Kit bundled models and detectors
-keep class com.google.mlkit.** { *; }
