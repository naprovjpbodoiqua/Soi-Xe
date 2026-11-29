# Soi Xe (v1.2.0)

Ứng dụng Android quản lý xe ô tô cá nhân theo phong cách Drivvo — sạch sẽ, không quảng cáo, không paywall, lưu trữ offline trên máy và sao lưu tùy chọn lên Google Drive.

## Tính năng chính
- **Timeline nhật ký:** Theo dõi lịch sử Đổ xăng và Chi phí / Bảo dưỡng theo trục thời gian, tự động tính quãng đường (`+km`) và mức tiêu hao (`km/L`, `L/100km`).
- **Báo cáo & Biểu đồ:** Chọn khoảng thời gian linh hoạt (hoặc mốc *Tháng này*, *30 ngày*, *Năm nay*, *Tất cả*) với biểu đồ tròn cơ cấu chi phí theo từng danh mục, biểu đồ cột theo ngày/tháng và biểu đồ xu hướng `km/L`.
- **Giá xăng Petrolimex:** Tự động đồng bộ giá bán lẻ Petrolimex theo **Vùng 1 / Vùng 2** và loại nhiên liệu (*RON 95-III, RON 95-V, E5 RON 92, Dầu DO*), có lưu cache offline để tự sửa tay khi mất mạng.
- **Định vị & Bản đồ Google Maps 2D:** Tự động lấy GPS khi thêm bản ghi mới, cho phép kéo bản đồ 2D để chỉnh ghim vị trí và mở trực tiếp trên Google Maps.
- **Ảnh hoá đơn:** Chụp trực tiếp bằng Camera hoặc chọn từ Album, xem phóng to toàn màn hình.
- **Tùy biến & Sao lưu:** Tự thêm/đổi màu từng danh mục chi phí; sao lưu & khôi phục toàn bộ dữ liệu + ảnh thành 1 file `.zip` (lưu thẳng vào Google Drive qua SAF) và xuất báo cáo Excel (`.csv`).

## Cách build từ mã nguồn
1. Mở thư mục dự án bằng **Android Studio** (hoặc chạy Gradle với JDK 17 & Android SDK 35).
2. Để build bản Debug:
   ```bash
   ./gradlew assembleDebug
   ```
3. Để build bản Release (tự cấu hình file `soxe-release.jks` ở thư mục gốc nếu muốn ký APK riêng):
   ```bash
   ./gradlew assembleRelease
   ```
