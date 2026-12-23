# 🛒 Tạp Hóa Xanh — Website Bán Tạp Hóa Trực Tuyến

> Ứng dụng thương mại điện tử **Website Bán Tạp Hóa Trực Tuyến** hoàn chỉnh bằng **Java 17 + Spring Boot 3.4.5 + Thymeleaf + H2 Embedded Database**. Thiết kế chuẩn để mở và chạy ngay chỉ với **1 nút bấm Run trên IntelliJ IDEA** (tự động nạp dữ liệu mẫu và tự động mở trình duyệt tại `http://localhost:8080`).

---

## 1. Công nghệ & Cấu hình hệ thống

| Thành phần | Công nghệ / Phiên bản | Mô tả |
|---|---|---|
| **Ngôn ngữ** | Java 17 (`--release 17`) | Tương thích mượt trên cả **JDK 17** và **JDK 27**, không dùng Lombok |
| **Backend Framework** | Spring Boot `3.4.5` | Spring Web MVC, Spring Data JPA, Bean Validation |
| **Frontend (UI/UX)** | Thymeleaf + CSS3 + Vanilla JS + Chart.js | Giao diện xanh lá – cam hiện đại, Responsive Desktop & Mobile, AJAX mượt mà |
| **Cơ sở dữ liệu** | H2 Embedded Database (File mode) | Lưu file tại `./data/taphoa_db.mv.db`, tự tạo bảng & nạp dữ liệu mẫu ở lần chạy đầu |
| **Build Tool** | Maven + Maven Wrapper (`mvnw.cmd`) | Tích hợp sẵn Maven `3.9.9`, không cần cài Maven toàn cục |
| **Thanh toán QR** | VietQR QuickLink (`VietQrService`) | Tự động sinh mã QR chuyển khoản ngân hàng đúng số tiền & tên khách hàng |
| **Tự động mở Web** | `ApplicationReadyEvent` (`BrowserLauncher`) | Tự mở trình duyệt mặc định trỏ tới `http://localhost:8080` khi server sẵn sàng |

---

## 2. Hướng dẫn chạy nhanh

### Cách 1: Chạy trực tiếp trên IntelliJ IDEA (Khuyến nghị — 1 nút bấm Run)
1. Mở **IntelliJ IDEA** → Chọn **Open** → Trỏ tới thư mục `Final_projects`.
2. Đợi IntelliJ đồng bộ `pom.xml` tự động (vài giây).
3. Chọn cấu hình **`TapHoaOnlineApplication`** trên thanh công cụ (hoặc mở `src/main/java/com/taphoaxanh/TapHoaOnlineApplication.java`) và bấm **▶ Run**.
4. Trình duyệt mặc định sẽ **tự động bật thẳng vào `http://localhost:8080`**.

### Cách 2: Chạy bằng Terminal (Windows PowerShell)
```powershell
.\mvnw.cmd spring-boot:run
```

### Cách 3: Đóng gói & chạy file JAR / Docker
```powershell
.\mvnw.cmd clean package
java -jar target/taphoa-online-1.0.0.jar
```
Hoặc chạy bằng **Docker** (chế độ Production bảo mật sẵn):
```bash
docker build -t taphoaxanh:latest .
docker run -p 8080:8080 -e APP_ADMIN_DEFAULT_PASSWORD="MatKhauManh@2026" taphoaxanh:latest
```

---

## 2.5. Kiến trúc hệ thống & Bảo mật (Security & Production Hardening)

```mermaid
flowchart LR
    Browser["Khách hàng & Admin (Browser)"] -->|HTTPS/HTTP + CSRF + X-Request-Id| Sec["Spring Security + RequestIdFilter"]
    Sec --> Store["StoreController & CustomerAuthController (OTP + Rate Limit)"]
    Sec --> API["CartApiController & VoucherApiController (@Valid DTO)"]
    Sec --> Admin["6 Admin Controllers (Dashboard, Product, Category, Order, Voucher, Settings)"]
    Store --> Svc["Services: Cart, Catalog, Order (Atomic SQL + State Machine), Otp, VietQr, Voucher, FileUpload"]
    API --> Svc
    Admin --> Svc
    Svc --> DB[("H2 Embedded / RDBMS + Uploads")]
```

