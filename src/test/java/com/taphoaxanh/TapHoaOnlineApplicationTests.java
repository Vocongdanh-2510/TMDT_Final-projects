package com.taphoaxanh;

import com.taphoaxanh.repository.CategoryRepository;
import com.taphoaxanh.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TapHoaOnlineApplicationTests {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void contextLoadsAndSeedsData() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(5);
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(15);
    }
}
