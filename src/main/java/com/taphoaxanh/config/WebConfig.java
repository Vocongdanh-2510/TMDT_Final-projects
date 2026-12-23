package com.taphoaxanh.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AdminAuthInterceptor adminAuthInterceptor;
    private final ShipperAuthInterceptor shipperAuthInterceptor;

    public WebConfig(AdminAuthInterceptor adminAuthInterceptor,
                     ShipperAuthInterceptor shipperAuthInterceptor) {
        this.adminAuthInterceptor = adminAuthInterceptor;
        this.shipperAuthInterceptor = shipperAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/login", "/admin/logout");
        registry.addInterceptor(shipperAuthInterceptor)
                .addPathPatterns("/shipper/**")
                .excludePathPatterns("/shipper/login", "/shipper/logout");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadDir = Paths.get("uploads").toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadDir.toUri().toString());
    }
}
