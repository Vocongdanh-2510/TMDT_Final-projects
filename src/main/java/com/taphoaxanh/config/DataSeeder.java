package com.taphoaxanh.config;

import com.taphoaxanh.model.*;
import com.taphoaxanh.repository.AdminUserRepository;
import com.taphoaxanh.repository.BankConfigRepository;
import com.taphoaxanh.repository.BlogPostRepository;
import com.taphoaxanh.repository.CategoryRepository;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.repository.ProductReviewRepository;
import com.taphoaxanh.repository.ShipperRepository;
import com.taphoaxanh.repository.VoucherRepository;
import com.taphoaxanh.util.AppUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final AdminUserRepository adminUserRepository;
    private final CustomerOrderRepository orderRepository;
    private final BankConfigRepository bankConfigRepository;
    private final CustomerRepository customerRepository;
    private final VoucherRepository voucherRepository;
    private final ProductReviewRepository reviewRepository;
    private final BlogPostRepository blogPostRepository;
    private final ShipperRepository shipperRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.admin.default-password:123456}")
    private String defaultAdminPassword;

    public DataSeeder(CategoryRepository categoryRepository,
                      ProductRepository productRepository,
                      AdminUserRepository adminUserRepository,
                      CustomerOrderRepository orderRepository,
                      BankConfigRepository bankConfigRepository,
                      CustomerRepository customerRepository,
                      VoucherRepository voucherRepository,
                      ProductReviewRepository reviewRepository,
                      BlogPostRepository blogPostRepository,
                      ShipperRepository shipperRepository,
                      PasswordEncoder passwordEncoder,
                      JdbcTemplate jdbcTemplate) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.adminUserRepository = adminUserRepository;
        this.orderRepository = orderRepository;
        this.bankConfigRepository = bankConfigRepository;
        this.customerRepository = customerRepository;
        this.voucherRepository = voucherRepository;
        this.reviewRepository = reviewRepository;
        this.blogPostRepository = blogPostRepository;
        this.shipperRepository = shipperRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        backfillNullVersions();
        seedAdmin();
        seedShippers();
        seedBankConfig();
        seedSampleCustomers();
        seedVouchers();
        if (categoryRepository.count() == 0) {
            seedCatalogAndSampleOrders();
        }
        backfillNormalizedProductNames();
        seedSampleReviews();
        seedBlogPosts();
    }

    private void backfillNullVersions() {
        // Migrate legacy H2 ENUM columns on existing DB files to VARCHAR(30) so new enum values (RETURN_REQUESTED, RETURNED) work seamlessly
        for (String ddl : List.of(
                "ALTER TABLE orders ALTER COLUMN status VARCHAR(30) NOT NULL",
                "ALTER TABLE orders ALTER COLUMN payment_method VARCHAR(30) NOT NULL",
                "ALTER TABLE orders ALTER COLUMN delivery_method VARCHAR(30)"
        )) {
            try {
                jdbcTemplate.execute(ddl);
            } catch (Exception ignored) {
                // Safe no-op if column is already compatible or table not yet created
            }
        }
        jdbcTemplate.execute("UPDATE products SET version = 0 WHERE version IS NULL");
        jdbcTemplate.execute("UPDATE vouchers SET version = 0 WHERE version IS NULL");
        jdbcTemplate.execute("UPDATE vouchers SET max_usage_per_customer = 1 WHERE max_usage_per_customer IS NULL");
        jdbcTemplate.execute("UPDATE customers SET xu_balance = 5000 WHERE xu_balance IS NULL");
        jdbcTemplate.execute("UPDATE customers SET checkin_streak = 0 WHERE checkin_streak IS NULL");
        try {
            jdbcTemplate.execute("UPDATE orders SET payment_status = 'PAID' WHERE payment_status IS NULL AND status = 'COMPLETED'");
            jdbcTemplate.execute("UPDATE orders SET payment_status = 'REFUNDED' WHERE payment_status IS NULL AND status = 'RETURNED'");
            jdbcTemplate.execute("UPDATE orders SET payment_status = 'UNPAID' WHERE payment_status IS NULL");
        } catch (Exception ignored) {
        }
    }

    private void seedShippers() {
        if (shipperRepository.count() == 0) {
            String hash = passwordEncoder.encode(defaultAdminPassword);
            shipperRepository.saveAll(List.of(
                    new Shipper("shipper1", hash, "Nguyễn Văn Giao", "0908111222", "59X3-123.45"),
                    new Shipper("shipper2", hash, "Trần Minh Tốc", "0908333444", "59X3-678.90")
            ));
        }
    }

    private void seedBlogPosts() {
        if (blogPostRepository.count() == 0) {
            blogPostRepository.saveAll(List.of(
                    new BlogPost(
                            "Cách phân biệt Gạo ST25 Ông Cua chuẩn Sóc Trăng khi mua online",
                            "cach-phan-biet-gao-st25-chuan-soc-trang",
                            "Mẹo đi chợ",
                            "gạo st25, mẹo chọn gạo, thực phẩm sạch",
                            "Hướng dẫn 4 dấu hiệu nhận biết hạt gạo ST25 chính hãng thơm mùi lá dứa, cơm dẻo mềm để nguội vẫn ngon.",
                            "Gạo ST25 là giống gạo đặc sản Sóc Trăng từng đạt giải Gạo ngon nhất thế giới. Khi chọn mua, bạn nên kiểm tra bao bì có tem chống giả, hạt gạo dài thon, màu trắng trong tự nhiên không bạc bụng.\n\nKhi nấu gạo ST25, chỉ cần vo nhẹ 1–2 lần để giữ lớp cám dinh dưỡng và đổ nước theo tỷ lệ 1 gạo : 1,1 nước. Cơm chín tỏa mùi thơm lá dứa nhẹ nhàng, hạt cơm ráo nhưng dẻo mềm, cực kỳ hợp với các món kho mặn như cá kho tộ chấm nước mắm Nam Ngư.",
                            "🌾"
                    ),
                    new BlogPost(
                            "5 công thức biến tấu Mì Hảo Hảo Tôm Chua Cay ngon như ngoài tiệm",
                            "5-cong-thuc-bien-tau-mi-hao-hao-ngon",
                            "Công thức nấu ăn",
                            "mì hảo hảo, bữa sáng nhanh, nấu ăn",
                            "Chỉ tốn 5 phút với trứng lòng đào, phô mai, rau cải hoặc hải sản để nâng tầm gói mì tôm chua cay quốc dân.",
                            "Mì Hảo Hảo Tôm Chua Cay luôn là 'chân ái' cho những buổi sáng bận rộn hoặc bữa khuya nhanh gọn. Thay vì chỉ úp nước sôi truyền thống, bạn có thể thử:\n\n1. Mì trộn trứng lòng đào & tương ớt Chin-su: Trụng mì vừa chín tới, trộn cùng 1/2 gói muối và chút tương ớt cay nồng.\n2. Mì nấu sữa tươi không đường kiểu Hàn: Thêm 100ml sữa tươi Vinamilk vào nước dùng cho vị béo ngậy bất ngờ.\n3. Mì xào rau cải bò bằm: Giữ sợi mì dai giòn không bị bở bằng cách chần sơ 45 giây rồi xào nhanh với dầu ăn Neptune Light.",
                            "🍜"
                    ),
                    new BlogPost(
                            "Bí quyết đi chợ tạp hóa online tiết kiệm 20% với Voucher & Tạp Hóa Xu",
                            "bi-quyet-di-cho-online-tiet-kiem-voi-voucher-xu",
                            "Kinh nghiệm mua sắm",
                            "voucher, tích xu, flash sale, tiết kiệm",
                            "Kết hợp chiến lược giảm giá đa tầng: điểm danh nhận Tạp Hóa Xu mỗi ngày, săn Flash Sale và áp mã GIAM10K / TAPHOA15.",
                            "Mua sắm tạp hóa trực tuyến tại Tạp Hóa Xanh giúp bạn tiết kiệm cả thời gian di chuyển lẫn chi phí sinh hoạt hằng tháng nếu áp dụng đúng 3 mẹo sau:\n\n• Điểm danh Tạp Hóa Xu mỗi ngày: Nhận từ 100 đến 1.000 Xu/ngày (1 Xu = 1₫) và được hoàn thêm 1% Xu sau mỗi đơn hoàn thành.\n• Tận dụng giảm giá đa tầng: Bạn có thể kết hợp đồng thời Mã giảm giá (như GIAM10K, TAPHOA15) cùng số dư Tạp Hóa Xu ngay tại bước thanh toán.\n• Gom đơn từ 200.000₫ để được miễn phí hoàn toàn phí giao tiêu chuẩn!",
                            "🪙"
                    ),
                    new BlogPost(
                            "Cách bảo quản nước mắm, dầu ăn và gia vị nhà bếp luôn giữ trọn hương vị",
                            "cach-bao-quan-gia-vi-nha-bep-dung-cach",
                            "Mẹo nhà bếp",
                            "gia vị, nước mắm, dầu ăn, bảo quản",
                            "Tránh ánh nắng trực tiếp và nhiệt độ cao cạnh bếp gas giúp dầu ăn Neptune và nước mắm Nam Ngư không bị biến chất.",
                            "Nhiều gia đình có thói quen xếp chai dầu ăn và nước mắm ngay sát bếp nấu cho tiện tay, tuy nhiên nhiệt độ cao sẽ làm dầu ăn nhanh bị oxy hóa và mất dưỡng chất.\n\nHãy cất dầu ăn ở ngăn tủ mát tránh ánh sáng trực tiếp, vặn chặt nắp nước mắm sau mỗi lần dùng để giữ màu cánh gián đẹp mắt, và bảo quản hạt nêm Knorr trong hũ kín để không bị vón cục vào mùa mưa ẩm.",
                            "🧂"
                    )
            ));
        }
    }

    private void seedVouchers() {
        if (voucherRepository.count() == 0) {
            Voucher v1 = new Voucher();
            v1.setCode("GIAM10K");
            v1.setDescription("Giảm trực tiếp 10.000₫ cho đơn từ 50.000₫");
            v1.setDiscountType(Voucher.DiscountType.FIXED);
            v1.setDiscountValue(10000);
            v1.setMinOrderAmount(50000);
            v1.setUsageLimit(200);
            v1.setExpiryDate(LocalDate.now().plusMonths(6));
            v1.setActive(true);

            Voucher v2 = new Voucher();
            v2.setCode("TAPHOA15");
            v2.setDescription("Giảm 15% (tối đa 30.000₫) cho đơn từ 100.000₫");
            v2.setDiscountType(Voucher.DiscountType.PERCENT);
            v2.setDiscountValue(15);
            v2.setMinOrderAmount(100000);
            v2.setMaxDiscountAmount(30000L);
            v2.setUsageLimit(100);
            v2.setExpiryDate(LocalDate.now().plusMonths(6));
            v2.setActive(true);

            voucherRepository.saveAll(List.of(v1, v2));
        }
    }

    private void seedSampleReviews() {
        if (reviewRepository.count() == 0) {
            productRepository.findBySlug("mi-hao-hao-tom-chua-cay").ifPresent(p -> {
                reviewRepository.save(new ProductReview(p, "Nguyễn Minh Tuấn", "0901234567", 5,
                        "Mì date mới, giao siêu nhanh trong 1 tiếng, đóng gói rất cẩn thận không bị nát!"));
                reviewRepository.save(new ProductReview(p, "Trần Thị Lan Anh", "0918765432", 5,
                        "Giá tốt hơn mua ở ngoài siêu thị, vị tôm chua cay chuẩn ngon."));
            });
            productRepository.findBySlug("coca-cola-lon-320ml").ifPresent(p ->
                reviewRepository.save(new ProductReview(p, "Lê Hoàng Nam", "0988777666", 5,
                        "Lon nguyên vẹn không móp méo, giao hàng thân thiện."))
            );
            productRepository.findBySlug("gao-st25-tui-5kg").ifPresent(p ->
                reviewRepository.save(new ProductReview(p, "Nguyễn Minh Tuấn", "0901234567", 5,
                        "Gạo ST25 nấu cơm dẻo thơm mùi lá dứa, cả nhà ai cũng khen ngon!"))
            );
        }
    }

    private void seedSampleCustomers() {
        if (customerRepository.count() == 0) {
            Customer c1 = new Customer("0901234567", "Nguyễn Minh Tuấn", "124 Lê Lợi, Phường Bến Thành, Quận 1, TP.HCM");
            c1.setXuBalance(5000L);
            Customer c2 = new Customer("0918765432", "Trần Thị Lan Anh", "45 Nguyễn Văn Cừ, Quận 5, TP.HCM");
            c2.setXuBalance(8500L);
            customerRepository.saveAll(List.of(c1, c2));
        }
    }

    private void seedBankConfig() {
        if (bankConfigRepository.count() == 0) {
            bankConfigRepository.save(new BankConfig(
                    "TPB",
                    "TPBank (Ngân hàng TMCP Tiên Phong)",
                    "0766959252",
                    "VO CONG DANH"
            ));
        }
    }

    private void seedAdmin() {
        adminUserRepository.findByUsername("admin").ifPresentOrElse(admin -> {
            if (admin.getPasswordHash() == null || !admin.getPasswordHash().startsWith("$2")) {
                admin.setPasswordHash(passwordEncoder.encode(defaultAdminPassword));
                adminUserRepository.save(admin);
            }
        }, () -> {
            AdminUser admin = new AdminUser("admin", passwordEncoder.encode(defaultAdminPassword), "Quản Trị Viên");
            adminUserRepository.save(admin);
        });
    }

    private void backfillNormalizedProductNames() {
        List<Product> all = productRepository.findAll();
        boolean changed = false;
        for (Product p : all) {
            String normalized = AppUtils.toNormalizedSearch(p.getName());
            if (!normalized.equals(p.getNameNormalized())) {
                p.setNameNormalized(normalized);
                changed = true;
            }
        }
        if (changed) {
            productRepository.saveAll(all);
        }
    }

    private void seedCatalogAndSampleOrders() {
        Category catDrinks = categoryRepository.save(new Category(
                "Đồ uống", "do-uong", "🥤",
                "Nước giải khát, sữa tươi, trà đóng chai và bia chính hãng", 1));
        Category catDryFood = categoryRepository.save(new Category(
                "Mì & Thực phẩm khô", "mi-thuc-pham-kho", "🍜",
                "Mì ăn liền, gạo đặc sản ST25, miến, phở khô tiện lợi", 2));
        Category catSpices = categoryRepository.save(new Category(
                "Gia vị & Dầu ăn", "gia-vi-dau-an", "🧂",
                "Nước mắm, dầu ăn, hạt nêm, tương ớt cho bữa cơm ngon", 3));
        Category catSnacks = categoryRepository.save(new Category(
                "Bánh kẹo & Ăn vặt", "banh-keo-an-vat", "🍪",
                "Bánh bông lan, bánh quy, snack giòn rụm và kẹo ngọt", 4));
        Category catHousehold = categoryRepository.save(new Category(
                "Nhu yếu phẩm & Gia dụng", "nhu-yeu-pham-gia-dung", "🧴",
                "Nước giặt, nước rửa chén, giấy vệ sinh và chăm sóc cá nhân", 5));

        List<Product> products = List.of(
                // 1. Đồ uống
                buildProduct("Coca-Cola Nguyên Bản Lon 320ml", "coca-cola-lon-320ml",
                        10500, 12000L, "lon", 120, "/images/products/coca-cola-lon-320ml.svg",
                        "Nước giải khát có gas Coca-Cola vị nguyên bản sảng khoái, ngon hơn khi uống lạnh. Phù hợp cho mọi bữa ăn gia đình và tiệc tùng.",
                        true, catDrinks),
                buildProduct("Sữa Tươi Vinamilk 100% Ít Đường (Lốc 4x180ml)", "sua-tuoi-vinamilk-loc-4",
                        34000, 38000L, "lốc", 65, "/images/products/sua-tuoi-vinamilk-loc-4.svg",
                        "Sữa tươi tiệt trùng Vinamilk 100% từ sữa bò tươi nguyên chất, giàu canxi và vitamin D3 giúp xương chắc khỏe mỗi ngày.",
                        true, catDrinks),
                buildProduct("Trà Xanh Không Độ Vị Chanh Chai 455ml", "tra-xanh-khong-do-455ml",
                        10000, null, "chai", 85, "/images/products/tra-xanh-khong-do-455ml.svg",
                        "Chiết xuất từ lá trà xanh Thái Nguyên giàu EGCG kết hợp vị chanh tươi thanh mát, giúp giải nhiệt và giảm căng thẳng.",
                        false, catDrinks),
                buildProduct("Nước Tăng Lực Red Bull Lon 250ml", "red-bull-lon-250ml",
                        13500, 15000L, "lon", 9, "/images/products/red-bull-lon-250ml.svg",
                        "Nước tăng lực Red Bull Bò Húc bổ sung Vitamin B3, B5, B6, B12 và Taurine giúp tỉnh táo, nạp nhanh năng lượng.",
                        false, catDrinks),

                // 2. Mì & Thực phẩm khô
                buildProduct("Mì Hảo Hảo Tôm Chua Cay Gói 75g", "mi-hao-hao-tom-chua-cay",
                        4500, 5000L, "gói", 250, "/images/products/mi-hao-hao-tom-chua-cay.svg",
                        "Hương vị mì tôm chua cay quốc dân từ Acecook Việt Nam với sợi mì dai ngon và gói súp đậm đà thơm lừng.",
                        true, catDryFood),
                buildProduct("Gạo ST25 Ông Cua Đặc Sản Sóc Trăng Túi 5kg", "gao-st25-tui-5kg",
                        185000, 205000L, "túi 5kg", 24, "/images/products/gao-st25-tui-5kg.svg",
                        "Gạo thơm ngon nhất thế giới ST25 hạt dài trắng trong, nấu cơm dẻo mềm, thơm mùi lá dứa tự nhiên, để nguội vẫn ngon.",
                        true, catDryFood),
                buildProduct("Phở Bò Cung Đình Hà Nội Gói 68g", "pho-bo-cung-dinh",
                        9500, null, "gói", 70, "/images/products/pho-bo-cung-dinh.svg",
                        "Sợi phở mềm mượt như phở tươi kết hợp nước dùng xương hầm đậm vị phở bò truyền thống Hà Nội.",
                        false, catDryFood),
                buildProduct("Miến Dong Phú Hương Sườn Heo Gói 55g", "mien-dong-phu-huong",
                        11000, null, "gói", 48, "/images/products/mien-dong-phu-huong.svg",
                        "Sợi miến dai ngon làm từ tinh bột đậu xanh, vị sườn heo thanh ngọt ít béo, thích hợp bữa sáng nhanh gọn.",
                        false, catDryFood),

                // 3. Gia vị & Dầu ăn
                buildProduct("Nước Mắm Nam Ngư Đệ Nhị Chai 900ml", "nuoc-mam-nam-ngu-900ml",
                        29000, 33000L, "chai", 55, "/images/products/nuoc-mam-nam-ngu-900ml.svg",
                        "Nước mắm Nam Ngư cốt cá cơm thơm ngon đậm đà, vị hài hòa dùng để chấm trực tiếp hoặc nêm nếm món kho, món xào.",
                        true, catSpices),
                buildProduct("Dầu Ăn Neptune Light Chai 1 Lít", "dau-an-neptune-1l",
                        59000, 65000L, "chai", 42, "/images/products/dau-an-neptune-1l.svg",
                        "Dầu thực vật cao cấp Neptune Light kết hợp dầu gạo lứt, dầu đậu nành và dầu hướng dương, tốt cho tim mạch, chiên xào giòn ngon.",
                        true, catSpices),
                buildProduct("Hạt Nêm Knorr Thịt Thăn Xương Ống Gói 400g", "hat-nem-knorr-400g",
                        38000, null, "gói", 60, "/images/products/hat-nem-knorr-400g.svg",
                        "Hạt nêm chiết xuất từ thịt thăn, xương ống và tủy hầm nhiều giờ, cho nước dùng trong ngọt tự nhiên.",
                        false, catSpices),
                buildProduct("Tương Ớt Chin-su Cay Đậm Đà Chai 250g", "tuong-ot-chinsu-250g",
                        14500, 16000L, "chai", 7, "/images/products/tuong-ot-chinsu-250g.svg",
                        "Tương ớt Chin-su làm từ ớt chín đỏ tự nhiên xay nhuyễn cùng tỏi thơm, vị cay nồng kích thích vị giác cho mọi món chiên nướng.",
                        false, catSpices),

                // 4. Bánh kẹo & Ăn vặt
                buildProduct("Bánh Choco-Pie Orion Hộp 12 Cái (396g)", "banh-chocopie-orion-12",
                        56000, 62000L, "hộp", 35, "/images/products/banh-chocopie-orion-12.svg",
                        "Bánh bông lan phủ sô-cô-la đậm vị cùng lớp nhân marshmallow dẻo mềm thơm ngon, món quà yêu thích của cả gia đình.",
                        true, catSnacks),
                buildProduct("Bánh Quy Sữa Cosy Marie Gói 240g", "banh-quy-cosy-marie",
                        24000, null, "gói", 44, "/images/products/banh-quy-cosy-marie.svg",
                        "Bánh quy giòn tan vị sữa béo nhẹ, giàu dinh dưỡng, rất ngon khi ăn kèm sữa tươi hoặc trà nóng buổi chiều.",
                        false, catSnacks),
                buildProduct("Snack Khoai Tây O'Star Vị Tảo Biển Gói 90g", "snack-ostar-tao-bien",
                        21000, 24000L, "gói", 52, "/images/products/snack-ostar-tao-bien.svg",
                        "Làm từ 100% khoai tây tươi cắt lát mỏng chiên giòn rụm, phủ gia vị tảo biển thơm mặn hài hòa.",
                        false, catSnacks),
                buildProduct("Kẹo Dẻo Chupa Chups Sour Bites Gói 56g", "keo-deo-chupa-chups",
                        15000, null, "gói", 38, "/images/products/keo-deo-chupa-chups.svg",
                        "Kẹo dẻo nhiều màu sắc vị trái cây chua ngọt vui nhộn, mềm dai hấp dẫn cho bé và các tín đồ ăn vặt.",
                        false, catSnacks),

                // 5. Nhu yếu phẩm & Gia dụng
                buildProduct("Nước Giặt OMO Matic Cửa Trước Túi 3.6kg", "nuoc-giat-omo-matic-3-6kg",
                        189000, 219000L, "túi", 18, "/images/products/nuoc-giat-omo-matic-3-6kg.svg",
                        "Công nghệ xoáy bay vết bẩn cứng đầu chỉ sau 1 lần giặt, lưu hương bền lâu, bảo vệ sợi vải và an toàn cho máy giặt cửa trước.",
                        true, catHousehold),
                buildProduct("Nước Rửa Chén Sunlight Chanh 100 Chai 750g", "nuoc-rua-chen-sunlight-750g",
                        28000, 32000L, "chai", 64, "/images/products/nuoc-rua-chen-sunlight-750g.svg",
                        "Chiết xuất chanh tươi đánh bay dầu mỡ nhanh gấp 5 lần, khử mùi tanh hiệu quả và dịu nhẹ với da tay.",
                        false, catHousehold),
                buildProduct("Giấy Vệ Sinh Pulppy 2 Lớp Lốc 10 Cuộn", "giay-ve-sinh-pulppy-10",
                        82000, 90000L, "lốc", 6, "/images/products/giay-ve-sinh-pulppy-10.svg",
                        "100% bột giấy nguyên chất mềm mịn, dai và thấm hút tốt, không hóa chất tẩy trắng độc hại, an toàn cho cả gia đình.",
                        false, catHousehold),
                buildProduct("Kem Đánh Răng P/S Bảo Vệ 123 Tuýp 230g", "kem-danh-rang-ps-230g",
                        35000, null, "tuýp", 50, "/images/products/kem-danh-rang-ps-230g.svg",
                        "Ngừa sâu răng vượt trội, bảo vệ men răng chắc khỏe và mang lại hơi thở thơm mát dài lâu với tinh chất bạc hà.",
                        false, catHousehold)
        );

        List<Product> savedProducts = productRepository.saveAll(products);

        // Seed 2 sample orders so Admin dashboard & Order tracking have live data immediately
        Product haoHao = savedProducts.get(4);
        Product gaoST25 = savedProducts.get(5);
        Product namNgu = savedProducts.get(8);
        Product vinamilk = savedProducts.get(1);

        CustomerOrder completedOrder = new CustomerOrder();
        completedOrder.setOrderCode("THX-20261215-1001");
        completedOrder.setCustomerName("Nguyễn Minh Tuấn");
        completedOrder.setCustomerPhone("0901234567");
        completedOrder.setCustomerAddress("124 Lê Lợi, Phường Bến Thành, Quận 1, TP.HCM");
        completedOrder.setNote("Giao giờ hành chính giúp mình nhé");
        completedOrder.setPaymentMethod(PaymentMethod.COD);
        completedOrder.setStatus(OrderStatus.COMPLETED);
        completedOrder.setCreatedAt(LocalDateTime.now().minusDays(1));
        completedOrder.setUpdatedAt(LocalDateTime.now().minusHours(12));
        addOrderItem(completedOrder, gaoST25, 1);
        addOrderItem(completedOrder, namNgu, 2);
        addOrderItem(completedOrder, haoHao, 10);
        completedOrder.setTotalAmount(completedOrder.getItems().stream().mapToLong(OrderItem::getSubtotal).sum());
        orderRepository.save(completedOrder);

        CustomerOrder pendingOrder = new CustomerOrder();
        pendingOrder.setOrderCode("THX-20261216-1002");
        pendingOrder.setCustomerName("Trần Thị Lan Anh");
        pendingOrder.setCustomerPhone("0918765432");
        pendingOrder.setCustomerAddress("45 Nguyễn Văn Cừ, Quận 5, TP.HCM");
        pendingOrder.setNote("Gọi điện trước khi giao 15 phút");
        pendingOrder.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        pendingOrder.setStatus(OrderStatus.PENDING);
        pendingOrder.setCreatedAt(LocalDateTime.now().minusHours(2));
        pendingOrder.setUpdatedAt(LocalDateTime.now().minusHours(2));
        addOrderItem(pendingOrder, vinamilk, 2);
        addOrderItem(pendingOrder, haoHao, 5);
        pendingOrder.setTotalAmount(pendingOrder.getItems().stream().mapToLong(OrderItem::getSubtotal).sum());
        orderRepository.save(pendingOrder);
    }

    private Product buildProduct(String name, String slug, long price, Long originalPrice,
                                 String unit, int stock, String imageUrl, String description,
                                 boolean featured, Category category) {
        Product p = new Product();
        p.setName(name);
        p.setSlug(slug);
        p.setPrice(price);
        p.setOriginalPrice(originalPrice);
        p.setUnit(unit);
        p.setStock(stock);
        p.setImageUrl(imageUrl);
        p.setDescription(description);
        p.setFeatured(featured);
        p.setActive(true);
        p.setCategory(category);
        return p;
    }

    private void addOrderItem(CustomerOrder order, Product product, int qty) {
        OrderItem item = new OrderItem();
        item.setProduct(product);
        item.setProductName(product.getName());
        item.setProductUnit(product.getUnit());
        item.setProductImage(product.getImageUrl());
        item.setUnitPrice(product.getPrice());
        item.setQuantity(qty);
        item.setSubtotal(product.getPrice() * qty);
        order.addItem(item);
    }
}
