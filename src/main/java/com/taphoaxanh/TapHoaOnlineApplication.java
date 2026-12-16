package com.taphoaxanh;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;

@SpringBootApplication
public class TapHoaOnlineApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(TapHoaOnlineApplication.class)
                .headless(false)
                .run(args);
    }
}
