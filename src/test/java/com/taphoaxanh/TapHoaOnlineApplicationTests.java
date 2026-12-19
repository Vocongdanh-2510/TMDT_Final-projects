package com.taphoaxanh;

import com.taphoaxanh.config.AdminAuthInterceptor;
import com.taphoaxanh.controller.CustomerAuthController;
import com.taphoaxanh.model.Customer;
import com.taphoaxanh.repository.CategoryRepository;
import com.taphoaxanh.repository.CustomerOrderRepository;
import com.taphoaxanh.repository.CustomerRepository;
import com.taphoaxanh.repository.ProductRepository;
import com.taphoaxanh.service.CartService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TapHoaOnlineApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private CustomerOrderRepository orderRepository;

    @Autowired
    private CartService cartService;

    @Test
    void contextLoadsAndSeedsData() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(5);
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(15);
    }

    @Test
    void allStorefrontRoutesReturnOk() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Long productId = productRepository.findAll().get(0).getId();
        Long categoryId = categoryRepository.findAll().get(0).getId();

        mockMvc.perform(get("/").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/").param("categoryId", categoryId.toString()).param("sort", "price_asc").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(get("/product/" + productId).session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/cart").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/orders/track").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/orders/track").param("query", "0918765432").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/login").param("next", "/checkout").session(session)).andExpect(status().isOk());

        // Checkout flow with OTP customer
        cartService.addItem(session, productId, 2);
        mockMvc.perform(get("/checkout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=/checkout"));

        Customer c = customerRepository.findByPhone("0918765432").orElseThrow();
        session.setAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY, c.getId());

        mockMvc.perform(get("/checkout").session(session)).andExpect(status().isOk());
        mockMvc.perform(get("/account").session(session)).andExpect(status().isOk());

        var res = mockMvc.perform(post("/checkout")
                        .param("paymentMethod", "BANK_TRANSFER")
                        .param("note", "Test")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirect = res.getResponse().getRedirectedUrl();
        assertThat(redirect).startsWith("/order-success/THX-");
        mockMvc.perform(get(redirect).session(session)).andExpect(status().isOk());
    }

    @Test
    void allAdminRoutesReturnOk() throws Exception {
        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(get("/admin/login").session(adminSession)).andExpect(status().isOk());

        adminSession.setAttribute(AdminAuthInterceptor.ADMIN_SESSION_KEY, "Quản Trị Viên");
        adminSession.setAttribute("ADMIN_USERNAME", "admin");

        Long productId = productRepository.findAll().get(0).getId();
        Long orderId = orderRepository.findAll().get(0).getId();

        mockMvc.perform(get("/admin").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products/new").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products/" + productId + "/edit").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/" + orderId).session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/" + orderId + "/invoice").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/orders/export").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/vouchers").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/customers").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/bank-config").session(adminSession)).andExpect(status().isOk());
        mockMvc.perform(get("/admin/account").session(adminSession)).andExpect(status().isOk());
    }
}
