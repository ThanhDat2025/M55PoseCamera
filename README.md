# M55 PoseCam — Ứng dụng Chụp Ảnh Tối Ưu Cho Samsung Galaxy M55 5G

**M55 PoseCam** là ứng dụng Android Native (Kotlin + Jetpack Compose) chuyên biệt **100% cho chụp ảnh tĩnh** (loại bỏ hoàn toàn luồng quay video để giải phóng băng thông ISP, mở khóa Zero-Shutter Lag và giảm độ trễ màn trập), khai thác tối đa phần cứng **Samsung Galaxy M55 5G** (**Snapdragon 7 Gen 1**, **Camera sau 50MP OIS**, **Camera góc rộng 8MP**, **Camera trước 50MP**) và tích hợp **AI nhận diện khung cảnh & gợi ý dáng chụp hoàn toàn offline**.

---

## Tính năng chính

### 1. Khai thác tối đa phần cứng chụp ảnh Galaxy M55 5G
- **Thuần chụp ảnh tĩnh (Pure Still-Photography Pipeline):** Không bind `VideoCapture`, không xin quyền Micro — giúp mở khóa chế độ chụp **Zero-Shutter Lag (ZSL)** và dành toàn bộ tài nguyên Qualcomm Spectra ISP cho ảnh tĩnh.
- **CameraX + Camera2 Interop:**
  - Tự động ưu tiên bật **Chống rung quang học OIS** (`LENS_OPTICAL_STABILIZATION_MODE_ON`) và tắt video EIS để ảnh không bị crop.
  - Cấu hình `EDGE_MODE_HIGH_QUALITY`, `NOISE_REDUCTION_MODE_HIGH_QUALITY`, `COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY` và `jpegQuality = 98` với chiến lược lấy độ phân giải gốc 4:3 cao nhất của cảm biến.
  - Tùy chọn nhanh giữa **HQ** (tối đa chi tiết) và **ZSL** (chụp siêu tốc không trễ).
- **Samsung CameraX Vendor Extensions:** Tự động dò và kích hoạt các chế độ xử lý gốc của Samsung nếu firmware hỗ trợ (`Auto`, `HDR`, `Đêm / Night`, `Bokeh`, `Làm đẹp / Face Retouch`).
- **Chế độ PRO thủ công thông minh:** Tùy chỉnh trực tiếp không cần khởi động lại camera (EV, ISO, Tốc độ màn trập, Lấy nét tay MF, Cân bằng trắng WB, OIS) — tự động đọc dải thông số thực tế từ `CameraCharacteristics` của M55 5G.
- **Chẩn đoán phần cứng trực tiếp (nút `M55` trên thanh công cụ):** Xem ngay Camera2 Hardware Level, độ phân giải MP tối đa, trạng thái OIS, ZSL, dải ISO/Shutter mở khóa và danh sách Samsung Extensions thực tế trên máy của bạn.

### 2. AI Nhận diện khung cảnh & Gợi ý dáng chụp 100% Offline
- Chạy hoàn toàn trên thiết bị (không cần mạng, không tốn phí API) bằng **Google ML Kit Bundled** (`Face Detection` + `Image Labeling`) kết hợp đo độ sáng kênh Y siêu tốc (<0.3ms).
- Chạy trên luồng nền riêng với `STRATEGY_KEEP_ONLY_LATEST` và `PreviewView.ImplementationMode.PERFORMANCE` để **khung ngắm luôn mượt 60fps** trên GPU Adreno 644.
- **Phân tích thời gian thực:** Nhận diện số người (0, 1, 2 cặp đôi, 3+ nhóm), camera trước 50MP Selfie hay camera sau, bối cảnh (Quán Cafe, Đường phố, Thiên nhiên/Biển, Đồ ăn, Đêm thiếu sáng) có chống nhấp nháy (temporal smoothing).
- **19 mẫu dáng chụp vẽ Vector trực tiếp lên khung ngắm:**
  - Hiển thị khung dáng + mẹo tạo dáng cho người mẫu + mẹo góc máy cho M55 5G.
  - Hỗ trợ **Lật ngược mẫu dáng (Mirror)** cho hợp hướng ánh sáng, chỉnh **độ mờ khung dáng**, **lưới 3x3**, và **thước cân bằng chân trời** chạy bằng cảm biến trọng lực của máy.

