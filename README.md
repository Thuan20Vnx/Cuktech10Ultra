# Cuktech 10 Ultra (AD1204U) — Ứng dụng điều khiển Android

Ứng dụng Android viết bằng **Kotlin + Jetpack Compose** dùng để giám sát và điều khiển trực tiếp củ sạc **CUKTECH 10 GaN Charger Ultra (AD1204U)** qua **Bluetooth Low Energy (BLE)** mà không cần mở Mi Home hay chuyển vùng.

---

## Tính năng nổi bật

- **Giám sát công suất realtime qua BLE trực tiếp:**
  - Mô phỏng trực quan màn hình TFT 1.57" (`0W`, `C1`, `C2`, `C3`, `A`) với điện áp, dòng điện và công suất từng cổng.
  - Biểu đồ đường công suất tổng, đường cong từng cổng và thanh tỷ lệ phân phối công suất theo thời gian thực.
- **Điều khiển cổng sạc & bảo vệ thông minh:**
  - Thanh chọn cổng `C1 · C2 · C3 · A1` hỗ trợ **kéo vuốt ngang** mượt có rung phản hồi haptic.
  - Bật/tắt nguồn từng cổng, hẹn giờ tắt tự động (`30p`, `1g`, `2g`, tùy chỉnh), giới hạn năng lượng (Wh), sạc nhỏ giọt USB-A (4 giờ), ngắt khi sạc đầy và bật/tắt giao thức (`UFCS`, `PPS 2.0`, `SCP`).
- **Chế độ phân bổ công suất & cài đặt màn hình TFT:**
  - Chuyển nhanh 4 chế độ (`AI`, `Kết hợp`, `Một Laptop`, `Hai Laptop`) kèm sơ đồ phân bổ chi tiết.
  - Tùy chỉnh thời gian tắt màn hình, ngôn ngữ (`EN` / `中文`), khóa xoay màn hình và tự tắt màn hình khi chờ.
- **Quản lý tài khoản Xiaomi & nhiều củ sạc:**
  - Đăng nhập **QR Xiaomi** (hỗ trợ vùng **Trung Quốc CN** và **Việt Nam / Quốc tế SG**) hoặc mở trang xác nhận trực tiếp ngay trên điện thoại để tự động lấy `MAC`, `Device Token` và `BLE Bind Key` lưu cục bộ.
  - Hỗ trợ lưu nhiều củ sạc, chuyển đổi 1 chạm, thêm/sửa/xóa thiết bị, quét BLE gần đây, sao chép/dán cấu hình JSON và đăng xuất tài khoản Mi mà vẫn giữ nguyên khóa BLE cục bộ.
- **Giao diện Liquid Glass & Dark Mode:**
  - Hỗ trợ **Sáng / Tối / Hệ thống** cùng **5 preset nền** (*Thuần trắng / Thuần đen, Kính xanh, Bạc hà, Kem ấm, Liquid Glass*).
  - Sticky Fade Header kiểu Gemini và thanh dock nổi `LiquidGlassBottomBar` đồng bộ màu nền.
- **Widget Liquid Glass cho Honor MagicOS 11:**
  - 3 kích thước trong suốt thuần (`TFT 4×2`, `Thanh 4×1`, `Gọn 2×2`) hỗ trợ `feature_support_transparent_card=true`, kết hợp dịch vụ chạy ngầm 24/7 cập nhật trực tiếp ra màn hình chính.
- **Cập nhật OTA ngay trong ứng dụng:**
  - Tự động kiểm tra, tải xuống và cài đặt phiên bản mới trực tiếp từ [GitHub Releases](https://github.com/Thuan20Vnx/Cuktech10Ultra/releases).

---

## Cài đặt & Cập nhật

1. Tải tệp `CUKTECH-10U-release.apk` mới nhất tại trang [Releases](https://github.com/Thuan20Vnx/Cuktech10Ultra/releases/latest).
2. Cài đặt trên Android 8.0+ (API 26+) và cấp quyền Bluetooth (`Thiết bị ở gần`).
3. Mở **Cài đặt → Quét QR Mi** để tự động lấy khóa BLE hoặc **Thêm củ sạc** thủ công.
4. Các bản cập nhật sau có thể tải & cài đặt trực tiếp trong **Cài đặt → Cập nhật ứng dụng (OTA)**.

---

## Cấu trúc mã nguồn

```text
app/src/main/java/com/cuktech/ultra/
├── ble/        # Quản lý kết nối GATT, đọc/ghi MIoT BLE
├── cloud/      # Đăng nhập QR Xiaomi Cloud (CN / SG) lấy Token & Beacon Key
├── crypto/     # Mã hóa/giải mã MIoT BLE (RC4 / AES-CCM)
├── data/       # Lưu cấu hình cục bộ, danh sách đa thiết bị, theme & preset
├── network/    # Trình kiểm tra, tải xuống & cài đặt cập nhật OTA
├── protocol/   # Mô hình & giải mã khung dữ liệu CUKTECH AD1204U
├── service/    # Foreground Service chạy ngầm 24/7 & BootReceiver
├── ui/         # Giao diện Compose (Dashboard, Ports, Modes, Settings, QR Sheet)
└── widget/     # 3 kích thước Widget Liquid Glass (4×2, 4×1, 2×2)
```

---

## Tự build từ mã nguồn

Yêu cầu **JDK 17** và **Android SDK** (`compileSdk = 37`, `minSdk = 26`).

```bash
# Chạy unit test
./gradlew testDebugUnitTest

# Build bản Debug
./gradlew assembleDebug

# Build bản Release (cần keystore ký phát hành cục bộ)
./gradlew assembleRelease
```

---

## Giấy phép

Phát hành theo giấy phép [LICENSE](LICENSE).
