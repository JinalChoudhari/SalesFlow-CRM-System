package com.salesflow;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SalesFlowApplication {
    public static void main(String[] args) {
        String tz = System.getenv("APP_TIMEZONE");
        TimeZone.setDefault(TimeZone.getTimeZone(tz == null || tz.isBlank() ? "Asia/Kolkata" : tz));
        System.setProperty("java.awt.headless", "true");
        SpringApplication.run(SalesFlowApplication.class, args);
    }
}
