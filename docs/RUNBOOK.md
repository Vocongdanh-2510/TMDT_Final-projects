# Runbook Vận hành, Xử lý Sự cố & KPI/ROI — Tạp Hóa Xanh

## 1. Kiểm tra Sức khỏe Hệ thống (Health Check & Observability)
- **Endpoint:** `GET /health` → trả về HTTP `200` với `{"status":"UP","database":"UP","categories":5,"timestamp":"..."}` (hoặc `503` nếu DB lỗi).
- **Correlation Logging:** Mọi HTTP request đều được gắn header `X-Request-Id` và in vào log `[<requestId>]` giúp truy vết sự cố nhanh.

## 2. Chạy Production an toàn
```bash
export SPRING_PROFILES_ACTIVE=prod
export APP_ADMIN_DEFAULT_PASSWORD="MatKhauManh@2026"
java -jar target/taphoa-online-1.0.0.jar
```
Profile `prod` (`application-prod.properties`) tự động:
- Tắt `h2-console` (`spring.h2.console.enabled=false`).
- Tắt `app.otp.demo-mode=false` (không hiển thị mã OTP demo trên UI).
- Bật cache Thymeleaf & bật `Secure` cookie.

## 3. Sao lưu & Khôi phục (Backup / Restore)
- **Dữ liệu DB (H2 file):** Sao lưu định kỳ thư mục `./data/taphoa_db.mv.db` và thư mục ảnh `./uploads/`.
- **Khôi phục:** Dừng ứng dụng → chép lại file `.mv.db` vào `./data/` → khởi động lại.

## 4. Xử lý Sự cố Thường gặp (Incident Playbook)
| Triệu chứng | Nguyên nhân phổ biến | Cách xử lý |
|---|---|---|
| Cổng `8080` báo *already in use* | Tiến trình Java cũ chưa tắt | Tìm PID: `netstat -ano \| findstr :8080` → dừng PID hoặc đổi `SERVER_PORT=8081` |
| Khách báo không nhận được OTP / bị chặn | Gửi quá 3 lần/phút (Rate Limit) | Chờ 60 giây rồi thử lại; kiểm tra log với `X-Request-Id` |
| Admin không đổi được trạng thái đơn | Vi phạm State Machine (đơn `Hoàn thành` / `Đã hủy` là trạng thái cuối) | Kiểm tra lịch sử đơn; tạo đơn mới nếu khách đặt lại |
| Upload ảnh bị từ chối | Tệp là `.svg`, vượt quá 5MB hoặc sai định dạng | Chuyển ảnh sang `.png`/`.jpg`/`.webp` hợp lệ |

## 5. Chỉ số KPI & Hiệu quả Nghiệp vụ (Baseline & Mục tiêu)
- **Tốc độ đặt đơn (Checkout Time):** Giảm từ ~90 giây (nhập tay tên/SĐT/địa chỉ mỗi lần) xuống **< 15 giây** nhờ đăng nhập SĐT + OTP 1 lần và tự điền thông tin.
- **Tỷ lệ sai sót chuyển khoản:** Giảm từ ~12% (nhập nhầm số tiền/mã đơn) xuống **< 1%** nhờ VietQR động gắn sẵn số tiền sau Voucher + tên khách + mã đơn.
- **Tỷ lệ bán lố (Oversell):** **0%** nhờ trừ tồn kho nguyên tử (`WHERE stock >= :qty`) và khóa lượt dùng Voucher nguyên tử.
