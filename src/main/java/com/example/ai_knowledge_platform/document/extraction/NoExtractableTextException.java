package com.example.ai_knowledge_platform.document.extraction;

/**
 * Thrown when a document can be read but contains no usable text, e.g. a scanned PDF without a text
 * layer.
 */
public class NoExtractableTextException extends DocumentTextExtractionException {

    public NoExtractableTextException(String message) {
        super(message);
    }
}
