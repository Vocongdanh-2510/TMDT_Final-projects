package com.taphoaxanh.service;

import com.taphoaxanh.model.BankConfig;
import com.taphoaxanh.repository.BankConfigRepository;
import com.taphoaxanh.util.AppUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class VietQrService {

    public static final Map<String, String> SUPPORTED_BANKS = new LinkedHashMap<>();

    static {
        SUPPORTED_BANKS.put("TPB", "TPBank (Ngân hàng TMCP Tiên Phong)");
        SUPPORTED_BANKS.put("VCB", "Vietcombank (Ngoại Thương Việt Nam)");
        SUPPORTED_BANKS.put("MB", "MB Bank (Quân Đội)");
        SUPPORTED_BANKS.put("TCB", "Techcombank (Kỹ Thương)");
        SUPPORTED_BANKS.put("ICB", "VietinBank (Công Thương)");
        SUPPORTED_BANKS.put("BIDV", "BIDV (Đầu tư & Phát triển)");
        SUPPORTED_BANKS.put("ACB", "ACB (Á Châu)");
        SUPPORTED_BANKS.put("VPB", "VPBank (Việt Nam Thịnh Vượng)");
        SUPPORTED_BANKS.put("STB", "Sacombank (Sài Gòn Thương Tín)");
        SUPPORTED_BANKS.put("VIB", "VIB (Quốc Tế)");
        SUPPORTED_BANKS.put("OCB", "OCB (Phương Đông)");
        SUPPORTED_BANKS.put("HDB", "HDBank (Phát triển TP.HCM)");
        SUPPORTED_BANKS.put("SHB", "SHB (Sài Gòn - Hà Nội)");
        SUPPORTED_BANKS.put("MSB", "MSB (Hàng Hải)");
    }

    private final BankConfigRepository bankConfigRepository;

    public VietQrService(BankConfigRepository bankConfigRepository) {
        this.bankConfigRepository = bankConfigRepository;
    }

    public BankConfig getActiveConfig() {
        return bankConfigRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> new BankConfig("TPB", SUPPORTED_BANKS.get("TPB"), "0766959252", "VO CONG DANH"));
    }

    @Transactional
    public BankConfig saveConfig(String bankCode, String accountNumber, String accountName, String qrTemplate) {
        BankConfig config = bankConfigRepository.findFirstByOrderByIdAsc().orElseGet(BankConfig::new);
        String code = (bankCode == null || bankCode.isBlank()) ? "TPB" : bankCode.trim().toUpperCase();
        config.setBankCode(code);
        config.setBankName(SUPPORTED_BANKS.getOrDefault(code, code));
        config.setAccountNumber(accountNumber.trim().replaceAll("\\s+", ""));
        config.setAccountName(AppUtils.toAsciiUpper(accountName));
        config.setQrTemplate((qrTemplate == null || qrTemplate.isBlank()) ? "compact2" : qrTemplate.trim());
        return bankConfigRepository.save(config);
    }

    public String buildQrImageUrl(long amount, String addInfo) {
        return buildQrImageUrl(getActiveConfig(), amount, addInfo);
    }

    public String buildQrImageUrl(BankConfig cfg, long amount, String addInfo) {
        String encodedInfo = urlEncode(addInfo == null ? "TAP HOA XANH" : addInfo.trim());
        String encodedName = urlEncode(cfg.getAccountName());
        String template = (cfg.getQrTemplate() == null || cfg.getQrTemplate().isBlank())
                ? "compact2" : cfg.getQrTemplate();
        return String.format(
                "https://img.vietqr.io/image/%s-%s-%s.png?amount=%d&addInfo=%s&accountName=%s",
                cfg.getBankCode(),
                cfg.getAccountNumber(),
                template,
                Math.max(0, amount),
                encodedInfo,
                encodedName
        );
    }

    public Map<String, String> getSupportedBanks() {
        return SUPPORTED_BANKS;
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
