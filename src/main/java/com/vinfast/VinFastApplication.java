package com.vinfast;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for the VinFast Warranty and Fleet Backend System.
 * This system manages warranty claims between Service Centers and EV
 * Manufacturers.
 */
@SpringBootApplication
@EnableScheduling
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class VinFastApplication {

    public static void main(String[] args) {
        SpringApplication.run(VinFastApplication.class, args);
    }
}