- **Bảo mật mật khẩu & phiên:** `Spring Security` + **`BCryptPasswordEncoder(10)`** (không dùng SHA-256), bật **CSRF** toàn cục (form & AJAX), **Security Headers** (`X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`), xoay vòng `sessionId` chống Session Fixation và **Rate Limiting** cho OTP & Admin Login.
- **Bảo vệ dữ liệu cá nhân & Chống IDOR (Nghị định 13/2023 & Luật BVDLCN):** Chặn truy cập chéo `/order-success/{code}` & `/orders/{code}/invoice` (`403 Forbidden`); tra cứu đơn hàng vãng lai yêu cầu đồng thời **Mã đơn + SĐT**; ẩn mã OTP demo trong profile `prod`.
- **Chống Stored XSS & Concurrency:** Upload ảnh chỉ chấp nhận **PNG/JPG/WEBP kèm kiểm tra magic bytes** (chặn `.svg`); chống bán lố (oversell) và dùng lố voucher bằng **Atomic Conditional SQL + `@Version`**; kiểm soát vòng đời đơn hàng bằng **Order State Machine**.
- **Tài liệu kỹ thuật & Vận hành:** Xem thêm [docs/ADR.md](docs/ADR.md) (quyết định kiến trúc & mở rộng 10x), [docs/RUNBOOK.md](docs/RUNBOOK.md) (vận hành, `/health`, backup & KPI), [.env.example](.env.example), [Dockerfile](Dockerfile), [.github/workflows/ci.yml](.github/workflows/ci.yml) và [LICENSE](LICENSE).

---

## 3. Đường dẫn truy cập & Dữ liệu đăng nhập thử nhanh

| Khu vực | Đường dẫn | Tài khoản / Dữ liệu thử nhanh |
|---|---|---|
| **Trang Khách hàng (Storefront)** | http://localhost:8080 | Mua sắm, lọc, tìm kiếm ngay không cần đăng nhập |
| **Đăng nhập Khách hàng (SĐT + OTP)** | http://localhost:8080/login | SĐT mẫu có sẵn hồ sơ: `0918765432` hoặc `0901234567` (hoặc nhập SĐT mới bất kỳ) |
| **Giỏ hàng** | http://localhost:8080/cart | Cập nhật số lượng / xóa sản phẩm bằng AJAX |
| **Thanh toán 1 chạm + Voucher + VietQR** | http://localhost:8080/checkout | Mã giảm giá mẫu: **`GIAM10K`**, **`TAPHOA15`** |
| **Tra cứu đơn hàng** | http://localhost:8080/orders/track | Mã mẫu: `THX-20261216-1002` hoặc SĐT `0918765432` |
| **Trang Quản trị viên (Admin)** | http://localhost:8080/admin | Tài khoản: **`admin`** / Mật khẩu: **`123456`** |
| **H2 Database Console** | http://localhost:8080/h2-console | JDBC URL: `jdbc:h2:file:./data/taphoa_db`, User: `sa`, Password: *(để trống)* |

---

## 4. Danh sách đầy đủ các thành phần chức năng

### A. Trang Khách hàng (Storefront)

