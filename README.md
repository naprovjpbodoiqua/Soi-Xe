# Soi Xe (v1.7.0)

Ứng dụng Android quản lý xe ô tô cá nhân theo phong cách Drivvo — sạch sẽ, không quảng cáo, không paywall, lưu trữ offline trên máy và sao lưu tùy chọn lên Google Drive.

## Tính năng chính
- **Timeline nhật ký:** Theo dõi lịch sử Đổ xăng và Chi phí / Bảo dưỡng theo trục thời gian, tự động tính quãng đường (`+km`), mức tiêu hao (`km/L`, `L/100km`) và hỗ trợ lọc/tìm kiếm nhanh.
- **Đổ xăng thông minh (+):** Tích hợp trực tiếp chọn **Loại nhiên liệu** (*RON 95-III, RON 95-V, E5 RON 92, Dầu DO*) và **Vùng giá Petrolimex (Vùng 1 / Vùng 2)** ngay trong hộp thoại Đổ xăng, tự nạp đơn giá mới nhất và quy đổi số lít ↔ tổng tiền.
- **Tra cứu & Lưu trữ đăng kiểm:**
  - Tự động định dạng biển số chuẩn Việt Nam (`xxx-xxxxx` / `xxx-xxxx`), màu biển số (`Trắng T` / `Vàng V` / `Xanh X`), số tem/GCN (`XX-1234567`) và 6 số cuối số khung.
  - Mở cổng tra cứu chính thức của Cục Đăng kiểm VN (`gcndangkiem.vr.org.vn` & `app.vr.org.vn/ptpublic`) ngay trong app kèm nút chép nhanh thông tin.
  - Lưu trữ nhiều **tệp PDF, tài liệu, ảnh chụp đăng kiểm / bảo hiểm** trong mục Hồ sơ đăng kiểm, chạm để mở xem ngay.
- **Địa điểm quen thuộc & Bản đồ Google Maps 2D:**
  - Lưu danh sách địa điểm hay đi (nhà, cây xăng, gara) bằng GPS hiện tại hoặc kéo ghim trên bản đồ 2D; tự điền tên địa điểm khi đứng gần (`≤ 150m`) hoặc chọn nhanh bằng 1 chạm.
- **Đính kèm hoá đơn & tệp (PDF/Ảnh):** Chụp ảnh bằng Camera, chọn ảnh từ Album hoặc đính kèm tệp PDF/tài liệu (tối đa 25 MB) cho từng khoản chi phí, xem phóng to hoặc mở trực tiếp từ Timeline.
- **Báo cáo & Biểu đồ trực quan:** Chọn khoảng thời gian linh hoạt (*Tháng này*, *30 ngày*, *Năm nay*, *Tất cả*, hoặc *Từ ngày – Đến ngày*) với biểu đồ tròn cơ cấu chi phí, biểu đồ cột chồng theo ngày/tháng và biểu đồ xu hướng `km/L` có animation mượt mà.
- **Tùy biến, Kiểm soát nhập liệu & Sao lưu:** Giới hạn chữ số an toàn kèm dấu phân cách hàng nghìn trực tiếp khi gõ; tự thêm/đổi màu từng danh mục chi phí; sao lưu & khôi phục toàn bộ dữ liệu + ảnh + tệp đính kèm thành 1 file `.zip` (lưu thẳng vào Google Drive qua SAF) và xuất báo cáo Excel (`.csv`).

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
