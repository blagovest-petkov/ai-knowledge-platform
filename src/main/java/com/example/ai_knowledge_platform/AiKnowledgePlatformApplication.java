package com.example.ai_knowledge_platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AiKnowledgePlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiKnowledgePlatformApplication.class, args);
    }
}