| STT | Thành phần chức năng | Đường dẫn | Mô tả chi tiết |
|---|---|---|---|
| 1 | **Trang chủ & Gian hàng** | `/` | Banner khuyến mãi, thanh 5 danh mục hàng hóa, khu vực sản phẩm nổi bật bán chạy và toàn bộ danh sách sản phẩm kèm ảnh bao bì SVG. |
| 2 | **Tìm kiếm, Lọc & Sắp xếp** | `/?keyword=...&categoryId=...&sort=...` | Tìm theo tên/mô tả sản phẩm, lọc theo danh mục, sắp xếp theo nổi bật, giá tăng dần, giá giảm dần, tên A→Z, mới nhất. |
| 3 | **Chi tiết sản phẩm & Đánh giá ⭐** | `/product/{id}`, `POST /product/{id}/review` | Hiển thị ảnh lớn, giá bán VNĐ, giá gốc & % giảm giá, đơn vị tính (`gói`, `chai`, `lon`, `lốc`, `túi 5kg`...), tồn kho thực tế, sản phẩm cùng danh mục, **điểm sao trung bình (1–5 ⭐)**, danh sách nhận xét và form gửi đánh giá. |
| 4 | **Giỏ hàng AJAX mượt mà** | `/cart`, `/api/cart/**` | Thêm vào giỏ từ mọi trang kèm thông báo Toast, cập nhật số lượng `+/-`, xóa mặt hàng, kiểm tra giới hạn tồn kho và tự động tính tổng tiền không cần tải lại trang. |
| 5 | **Đăng nhập Khách hàng bằng SĐT + SMS OTP** | `/login`, `/login/send-otp`, `/login/verify-otp` | Nhập SĐT Việt Nam → sinh mã **OTP 6 chữ số** (hiệu lực 3 phút, tối đa 5 lần nhập sai) → hiển thị khung SMS Demo (kèm nút **Điền nhanh**) & ghi log Console IntelliJ. |
| 6 | **Hồ sơ & Lịch sử đơn của Khách hàng** | `/account`, `/account/profile`, `/logout` | Khách mới nhập Họ tên & Địa chỉ giao hàng **1 lần duy nhất**; khách cũ tự động nạp thông tin nhận hàng và xem toàn bộ lịch sử đơn hàng của mình. |
| 7 | **Thanh toán nhanh 1 chạm + Mã giảm giá (Voucher)** | `/checkout`, `POST /api/voucher/apply` | Tự động điền Họ tên, SĐT, Địa chỉ từ tài khoản đã xác thực OTP (không cần nhập lại). Hỗ trợ áp dụng Voucher (`GIAM10K`, `TAPHOA15`) tính giảm giá trực tiếp bằng AJAX và **tự động trừ tồn kho** khi đặt đơn. |
| 8 | **Thanh toán chuyển khoản tự sinh mã VietQR** | `/checkout`, `/order-success/{orderCode}` | Hỗ trợ **COD** và **Chuyển khoản VietQR**: tự động sinh mã QR theo cấu hình ngân hàng (mặc định **TPBank `0766959252` — `VO CONG DANH`**), tự động điền đúng **số tiền sau giảm giá** và **Tên khách hàng + Mã đơn (`THX-...`)** trong nội dung chuyển khoản, kèm nút sao chép nhanh. |
| 9 | **In hóa đơn / Lưu PDF (Khách hàng)** | `/orders/{orderCode}/invoice` | Mở trang hóa đơn chuẩn in ấn (`@media print`) gồm chi tiết mặt hàng, giảm giá Voucher, tổng thanh toán và mã VietQR. |
| 10 | **Tra cứu đơn, Tự hủy & Đổi trả/Hoàn tiền** | `/orders/track`, `/orders/{code}/cancel`, `/orders/{code}/return` | Tra cứu bằng **Mã đơn + SĐT** (hoặc tự hiện khi đăng nhập OTP); hỗ trợ **khách tự hủy đơn** khi còn Chờ xác nhận và **gửi yêu cầu Đổi trả/Hoàn tiền** (hoàn vào ví Tạp Hóa Xu hoặc chuyển khoản ngân hàng) cho đơn Hoàn thành. |
| 11 | **Tạp Hóa Xu (Gamification & Giảm giá đa tầng)** | `/xu`, `POST /xu/checkin` | Điểm danh hằng ngày nhận **+100 → +1.000 Xu**, hoàn **1% Xu** mỗi đơn hoàn thành, xem sổ cái giao dịch và **dùng Xu trừ tiền chung với Voucher** (`1 Xu = 1₫`). |
| 12 | **Kho Voucher & Flash Sale Giờ Vàng** | `/vouchers`, `/flash-sale` | Xem toàn bộ mã khuyến mãi kèm nút sao chép nhanh; trang Flash Sale đếm ngược thời gian thực hiển thị các sản phẩm đang giảm giá sâu. |
| 13 | **Blog Mẹo đi chợ, Bình luận & Social Share** | `/blog`, `/blog/{slug}`, `/product/{id}` | Bài viết chia sẻ mẹo đi chợ/nấu ăn có lọc danh mục, tăng lượt xem, bình luận (yêu cầu đăng nhập) và cụm nút chia sẻ MXH (Facebook, X/Twitter, Copy link). |
| 14 | **Liên hệ Phản hồi & Trợ lý Chatbot CSKH 24/7** | `/contact`, `POST /api/chat/assist` | Form gửi khiếu nại/góp ý (Admin xử lý tại `/admin/support`) và bong bóng **Trợ lý CSKH nổi** trả lời nhanh phí ship, voucher, Xu, đổi trả và gợi ý sản phẩm trực tiếp. |
| 15 | **Trang thông báo lỗi thân thiện** | `/error` | Thay thế Whitelabel Error Page bằng giao diện tiếng Việt gọn đẹp. |

