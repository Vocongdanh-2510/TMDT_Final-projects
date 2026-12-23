package com.taphoaxanh.service;

import com.taphoaxanh.model.Customer;
import com.taphoaxanh.model.XuTransaction;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.XuTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

@Service
public class XuService {

    private final CustomerRepository customerRepository;
    private final XuTransactionRepository transactionRepository;

    public XuService(CustomerRepository customerRepository, XuTransactionRepository transactionRepository) {
        this.customerRepository = customerRepository;
        this.transactionRepository = transactionRepository;
    }

    public long getRewardForDay(DayOfWeek day) {
        return switch (day) {
            case MONDAY, TUESDAY -> 100L;
            case WEDNESDAY, THURSDAY -> 200L;
            case FRIDAY, SATURDAY -> 300L;
            case SUNDAY -> 1000L;
        };
    }

    @Transactional
    public long dailyCheckIn(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản khách hàng."));
        LocalDate today = LocalDate.now();
        if (customer.hasCheckedInToday()) {
            throw new IllegalStateException("Bạn đã điểm danh nhận Tạp Hóa Xu hôm nay rồi. Hẹn gặp lại ngày mai nhé!");
        }
        long reward = getRewardForDay(today.getDayOfWeek());
        int streak = (customer.getLastCheckinDate() != null
                && customer.getLastCheckinDate().equals(today.minusDays(1)))
                ? customer.getCheckinStreakValue() + 1 : 1;

        customer.setXuBalance(customer.getXuBalanceValue() + reward);
        customer.setLastCheckinDate(today);
        customer.setCheckinStreak(streak);
        customerRepository.save(customer);

        transactionRepository.save(new XuTransaction(
                customer.getId(), reward, "CHECKIN",
                "Điểm danh ngày " + today + " (Chuỗi " + streak + " ngày)"
        ));
        return reward;
    }

    @Transactional
    public long spendXu(Customer customer, long requestedXu, long maxApplicable, String orderCode) {
        if (customer == null || requestedXu <= 0) {
            return 0L;
        }
        long available = customer.getXuBalanceValue();
        long actual = Math.min(Math.min(requestedXu, available), Math.max(0L, maxApplicable));
        if (actual <= 0) {
            return 0L;
        }
        customer.setXuBalance(available - actual);
        customerRepository.save(customer);
        transactionRepository.save(new XuTransaction(
                customer.getId(), -actual, "ORDER_SPEND",
                "Sử dụng Tạp Hóa Xu giảm giá cho đơn " + orderCode
        ));
        return actual;
    }

    @Transactional
    public void creditXu(String customerPhone, long amount, String type, String description) {
        if (amount <= 0 || customerPhone == null || customerPhone.isBlank()) {
            return;
        }
        customerRepository.findByPhone(customerPhone).ifPresent(customer -> {
            customer.setXuBalance(customer.getXuBalanceValue() + amount);
            customerRepository.save(customer);
            transactionRepository.save(new XuTransaction(customer.getId(), amount, type, description));
        });
    }

    public List<XuTransaction> getHistory(Long customerId) {
        return transactionRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }
}
