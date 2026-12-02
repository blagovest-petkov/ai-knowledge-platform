package com.example.ai_knowledge_platform.document.extraction;

import java.io.InputStream;

/**
 * Extracts plain text from an original document.
 *
 * <p>Implementations hide the format-specific library from the business layer.
 */
public interface DocumentTextExtractor {

    /**
     * Extracts normalized text from a document.
     *
     * @param document the document content; the caller is responsible for closing it
     * @return the normalized text, never blank
     * @throws NoExtractableTextException if the document is readable but contains no usable text
     * @throws DocumentTextExtractionException if the document cannot be read
     */
    String extract(InputStream document);
}
