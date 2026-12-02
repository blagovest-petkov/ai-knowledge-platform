package com.example.ai_knowledge_platform.document.extraction;

/** Thrown when text cannot be extracted from a document, e.g. because it is unreadable. */
public class DocumentTextExtractionException extends RuntimeException {

    public DocumentTextExtractionException(String message) {
        super(message);
    }

    public DocumentTextExtractionException(String message, Throwable cause) {
        super(message, cause);
    }
}
