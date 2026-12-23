# 🛒 Tạp Hóa Xanh — Website Bán Tạp Hóa Trực Tuyến

Hệ thống thương mại điện tử bán lẻ tạp hóa & hàng tiêu dùng nhanh (FMCG) hoàn chỉnh theo mô hình **3 vai trò (`Khách hàng` ↔ `Shipper` ↔ `Quản trị viên`)**, tích hợp **VietQR động**, **Google Maps Distance Matrix API (ước tính khoảng cách & ETA)**, **Tạp Hóa Xu**, **Voucher đa tầng**, **Flash Sale**, **Blog**, **CSKH Chatbot 24/7** và lớp bảo mật chuẩn **OWASP Top 10**.

---

## 1. Kiến trúc hệ thống (3 vai trò & Luồng xử lý)

```mermaid
flowchart LR
    U["👤 Khách hàng\n(Storefront)"] -->|HTTP / AJAX + CSRF| C["Web & REST Controllers\n(Store, Auth, Engagement, API)"]
    S["🚚 Shipper\n(/shipper)"] -->|ShipperAuthInterceptor| C
    A["⚙️ Quản trị viên\n(/admin)"] -->|AdminAuthInterceptor| C

    C --> Svc["Tầng Nghiệp vụ (Services)\nOrder, Cart, Voucher, Xu, OTP,\nVietQR, DeliveryEstimate, RateLimit"]
    Svc --> Repo["Spring Data JPA\n(13 Repositories + Atomic SQL)"]
    Repo --> DB[("H2 Embedded DB\n./data/taphoa_db")]

    Svc -.->|Tùy chọn API Key| GM["🗺️ Google Maps\nDistance Matrix API"]
    Svc -.->|Dynamic QR| VQ["🏦 VietQR\n(TPBank / 14 Ngân hàng)"]
```

---

## 2. Cấu hình môi trường & Chạy nhanh 1 chạm

- **Ngôn ngữ & Runtime:** Java 17 (`--release 17`), tương thích biên dịch/chạy trên JDK 17–27
- **Build tool:** Maven Wrapper (`.\mvnw.cmd` — Maven 3.9.9, không cần cài Maven ngoài)
- **Cơ sở dữ liệu:** H2 Embedded lưu file cục bộ (`./data/taphoa_db.mv.db`), tự động nạp dữ liệu mẫu và nâng cấp schema an toàn khi khởi động

### Cách 1: Chạy trực tiếp trên IntelliJ IDEA (Khuyên dùng)
1. Mở thư mục dự án trong **IntelliJ IDEA** (IDE tự nhận diện `pom.xml`).
2. Mở file `src/main/java/com/taphoaxanh/TapHoaOnlineApplication.java` và nhấn **Run** (▶).
3. Trình duyệt mặc định sẽ **tự động mở** tại `http://localhost:8080` ngay khi server khởi động thành công.