---

### B. Trang Quản trị viên (Admin Panel — `/admin`)
> Toàn bộ đường dẫn `/admin/**` được bảo vệ bởi `Spring Security` + `AdminAuthInterceptor` (xác thực phiên `HttpSession` có xoay vòng sessionId, mật khẩu băm **`BCryptPasswordEncoder(10)`**, bật **CSRF** & **Rate Limiting**).

| STT | Module quản trị | Đường dẫn | Chức năng chi tiết |
|---|---|---|---|
| 1 | **Đăng nhập / Đăng xuất Admin** | `/admin/login`, `/admin/logout` | Xác thực quản trị viên với tài khoản mặc định `admin` / `123456` (có Rate Limit chống brute-force). |
| 2 | **Tổng quan & Biểu đồ (Dashboard)** | `/admin` | - 4 thẻ thống kê nhanh: **Doanh thu hoàn thành**, **Đơn hàng mới (Chờ xác nhận)**, **Tổng sản phẩm**, **Cảnh báo hàng sắp hết (`≤ 10`)**.<br>- **Biểu đồ cột Doanh thu 7 ngày gần nhất** & **Biểu đồ tròn Cơ cấu trạng thái đơn** (Chart.js, tổng hợp bằng SQL).<br>- Bảng cảnh báo tồn kho thấp & danh sách đơn hàng gần đây. |
| 3 | **Quản lý Sản phẩm & Tồn kho** | `/admin/products`, `/new`, `/{id}/edit`, `/{id}/stock`, `/{id}/toggle-active`, `/{id}/delete` | - **CRUD đầy đủ** sản phẩm (tên, giá bán, giá gốc khuyến mãi, đơn vị tính, tồn kho, danh mục, nổi bật).<br>- **Tải ảnh an toàn từ máy tính** (chỉ nhận PNG/JPG/WEBP kèm kiểm tra magic bytes, chặn `.svg`).<br>- **Cập nhật nhanh tồn kho** & **Bật / Tắt trạng thái bán** bằng 1 cú nhấp chuột. |
| 4 | **Quản lý Danh mục** | `/admin/categories`, `/save`, `/{id}/delete` | Thêm, sửa, đổi biểu tượng emoji, sắp xếp thứ tự hiển thị và xóa danh mục (kiểm tra ràng buộc nếu còn sản phẩm). |
| 5 | **Quản lý Đơn hàng, Vận chuyển, Đổi trả, In & Xuất Excel** | `/admin/orders`, `/{id}`, `/{id}/status`, `/{id}/invoice`, `/export` | - Chọn **Đơn vị vận chuyển** (GHN, GHTK, J&T, Viettel Post, Shipper nội bộ).<br>- Kiểm soát **State Machine** (`Chờ xác nhận → Đang giao → Hoàn thành → Chờ duyệt đổi trả → Đã hoàn trả / Đã hủy`), tự động thưởng 1% Xu khi Hoàn thành, tự hoàn kho & hoàn Xu khi Hủy/Trả hàng.<br>- **🖨️ In hóa đơn / Lưu PDF** & **📊 Xuất Excel (CSV UTF-8 BOM)**. |
| 6 | **Quản lý Mã giảm giá (Voucher)** | `/admin/vouchers`, `/save`, `/{id}/toggle`, `/{id}/delete` | Tạo mã khuyến mãi giảm tiền trực tiếp (VNĐ) hoặc giảm phần trăm (%), đơn tối thiểu, giảm tối đa, giới hạn lượt dùng, ngày hết hạn. |
| 7 | **Quản lý Khách hàng** | `/admin/customers` | Tổng hợp khách hàng bằng SQL `GROUP BY` SĐT, thống kê tổng đơn, tổng chi tiêu (VNĐ) và xem lịch sử đơn. |
| 8 | **Phản hồi & Khiếu nại CSKH** | `/admin/support`, `/{id}/reply` | Tiếp nhận, phản hồi và đánh dấu hoàn tất các góp ý/khiếu nại từ trang `/contact`. |
| 9 | **Cấu hình Ngân hàng & VietQR** | `/admin/bank-config` | Chọn 1 trong 14 ngân hàng VN, STK, tên chủ tài khoản, mẫu QR và xem trước mã VietQR thực tế. |
| 10 | **Tài khoản Quản trị & Đổi mật khẩu** | `/admin/account`, `/admin/account/password` | Xem thông tin tài khoản Admin và đổi mật khẩu bảo mật (BCrypt). |