---

## Cấu trúc dự án

```text
M55PoseCamera/
├── app/src/main/java/com/m55posecamera/
│   ├── MainActivity.kt                  # Quản lý quyền Camera, vòng đời & khởi tạo pipeline
│   ├── camera/
│   │   ├── CameraModels.kt              # Model ống kính M55, Extensions, Pro Settings, Diagnostics
│   │   ├── M55HardwareInspector.kt      # Đọc năng lực thực tế Camera2 HAL & Samsung Extensions
│   │   └── M55CameraController.kt       # Lõi CameraX + Camera2 Interop + lưu ảnh DCIM/M55PoseCam
│   ├── ai/
│   │   ├── ScenePoseModels.kt           # Phân loại bối cảnh, ánh sáng, kiểu khung dáng
│   │   ├── PoseTemplateCatalog.kt       # 19 mẫu dáng chụp + mẹo tạo dáng & góc máy M55
│   │   ├── PoseRecommender.kt           # Bộ chấm điểm & gợi ý dáng chống nhấp nháy
│   │   └── SceneAnalyzer.kt             # ImageAnalysis.Analyzer chạy ML Kit offline đa luồng
│   ├── sensor/
│   │   └── DeviceMotionTracker.kt       # Thước cân bằng chân trời & phát hiện rung tay cho OIS
│   └── ui/
│       ├── CameraViewModel.kt           # Trạng thái ứng dụng (StateFlow)
│       ├── CameraScreen.kt              # Màn hình chụp ảnh chính (Jetpack Compose)
│       ├── overlay/PoseOverlayCanvas.kt # Vẽ 19 khung dáng vector, lưới 3x3 & thước cân bằng
│       ├── components/ProControlsPanel.kt # Bảng điều chỉnh Pro (EV, ISO, S, MF, WB, OIS)
│       ├── components/PoseSheets.kt     # Thư viện 19 dáng chụp & bảng chẩn đoán phần cứng M55
│       └── theme/Theme.kt               # Giao diện tối chuẩn OLED cho màn hình M55 5G
```

---

## Hướng dẫn mở và cài lên Samsung Galaxy M55 5G

1. Cài đặt **Android Studio** (bản Ladybug / Meerkat trở lên, có sẵn JDK 17 và Android SDK 35).
2. Mở Android Studio -> chọn **Open** -> trỏ tới thư mục `M55PoseCamera`.
3. Đợi Android Studio chạy **Gradle Sync** (tự động tải CameraX `1.4.1`, Jetpack Compose và ML Kit bundled models).
4. Trên điện thoại **Samsung Galaxy M55 5G**:
   - Vào **Cài đặt -> Thông tin điện thoại -> Thông tin phần mềm -> chạm 7 lần vào Số hiệu bản tạo** để mở *Tùy chọn nhà phát triển*.
   - Vào **Tùy chọn nhà phát triển -> bật Gỡ lỗi USB (USB Debugging)**.
5. Cắm cáp USB nối M55 5G với máy tính, xác nhận "Cho phép gỡ lỗi USB" trên điện thoại.
6. Nhấn nút **Run (▶)** trong Android Studio để cài và chạy trực tiếp **M55 PoseCam** trên Galaxy M55 5G!
7. Mở ứng dụng, bấm nút **`M55`** ở góc trên bên phải để xem chi tiết các tính năng phần cứng (OIS, ZSL, Samsung Extensions, dải ISO/Shutter) mà firmware máy bạn hỗ trợ.
