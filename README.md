# 🛒 Tạp Hóa Xanh — Website Bán Tạp Hóa Trực Tuyến

> Ứng dụng thương mại điện tử bán tạp hóa trực tuyến hoàn chỉnh, xây dựng bằng **Java 17 + Spring Boot 3.4.5 + Thymeleaf + H2 Embedded Database**. Thiết kế chuẩn mực để mở và chạy ngay chỉ với **1 nút bấm Run trên IntelliJ IDEA**, không cần cài đặt MySQL hay máy chủ ngoài.

---

## 1. Tổng quan & Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản | Ghi chú |
|---|---|---|
| **Ngôn ngữ** | Java 17 (`--release 17`) | Tương thích mượt trên cả **JDK 17** và **JDK 27**, không dùng Lombok |
| **Framework** | Spring Boot `3.4.5` | Spring Web MVC, Spring Data JPA, Bean Validation |
| **Giao diện (UI)** | Thymeleaf + CSS3 + Vanilla JS | Responsive Desktop & Mobile, giỏ hàng AJAX mượt mà |
| **Cơ sở dữ liệu** | H2 Embedded Database (File mode) | Lưu tại `./data/taphoa_db.mv.db`, tự động tạo bảng & dữ liệu mẫu |
| **Build Tool** | Maven + Maven Wrapper (`mvnw.cmd`) | Tích hợp sẵn Maven `3.9.9`, không cần cài Maven toàn cục |
| **Auto-Browser** | `ApplicationReadyEvent` (`BrowserLauncher`) | Tự động mở `http://localhost:8080` khi server khởi động xong |

---

## 2. Hướng dẫn cài đặt & Chạy dự án

### Cách 1: Chạy trực tiếp trên IntelliJ IDEA (Khuyến nghị)
1. Mở **IntelliJ IDEA** → Chọn **Open** → Trỏ tới thư mục dự án `Final_projects`.
2. Đợi IntelliJ tự động nhận diện `pom.xml` và đồng bộ dependency Maven.
3. *(Tùy chọn)* Vào **File → Project Structure → Project SDK** chọn **JDK 17** (hoặc dùng JDK 27 sẵn có đều tương thích).
4. Mở file `src/main/java/com/taphoaxanh/TapHoaOnlineApplication.java` và bấm nút **Run (▶)** ở hàm `main`.
5. Server khởi động xong sẽ **tự động mở trình duyệt mặc định** tại `http://localhost:8080`.

### Cách 2: Chạy bằng Terminal (Windows PowerShell)
```powershell
.\mvnw.cmd spring-boot:run
```

### Cách 3: Đóng gói & chạy file JAR độc lập
```powershell
.\mvnw.cmd clean package
java -jar target/taphoa-online-1.0.0.jar
```

---

## 3. Đường dẫn truy cập & Tài khoản mặc định

| Khu vực | Đường dẫn | Tài khoản / Dữ liệu thử nhanh |
|---|---|---|
| **Trang Khách hàng (Storefront)** | http://localhost:8080 | Không cần đăng nhập, mua hàng ngay |
| **Giỏ hàng** | http://localhost:8080/cart | Thêm/sửa/xóa sản phẩm bằng AJAX |
| **Tra cứu đơn hàng** | http://localhost:8080/orders/track | Mã mẫu: `THX-20261216-1002` hoặc SĐT `0918765432` |
| **Trang Quản trị (Admin)** | http://localhost:8080/admin | Tài khoản: **`admin`** / Mật khẩu: **`123456`** |
| **H2 Database Console** | http://localhost:8080/h2-console | JDBC URL: `jdbc:h2:file:./data/taphoa_db`, User: `sa`, Pass: *(trống)* |

---

## 4. Chi tiết các chức năng trong hệ thống

### A. Trang Khách hàng (Storefront)
- **Trang chủ (`/`):** Banner khuyến mãi, thanh 5 danh mục hàng hóa, khu vực sản phẩm nổi bật bán chạy và toàn bộ gian hàng tạp hóa.
- **Tìm kiếm, Lọc & Sắp xếp:** Tìm theo tên sản phẩm, lọc theo danh mục, sắp xếp theo giá tăng/giảm, tên A→Z hoặc mới nhất.
- **Chi tiết sản phẩm (`/product/{id}`):** Hiển thị ảnh bao bì minh họa, giá bán VNĐ, % giảm giá, đơn vị tính (`gói`, `chai`, `lon`, `lốc`, `túi 5kg`...), số lượng tồn kho, mô tả chi tiết và gợi ý sản phẩm cùng danh mục.
- **Giỏ hàng mượt mà (`/cart` & `/api/cart/**`):** Thêm vào giỏ từ bất kỳ trang nào kèm thông báo Toast, tăng/giảm số lượng, xóa mặt hàng và tự động tính tổng tiền không cần reload trang.
- **Đăng nhập Khách hàng bằng SĐT & SMS OTP (`/login`, `/account`):**
  - Khách hàng chỉ cần nhập **Số điện thoại**, nhận mã **OTP 6 chữ số qua SMS** (hiển thị ngay khung tin nhắn SMS Demo + log Console IntelliJ để test cục bộ tức thì, kiến trúc `OtpService` sẵn sàng nối API eSMS/SpeedSMS/Twilio) và xác nhận đăng nhập.
  - Khách mới nhập Họ tên & Địa chỉ giao hàng **1 lần duy nhất** (lưu vào bảng `customers`); khách cũ tự động tải thông tin và xem lịch sử đơn hàng của mình.