---

### C. Danh sách REST API nội bộ (AJAX)

| Method | Endpoint | Chức năng |
|---|---|---|
| `POST` | `/api/cart/add` | Thêm sản phẩm vào giỏ hàng (kiểm tra tồn kho), trả về tổng số lượng & tổng tiền |
| `POST` | `/api/cart/update` | Cập nhật số lượng sản phẩm trong giỏ hàng |
| `POST` | `/api/cart/remove` | Xóa 1 sản phẩm khỏi giỏ hàng |
| `POST` | `/api/cart/clear` | Làm trống giỏ hàng |
| `GET` | `/api/cart/summary` | Lấy trạng thái tóm tắt giỏ hàng hiện tại |
| `POST` | `/api/voucher/apply` | Kiểm tra mã giảm giá, trả về mức giảm, tổng tiền mới và URL VietQR cập nhật |

---

## 5. Thiết kế Cơ sở dữ liệu (H2 Embedded — 9 bảng)

| Tên bảng | Entity Java | Vai trò |
|---|---|---|
| `categories` | `Category` | Danh mục hàng hóa tạp hóa (5 danh mục mẫu) |
| `products` | `Product` | Mặt hàng tạp hóa, giá bán, tồn kho, ảnh bao bì (20 sản phẩm mẫu) |
| `customers` | `Customer` | Tài khoản khách hàng đăng nhập bằng SĐT & SMS OTP |
| `orders` | `CustomerOrder` | Đơn đặt hàng, phương thức thanh toán, voucher, giảm giá, trạng thái |
| `order_items` | `OrderItem` | Chi tiết từng sản phẩm thuộc đơn hàng |
| `vouchers` | `Voucher` | Mã giảm giá khuyến mãi (`GIAM10K`, `TAPHOA15`...) |
| `product_reviews` | `ProductReview` | Đánh giá sao (1–5 ⭐) và bình luận sản phẩm |
| `bank_configs` | `BankConfig` | Cấu hình ngân hàng nhận tiền VietQR |
| `admin_users` | `AdminUser` | Tài khoản quản trị viên (`admin` / `123456`, băm SHA-256 + Salt) |

