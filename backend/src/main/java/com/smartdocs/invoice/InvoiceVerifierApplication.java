package com.smartdocs.invoice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class InvoiceVerifierApplication {
    public static void main(String[] args) {
        SpringApplication.run(InvoiceVerifierApplication.class, args);
    }
}