- **Thanh toán nhanh 1 chạm & VietQR tự điền tên khách (`/checkout`, `/order-success/{orderCode}`):**
  - **Không cần nhập lại thông tin khi thanh toán** — hệ thống tự động lấy Họ tên, SĐT và Địa chỉ từ tài khoản khách đã đăng nhập OTP.
  - Hỗ trợ **COD** hoặc **Chuyển khoản VietQR**: tự động sinh mã QR theo đúng số tiền và **tự động điền sẵn Tên khách hàng + Mã đơn hàng** vào nội dung chuyển khoản (VD: `TRAN THI LAN ANH THX-20261217-XXXX`), đồng thời **tự động trừ tồn kho** ngay khi đặt đơn.
- **Tra cứu đơn hàng (`/orders/track`):** Kiểm tra tiến trình giao hàng (`Chờ xác nhận → Đang giao → Hoàn thành / Đã hủy`) bằng Mã đơn hàng hoặc Số điện thoại.

### B. Trang Quản trị viên (Admin Panel — `/admin`)
Toàn bộ đường dẫn `/admin/**` được bảo vệ bằng `AdminAuthInterceptor` (xác thực qua `HttpSession`, mật khẩu băm SHA-256 + Salt). Các chức năng cơ bản đầy đủ của một quản trị viên gồm:

| Module | Đường dẫn | Chức năng chi tiết |
|---|---|---|
| **1. Đăng nhập / Đăng xuất** | `/admin/login`, `/admin/logout` | Xác thực phiên quản trị viên với tài khoản mặc định `admin` / `123456`. |
| **2. Tổng quan (Dashboard)** | `/admin` | Thống kê nhanh **Doanh thu đã hoàn thành**, tổng giá trị đơn hợp lệ, **số đơn hàng mới (Chờ xác nhận)**, tổng mặt hàng, **bảng cảnh báo hàng sắp hết (`tồn kho ≤ 10`)** và danh sách đơn hàng gần đây. |
| **3. Quản lý Sản phẩm & Kho** | `/admin/products` | - **CRUD đầy đủ:** Thêm mới (`/new`), chỉnh sửa (`/{id}/edit`), xóa sản phẩm (`/{id}/delete`).<br>- **Tải ảnh trực tiếp từ máy tính** (lưu tại `/uploads/**`) hoặc nhập URL ảnh.<br>- **Cập nhật nhanh số lượng tồn kho** ngay trên bảng danh sách.<br>- **Bật / Tắt trạng thái bán** (`Đang bán` / `Đang ẩn`) bằng 1 cú nhấp chuột.<br>- Lọc sản phẩm theo từ khóa và danh mục. |
| **4. Quản lý Danh mục** | `/admin/categories` | Thêm, sửa, sắp xếp thứ tự hiển thị, đổi icon emoji và xóa danh mục (có kiểm tra ràng buộc không cho xóa danh mục đang chứa sản phẩm). |
| **5. Quản lý Đơn hàng** | `/admin/orders`, `/admin/orders/{id}` | - Lọc đơn hàng theo trạng thái (`Chờ xác nhận`, `Đang giao`, `Hoàn thành`, `Đã hủy`) hoặc theo số điện thoại khách.<br>- Xem chi tiết hóa đơn từng mặt hàng, địa chỉ, phương thức thanh toán.<br>- Cập nhật trạng thái nhanh; **tự động hoàn lại tồn kho** khi chuyển đơn sang `Đã hủy` và trừ lại nếu mở lại đơn. |
| **6. Quản lý Khách hàng** | `/admin/customers` | Tổng hợp danh sách khách hàng đã đặt mua (gom theo SĐT), hiển thị địa chỉ gần nhất, tổng số đơn, tổng chi tiêu (VNĐ), tìm kiếm theo tên/SĐT và liên kết xem toàn bộ lịch sử đơn của khách. |
| **7. Cấu hình Ngân hàng & VietQR** | `/admin/bank-config` | Cài đặt ngân hàng (hỗ trợ TPBank, Vietcombank, MB Bank, Techcombank, BIDV, ACB...), số tài khoản, tên chủ tài khoản, mẫu QR và xem trước mã VietQR thực tế ngay trong trang quản trị. |
| **8. Tài khoản Quản trị** | `/admin/account` | Xem thông tin tài khoản quản trị đang đăng nhập và **đổi mật khẩu** (xác minh mật khẩu cũ, kiểm tra độ dài tối thiểu 6 ký tự). |

---

## 5. Cấu trúc thư mục dự án

