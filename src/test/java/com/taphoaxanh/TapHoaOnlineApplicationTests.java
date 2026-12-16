package com.taphoaxanh;

import com.taphoaxanh.controller.CustomerAuthController;
import com.taphoaxanh.model.Customer;
import com.taphoaxanh.repository.CategoryRepository;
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
    private CartService cartService;

    @Test
    void contextLoadsAndSeedsData() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(5);
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(15);
    }

    @Test
    void checkoutRedirectsToLoginAndRendersLoginAndCheckoutCleanly() throws Exception {
        MockHttpSession session = new MockHttpSession();
        Long productId = productRepository.findAll().get(0).getId();
        cartService.addItem(session, productId, 2);

        // 1. Unauthenticated /checkout -> redirects to /login?next=/checkout
        mockMvc.perform(get("/checkout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?next=/checkout"));

        // 2. Render /login?next=/checkout
        mockMvc.perform(get("/login").param("next", "/checkout").session(session))
                .andExpect(status().isOk());

        // 3. Logged-in customer renders /checkout cleanly
        Customer c = customerRepository.findByPhone("0918765432").orElseThrow();
        session.setAttribute(CustomerAuthController.CUSTOMER_SESSION_KEY, c.getId());

        mockMvc.perform(get("/checkout").session(session))
                .andExpect(status().isOk());

        // 4. Submit BANK_TRANSFER order -> redirects to /order-success/...
        var res = mockMvc.perform(post("/checkout")
                        .param("paymentMethod", "BANK_TRANSFER")
                        .param("note", "Test")
                        .session(session))
                .andExpect(status().is3xxRedirection())
                .andReturn();

        String redirect = res.getResponse().getRedirectedUrl();
        assertThat(redirect).startsWith("/order-success/THX-");

        // 5. Render order-success page
        mockMvc.perform(get(redirect).session(session))
                .andExpect(status().isOk());

        // 6. Render /account page
        mockMvc.perform(get("/account").session(session))
                .andExpect(status().isOk());
    }
}
