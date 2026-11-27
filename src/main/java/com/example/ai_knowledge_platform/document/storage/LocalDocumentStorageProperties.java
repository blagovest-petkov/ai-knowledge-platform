package com.example.ai_knowledge_platform.document.storage;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for {@link LocalDocumentStorage}.
 *
 * @param directory directory where original documents are stored
 */
@ConfigurationProperties("document.storage.local")
public record LocalDocumentStorageProperties(Path directory) {}