> **Dữ liệu mẫu tự động nạp (`DataSeeder`):** 5 danh mục (*Đồ uống*, *Mì & Thực phẩm khô*, *Gia vị & Dầu ăn*, *Bánh kẹo & Ăn vặt*, *Nhu yếu phẩm & Gia dụng*), 20 sản phẩm Việt Nam quen thuộc (*Mì Hảo Hảo, Gạo ST25 Ông Cua, Nước mắm Nam Ngư, Dầu ăn Neptune, Coca-Cola, Sữa Vinamilk, Nước giặt OMO, Choco-Pie...*), 2 khách hàng mẫu, 2 đơn hàng mẫu, 2 voucher (`GIAM10K`, `TAPHOA15`), 4 đánh giá mẫu và cấu hình VietQR TPBank.

---

## 6. Cấu trúc thư mục dự án

```text
Final_projects/
├── pom.xml                                    # Maven + Spring Boot 3.4.5 + Java 17
├── mvnw / mvnw.cmd                            # Maven Wrapper (Maven 3.9.9)
├── .run/TapHoaOnlineApplication.run.xml       # Cấu hình Run 1 chạm cho IntelliJ IDEA
├── README.md                                  # Tài liệu tổng quan & danh sách chức năng
└── src/
    ├── main/
    │   ├── java/com/taphoaxanh/
    │   │   ├── TapHoaOnlineApplication.java   # Điểm khởi chạy chính (headless=false)
    │   │   ├── config/
    │   │   │   ├── AdminAuthInterceptor.java  # Bảo vệ tuyến /admin/**
    │   │   │   ├── BrowserLauncher.java       # Tự động mở trình duyệt khi server sẵn sàng
    │   │   │   ├── DataSeeder.java            # Tự nạp toàn bộ dữ liệu mẫu lần đầu
    │   │   │   └── WebConfig.java             # Đăng ký Interceptor & thư mục /uploads/**
    │   │   ├── controller/
    │   │   │   ├── StoreController.java       # Trang chủ, SP, đánh giá, giỏ, thanh toán, hóa đơn, tra cứu
    │   │   │   ├── CustomerAuthController.java# Đăng nhập SĐT + SMS OTP, hồ sơ khách hàng
    │   │   │   ├── CartApiController.java     # REST API giỏ hàng AJAX
    │   │   │   ├── VoucherApiController.java  # REST API áp dụng Voucher + cập nhật VietQR
    │   │   │   ├── AdminAuthController.java   # Đăng nhập / Đăng xuất Admin
    │   │   │   ├── AdminController.java       # Dashboard, SP, Danh mục, Đơn, In, CSV, Voucher, Khách, VietQR, Tài khoản
    │   │   │   └── GlobalModelAdvice.java     # Bơm cartCount, navCategories, currentCustomer toàn cục
    │   │   ├── dto/                           # CartItem, CheckoutForm, CustomerSummary
    │   │   ├── model/                         # Category, Product, Customer, CustomerOrder, OrderItem, Voucher, ProductReview, BankConfig, AdminUser
    │   │   ├── repository/                    # 8 Spring Data JPA Repositories
    │   │   ├── service/                       # CartService, CatalogService, OrderService, OtpService, VietQrService, VoucherService
    │   │   └── util/AppUtils.java             # Tạo slug, chuyển tiếng Việt không dấu & SHA-256
    │   └── resources/
    │       ├── application.properties         # Port 8080, H2, cookie-only session, upload, auto-browser
    │       ├── static/
    │       │   ├── css/style.css              # Giao diện Responsive xanh lá – cam
    │       │   ├── js/app.js                  # AJAX giỏ hàng, Voucher, VietQR, Toast, Copy
    │       │   └── images/products/*.svg      # 21 hình ảnh bao bì sản phẩm tạp hóa Việt Nam
    │       └── templates/
    │           ├── error.html                 # Trang lỗi tùy chỉnh tiếng Việt
    │           ├── fragments/                 # store-layout.html, admin-layout.html
    │           ├── store/                     # index, product-detail, cart, login, account, checkout, order-success, order-track
    │           └── admin/                     # login, dashboard, products, product-form, categories, orders, order-detail, invoice, vouchers, customers, bank-config, account
    └── test/
        └── java/com/taphoaxanh/TapHoaOnlineApplicationTests.java # Kiểm thử tự động toàn bộ luồng & routes
```
