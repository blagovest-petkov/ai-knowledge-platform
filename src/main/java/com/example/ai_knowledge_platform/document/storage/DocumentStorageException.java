package com.example.ai_knowledge_platform.document.storage;

/** Thrown when a {@link DocumentStorage} operation fails. */
public class DocumentStorageException extends RuntimeException {

    public DocumentStorageException(String message) {
        super(message);
    }

    public DocumentStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