### Cách 2: Chạy bằng Terminal
```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

### Cấu hình biến môi trường (Tùy chọn)
Sao chép `.env.example` và cấu hình nếu triển khai thực tế:
- `APP_ADMIN_DEFAULT_PASSWORD`: Mật khẩu khởi tạo cho tài khoản Admin/Shipper mặc định
- `GOOGLE_MAPS_API_KEY`: API key **Google Maps Distance Matrix** để tính quãng đường & thời gian giao thực tế (nếu để trống, hệ thống tự dùng bộ ước tính thông minh theo quận/huyện TP.HCM & tỉnh lân cận)
- `APP_OTP_DEMO_MODE`: `true` (hiển thị hộp SMS Demo cục bộ) / `false` (tắt ở môi trường production)

---

## 3. Đường dẫn truy cập & Tài khoản Demo

| Vai trò | Đường dẫn truy cập | Tài khoản mặc định |
| :--- | :--- | :--- |
| **Trang Khách hàng (Storefront)** | http://localhost:8080 | Đăng nhập bằng **SĐT + OTP SMS** (tự đăng ký mới với bất kỳ SĐT VN hợp lệ nào) |
| **Cổng Đăng nhập 3 vai trò** | http://localhost:8080/login | Chuyển đổi trực tiếp giữa **Khách hàng / Shipper / Admin** |
| **Cổng Giao hàng (Shipper)** | http://localhost:8080/shipper | `shipper1` / `123456` (*Nguyễn Văn Giao*) hoặc `shipper2` / `123456` (*Trần Minh Tốc*) |
| **Trang Quản trị (Admin)** | http://localhost:8080/admin | `admin` / `123456` |
| **Kiểm tra sức khỏe hệ thống** | http://localhost:8080/health | JSON trạng thái `UP` kèm `X-Request-Id` |

---

## 4. Danh sách đầy đủ các chức năng

### A. Phân hệ Khách hàng (Storefront)
- **Trang chủ & Danh mục (`/`):** Banner khuyến mãi, **5 danh mục** (Đồ uống, Bánh kẹo, Gia vị, Nhu yếu phẩm, Đồ gia dụng) và **20 sản phẩm** tạp hóa Việt Nam quen thuộc kèm ảnh minh họa & giá VNĐ.
- **Tìm kiếm tiếng Việt không dấu & Lọc:** Gõ không dấu (VD: `sua tuoi`, `mi hao hao`, `gao st25`), lọc theo danh mục, sắp xếp theo nổi bật / giá tăng dần / giá giảm dần.
- **Chi tiết sản phẩm (`/product/{id}`):** Hiển thị giá, đơn vị tính, tồn kho thực tế, nút chia sẻ mạng xã hội (Facebook, X, sao chép link) và **Đánh giá sản phẩm (Verified Buyer)** — chỉ khách đã hoàn thành đơn mua sản phẩm đó mới được đánh giá (`1–5 sao`, `5–1000` ký tự), thưởng `+300 Tạp Hóa Xu` cho đánh giá đầu tiên (chống spam), sản phẩm chưa có đánh giá hiển thị *"Chưa có đánh giá"*.
- **Đăng nhập SĐT + OTP SMS (`/login`) & Tài khoản (`/account`):** Chuẩn hóa SĐT đồng nhất (`+84`, khoảng trắng, dấu gạch ngang), lưu hồ sơ Họ tên & Địa chỉ giao hàng mặc định để đặt hàng 1 chạm.
- **Giỏ hàng AJAX (`/cart`):** Thêm/sửa/xóa sản phẩm không tải lại trang, hiển thị phí giao tiêu chuẩn và tiến độ cần mua thêm để đạt **Freeship từ 200.000₫**.
- **Thanh toán đa tầng & VietQR động (`/checkout`):**
  - Tự điền thông tin từ tài khoản hoặc chọn **"Giao tới địa chỉ / người nhận khác"** (không ghi đè hồ sơ mặc định).
  - Chọn **Giao tiêu chuẩn** (`15.000₫`, Freeship từ `200.000₫`) hoặc **Giao hỏa tốc 2 giờ** (`30.000₫`).
  - **Ước tính khoảng cách (`km`) & Thời gian giao dự kiến (ETA)** cập nhật tức thì qua `/api/delivery/estimate` (Google Maps Distance Matrix API + fallback theo khu vực).
  - Giảm giá đa tầng: kết hợp đồng thời **Voucher** (kiểm tra ngày bắt đầu, hạn dùng, tổng lượt & giới hạn lượt/khách) + **Tạp Hóa Xu** (`1 Xu = 1₫`).
  - Thanh toán **COD** hoặc **Chuyển khoản VietQR động** (TPBank – `0766959252` – `VO CONG DANH`, tự nhúng sẵn số tiền & tên khách + mã đơn).
  - Chống bấm đúp nút đặt hàng (double-submit prevention).
- **Tra cứu đơn hàng & Hậu mãi (`/orders/track`):**
  - Tra cứu bảo mật bằng **Mã đơn + SĐT** (hỗ trợ `+84`/dấu cách, có Rate Limit).
  - Hiển thị tiến trình, **dự kiến giao đến (ETA)**, **Shipper phụ trách**, bảng kê tài chính 5 dòng và hóa đơn in (`/orders/{code}/invoice`).
  - Khách đăng nhập OTP có thể **tự hủy đơn** khi còn `Chờ xác nhận` (tự hoàn kho, hoàn lượt Voucher & hoàn Xu) và gửi **yêu cầu Đổi trả / Hoàn tiền** (`/orders/{code}/return`) cho đơn đã hoàn thành (hoàn về Tạp Hóa Xu hoặc chuyển khoản ngân hàng).

### B. Phân hệ Marketing, Tương tác & CSKH
- **Kho Voucher (`/vouchers`):** Danh sách mã khuyến mãi đang hiệu lực (`GIAM10K`, `TAPHOA15`), sao chép mã 1 chạm.
- **Tạp Hóa Xu (`/xu`):** Điểm danh theo lịch tuần (`Thứ 2` – `Chủ nhật`: `+100` đến `+1.000 Xu`), hoàn `1%` Xu khi hoàn thành đơn, thưởng `+300 Xu` đánh giá đầu tiên và **Sổ cái giao dịch (Transaction Ledger)** minh bạch.
- **Flash Sale (`/flash-sale`):** Danh sách ưu đãi giảm sâu kèm đồng hồ đếm ngược thời gian thực.
- **Blog & Content Marketing (`/blog`):** 4 bài viết mẹo đi chợ/nấu ăn có đếm lượt xem và bình luận (yêu cầu đăng nhập OTP).
- **Trợ lý CSKH Chatbot 24/7 & Liên hệ (`/contact`):** Widget chat nổi tra cứu trực tiếp sản phẩm (lọc từ đệm tự nhiên như `"gia mi hao hao"`), voucher, phí ship; trang gửi phiếu hỗ trợ có Rate Limit.

### C. Phân hệ Giao hàng (Shipper — `/shipper`)
- Đăng nhập riêng bằng BCrypt, chỉ hiển thị các đơn hàng được Admin phân công cho chính Shipper đó (chống IDOR).
- Thống kê nhanh: Chờ nhận giao, Đang giao, Đã giao thành công, Tổng tiền COD đã thu.
- Mỗi đơn hiển thị rõ **Số tiền cần thu COD** (`0₫` nếu khách đã thanh toán VietQR `PAID`), **Khoảng cách & Hạn giao**, nút **🗺️ Mở Google Maps dẫn đường** 1 chạm, và 3 thao tác: **Nhận đơn & Bắt đầu đi giao**, **Xác nhận Giao thành công** (tự đánh dấu COD `PAID`, lưu `deliveredAt`, tự thưởng 1% Xu cho khách) hoặc **Báo giao thất bại** (ghi lý do + tự hoàn kho/Voucher/Xu).

### D. Phân hệ Quản trị (Admin — `/admin`)
- **Tổng quan (`/admin`):** Thống kê doanh thu thực (loại trừ đơn `CANCELLED` & `RETURNED`), số đơn chờ xác nhận, cảnh báo hàng sắp hết, biểu đồ doanh thu 7 ngày & cơ cấu danh mục (`Chart.js`).
- **Sản phẩm & Kho (`/admin/products`) & Danh mục (`/admin/categories`):** CRUD đầy đủ, upload ảnh an toàn (kiểm tra magic bytes, chặn `.svg`).
- **Đơn hàng (`/admin/orders`):** Lọc theo trạng thái/SĐT chuẩn hóa, **Phân công Shipper nội bộ**, chọn đơn vị vận chuyển (GHN, GHTK, J&T, Viettel Post), cập nhật trạng thái theo **Order State Machine**, **Đối soát `PaymentStatus`** (`UNPAID` / `PAID` / `REFUNDED`, cảnh báo nếu đơn VietQR chưa nhận tiền), in hóa đơn và **Xuất CSV UTF-8 BOM** chuẩn Excel.
- **Đội ngũ Shipper (`/admin/shippers`):** Tạo tài khoản Shipper, bật/khóa hoạt động, theo dõi số đơn đang giao & hoàn thành.
- **Mã giảm giá (`/admin/vouchers`):** Tạo/bật/tắt/xóa Voucher với kiểm tra chặt `PERCENT 1..100`, `FIXED >= 1.000₫`, `startDate <= expiryDate`, `maxUsagePerCustomer`.
- **Khách hàng (`/admin/customers`), Phản hồi CSKH (`/admin/support`), Cấu hình VietQR (`/admin/bank-config`) & Tài khoản Admin (`/admin/account`).**

---

## 5. Bảo mật & Kiểm thử tự động

- **Bảo mật (OWASP):** Spring Security + `BCryptPasswordEncoder(10)`, xoay vòng Session ID khi đăng nhập/đăng xuất, kích hoạt CSRF toàn cục (cả Form & AJAX), header `Content-Security-Policy` / `X-Frame-Options` / `X-Content-Type-Options`, chống IDOR (`403 Forbidden`), Rate Limiting trên OTP / tra cứu đơn / liên hệ, cập nhật nguyên tử (Atomic SQL + `@Version`) chống bán âm kho & vượt lượt Voucher.
- **Kiểm thử tự động:** **`14/14` test tích hợp (MockMvc) đạt 100%** trong `TapHoaOnlineApplicationTests.java`, kèm CI GitHub Actions (`.github/workflows/ci.yml`), `Dockerfile`, `docs/ADR.md` và `docs/RUNBOOK.md`.
