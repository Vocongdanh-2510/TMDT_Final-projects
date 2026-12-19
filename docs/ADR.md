# Architecture Decision Records (ADR) & 10x Scale Analysis

## ADR-001: Spring Boot 3.4.5 + Thymeleaf SSR + Embedded H2 (Dev) / RDBMS (Prod)
- **Context:** Cần xây dựng website bán tạp hóa trực tuyến chạy 1 chạm trên IntelliJ IDEA, đồng thời dễ mở rộng sang môi trường sản phẩm thực tế.
- **Decision:** Sử dụng kiến trúc phân tầng Server-Side Rendering (Thymeleaf) kết hợp REST API nội bộ (`/api/cart/**`, `/api/voucher/**`) cho tương tác không reload trang; H2 file-mode làm mặc định cho `dev` và cấu hình qua biến môi trường cho PostgreSQL/MySQL ở profile `prod`.
- **Trade-offs:** SSR giảm độ phức tạp deploy (1 JAR duy nhất, SEO tốt, CSRF tích hợp sẵn), đổi lại ít linh hoạt hơn SPA khi xây dựng mobile app riêng (có thể mở rộng thêm REST API v1 nếu cần).

## ADR-002: Bảo mật Mật khẩu (BCrypt), CSRF, Chống IDOR & Upload Raster-only
- **Context:** Audit bảo mật theo chuẩn BVDLCN (Nghị định 13/2023/NĐ-CP & Luật 91/2025/QH15) phát hiện rủi ro từ `SHA-256` static salt, IDOR tra cứu đơn bằng SĐT và upload `.svg` gây Stored XSS.
- **Decision:**
  - Dùng `Spring Security` + `BCryptPasswordEncoder(10)` (tự động migrate hash cũ sang BCrypt khi khởi động).
  - Bật CSRF toàn cục (tự gắn `_csrf` vào form Thymeleaf và gửi qua header `X-CSRF-TOKEN` trên Fetch AJAX).
  - Rotate `HttpSession` (`request.changeSessionId()`) sau khi đăng nhập Admin & OTP khách hàng.
  - Chặn IDOR: `/order-success/{code}` & `/orders/{code}/invoice` kiểm tra chủ sở hữu (trả `403 Forbidden`); `/orders/track` yêu cầu đồng thời `orderCode` + `phone` với khách vãng lai.
  - Upload ảnh chỉ nhận `.png/.jpg/.jpeg/.webp` và kiểm tra **magic bytes** để chặn `.svg` / script giả mạo.

## ADR-003: Chống Oversell & Double-Use Voucher bằng Atomic Conditional SQL + `@Version`
- **Context:** Khi nhiều khách hàng cùng đặt sản phẩm còn 1 tồn kho hoặc dùng lượt voucher cuối cùng trong vài mili-giây, đọc-rồi-ghi thông thường trong `@Transactional` vẫn có thể gây bán lố.
- **Decision:** Kết hợp `@Version` (Optimistic Locking) trên `Product` & `Voucher` và câu lệnh SQL điều kiện nguyên tử (`UPDATE Product SET stock = stock - :qty WHERE id = :id AND stock >= :qty`, `UPDATE Voucher SET used_count = used_count + 1 WHERE id = :id AND used_count < usage_limit`). Nếu số dòng cập nhật bằng `0`, giao dịch rollback ngay lập tức.

## Phân tích Mở rộng 10x (10x Scale Analysis)
| Hạng mục | Hiện tại (1x — Cửa hàng đơn) | Mở rộng 10x (100.000+ đơn / nhiều chi nhánh) |
|---|---|---|
| **Cơ sở dữ liệu** | H2 File Mode (single-node) | Chuyển sang PostgreSQL + Connection Pool tuning (HikariCP) + Index trên `(customer_phone, created_at)` và `name_normalized` |
| **Session & Rate Limit** | `HttpSession` & `ConcurrentHashMap` trong RAM | Chuyển sang **Redis** (`spring-session-data-redis`) + Bucket4j phân tán cho đa instance |
| **Truy vấn thống kê** | Đã chuyển sang SQL `SUM`/`GROUP BY` (không load full bảng vào RAM) | Thêm bảng tổng hợp theo ngày (`daily_sales_summary`) + cache 5 phút |
| **Ảnh tải lên** | Lưu cục bộ `./uploads/` | Chuyển sang Object Storage (S3 / Cloudflare R2) + CDN |
| **Thanh toán & SMS** | VietQR QuickLink + `OtpService` (Demo mode ở dev) | Nối Webhook **SePay/PayOS** xác nhận tiền tự động & cổng SMS **eSMS/Zalo ZNS** |
