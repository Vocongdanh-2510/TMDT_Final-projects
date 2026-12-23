package com.taphoaxanh.controller;

import com.taphoaxanh.model.Product;
import com.taphoaxanh.service.CatalogService;
import com.taphoaxanh.util.AppUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatAssistantApiController {

    private final CatalogService catalogService;

    public ChatAssistantApiController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PostMapping("/assist")
    public ResponseEntity<Map<String, Object>> assist(@RequestBody Map<String, String> body) {
        String raw = body.getOrDefault("message", "").trim();
        String norm = AppUtils.toNormalizedSearch(raw);

        Map<String, Object> res = new LinkedHashMap<>();
        if (norm.isBlank()) {
            res.put("reply", "Xin chào! Mình là Trợ lý Tạp Hóa Xanh. Bạn cần tìm sản phẩm, hỏi về phí ship, mã giảm giá, Tạp Hóa Xu hay đổi trả hàng ạ?");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }

        if (norm.contains("voucher") || norm.contains("giam gia") || norm.contains("khuyen mai") || norm.contains("ma ")) {
            res.put("reply", "🎟️ Hiện tại Tạp Hóa Xanh đang có mã GIAM10K (giảm 10.000₫ đơn từ 50.000₫) và TAPHOA15 (giảm 15% tối đa 30.000₫ đơn từ 100.000₫). Bạn xem thêm tại mục Kho Voucher nhé!");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }
        if (norm.contains("xu") || norm.contains("diem danh") || norm.contains("tich diem")) {
            res.put("reply", "🪙 Bạn có thể vào mục Tạp Hóa Xu để điểm danh mỗi ngày nhận từ 100–1.000 Xu và nhận hoàn 1% Xu sau mỗi đơn hoàn thành. 1 Xu = 1₫ dùng trừ trực tiếp chung với Voucher!");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }
        if (norm.contains("ship") || norm.contains("giao hang") || norm.contains("van chuyen")) {
            res.put("reply", "🚚 Giao tiêu chuẩn (1–2 ngày): 15.000₫ (MIỄN PHÍ cho đơn từ 200.000₫). Giao hỏa tốc trong 2 giờ nội thành: 30.000₫!");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }
        if (norm.contains("doi tra") || norm.contains("hoan tien") || norm.contains("huy don")) {
            res.put("reply", "↩️ Đơn đang Chờ xác nhận bạn có thể tự hủy ngay trong trang Tài khoản / Tra cứu đơn. Đơn đã Hoàn thành có thể gửi yêu cầu Đổi trả & Hoàn tiền về ví Tạp Hóa Xu hoặc chuyển khoản ngân hàng!");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }
        if (norm.contains("qr") || norm.contains("thanh toan") || norm.contains("chuyen khoan")) {
            res.put("reply", "🏦 Tạp Hóa Xanh hỗ trợ thanh toán COD và chuyển khoản VietQR tự động điền đúng số tiền sau giảm giá cùng tên của bạn!");
            res.put("products", List.of());
            return ResponseEntity.ok(res);
        }

        // Otherwise search catalog directly using Vietnamese accent-insensitive search (stripping filler/question words)
        String cleaned = cleanProductQuery(norm);
        List<Product> matches = cleaned.isBlank()
                ? List.of()
                : catalogService.searchStoreProducts(cleaned, null, "featured").stream().limit(3).toList();
        if (matches.isEmpty() && !cleaned.isBlank()) {
            // Fallback: try matching any meaningful keyword token (length >= 3)
            for (String token : cleaned.split("\\s+")) {
                if (token.length() >= 3) {
                    matches = catalogService.searchStoreProducts(token, null, "featured").stream().limit(3).toList();
                    if (!matches.isEmpty()) break;
                }
            }
        }
        if (!matches.isEmpty()) {
            List<Map<String, Object>> items = matches.stream().map(p -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", p.getId());
                m.put("name", p.getName());
                m.put("price", p.getPrice());
                m.put("unit", p.getUnit());
                return m;
            }).toList();
            res.put("reply", "🛒 Mình tìm thấy " + matches.size() + " sản phẩm phù hợp với \"" + raw + "\":");
            res.put("products", items);
        } else {
            res.put("reply", "Mình chưa tìm thấy sản phẩm khớp với \"" + raw + "\". Bạn thử gõ tên như: mì hảo hảo, gạo ST25, nước mắm, dầu ăn, coca, sữa vinamilk, hoặc gửi yêu cầu ở mục Liên hệ để nhân viên CSKH hỗ trợ ngay nhé!");
            res.put("products", List.of());
        }
        return ResponseEntity.ok(res);
    }

    private String cleanProductQuery(String normalized) {
        String s = " " + normalized.replaceAll("[^a-z0-9\\s]", " ") + " ";
        for (String stop : List.of(
                "bao nhieu", "san pham", "gia", "tien", "mua", "ban", "tim", "xem",
                "cho", "hoi", "shop", "minh", "toi", "muon", "can", "co", "khong",
                "la", "gi", "nao", "nhi", "vay", "nhe", "oi", "a"
        )) {
            s = s.replace(" " + stop + " ", " ");
        }
        return s.trim().replaceAll("\\s+", " ");
    }
}
