package com.insightagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class InsightAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(InsightAgentApplication.class, args);
    }
}
