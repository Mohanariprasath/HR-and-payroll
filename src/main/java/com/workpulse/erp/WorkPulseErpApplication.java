package com.workpulse.erp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main entry point for the WorkPulse ERP backend.
 * Scheduling is enabled here so modules (such as Inventory reorder rule checks)
 * can run background jobs without extra boilerplate configuration.
 */
@SpringBootApplication
@EnableScheduling
public class WorkPulseErpApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkPulseErpApplication.class, args);
    }
}