```text
Final_projects/
├── pom.xml                                  # Cấu hình Maven & Spring Boot 3.4.5
├── mvnw / mvnw.cmd                          # Maven Wrapper (Maven 3.9.9)
├── README.md                                # Tài liệu hướng dẫn dự án
└── src/
    ├── main/
    │   ├── java/com/taphoaxanh/
    │   │   ├── TapHoaOnlineApplication.java # Điểm khởi chạy chính (Run trong IntelliJ)
    │   │   ├── config/
    │   │   │   ├── AdminAuthInterceptor.java# Bảo vệ khu vực /admin/**
    │   │   │   ├── BrowserLauncher.java     # Tự động mở trình duyệt khi server sẵn sàng
    │   │   │   ├── DataSeeder.java          # Tự động nạp 5 danh mục, 20 SP & 2 đơn mẫu
    │   │   │   └── WebConfig.java           # Cấu hình Interceptor & thư mục /uploads/**
    │   │   ├── controller/
    │   │   │   ├── StoreController.java     # Trang chủ, chi tiết, giỏ, thanh toán, tra cứu
    │   │   │   ├── CartApiController.java   # REST API AJAX cho giỏ hàng (/api/cart/**)
    │   │   │   ├── AdminAuthController.java # Đăng nhập / Đăng xuất Admin
    │   │   │   ├── AdminController.java     # Dashboard, SP, Danh mục, Đơn, Khách, Tài khoản
    │   │   │   └── GlobalModelAdvice.java   # Bơm số lượng giỏ hàng & danh mục toàn cục
    │   │   ├── dto/                         # CartItem, CheckoutForm, CustomerSummary
    │   │   ├── model/                       # Category, Product, CustomerOrder, OrderItem, AdminUser
    │   │   ├── repository/                  # Spring Data JPA Repositories
    │   │   ├── service/                     # CartService, CatalogService, OrderService
    │   │   └── util/AppUtils.java           # Tạo slug tiếng Việt & mã hóa SHA-256
    │   └── resources/
    │       ├── application.properties       # Cấu hình cổng 8080, H2, upload, auto-browser
    │       ├── static/
    │       │   ├── css/style.css            # Giao diện hiện đại xanh lá - cam, responsive
    │       │   ├── js/app.js                # Xử lý giỏ hàng AJAX, Toast, phương thức TT
    │       │   └── images/products/*.svg    # 21 ảnh bao bì sản phẩm tạp hóa Việt Nam
    │       └── templates/
    │           ├── fragments/               # Layout dùng chung Storefront & Admin
    │           ├── store/                   # 6 trang giao diện khách hàng
    │           └── admin/                   # 8 trang giao diện quản trị viên
    └── test/                                # Kiểm thử tích hợp Spring Boot
```

---

## 6. Cơ sở dữ liệu & Dữ liệu mẫu (Seed Data)

Ứng dụng sử dụng 7 bảng chính trong H2 Database:
- `categories`: Danh mục hàng hóa (`id`, `name`, `slug`, `icon`, `description`, `display_order`).
- `products`: Mặt hàng tạp hóa (`id`, `name`, `slug`, `price`, `original_price`, `unit`, `stock`, `image_url`, `description`, `featured`, `active`, `category_id`).
- `customers`: Tài khoản khách hàng đăng nhập bằng SĐT + OTP (`id`, `phone`, `full_name`, `address`, `created_at`, `updated_at`).
- `orders`: Đơn đặt hàng (`id`, `order_code`, `customer_name`, `customer_phone`, `customer_address`, `note`, `payment_method`, `status`, `total_amount`, `created_at`, `updated_at`).
- `order_items`: Chi tiết từng sản phẩm trong đơn (`id`, `order_id`, `product_id`, `product_name`, `product_unit`, `unit_price`, `quantity`, `subtotal`).
- `admin_users`: Tài khoản quản trị viên (`id`, `username`, `password_hash`, `full_name`).
- `bank_configs`: Cấu hình ngân hàng nhận tiền VietQR (`id`, `bank_code`, `bank_name`, `account_number`, `account_name`, `qr_template`).

Khi chạy lần đầu, `DataSeeder` tự động nạp sẵn:
- **5 danh mục:** *Đồ uống*, *Mì & Thực phẩm khô*, *Gia vị & Dầu ăn*, *Bánh kẹo & Ăn vặt*, *Nhu yếu phẩm & Gia dụng*.
- **20 sản phẩm quen thuộc:** Coca-Cola, Sữa tươi Vinamilk, Trà Xanh Không Độ, Red Bull, Mì Hảo Hảo, Gạo ST25 Ông Cua, Phở Bò Cung Đình, Miến Phú Hương, Nước mắm Nam Ngư, Dầu ăn Neptune, Hạt nêm Knorr, Tương ớt Chin-su, Choco-Pie Orion, Cosy Marie, Snack O'Star, Chupa Chups, Nước giặt OMO Matic, Nước rửa chén Sunlight, Giấy Pulppy, Kem đánh răng P/S.
- **2 đơn hàng mẫu** (`THX-20261215-1001` đã hoàn thành và `THX-20261216-1002` chờ xác nhận) để Dashboard và tính năng Tra cứu có dữ liệu trực quan ngay lập tức.
