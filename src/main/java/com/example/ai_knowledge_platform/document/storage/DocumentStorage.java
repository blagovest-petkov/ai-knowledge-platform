package com.example.ai_knowledge_platform.document.storage;

import java.io.InputStream;
import java.util.UUID;

/**
 * Stores and retrieves original document files outside the database.
 *
 * <p>Files are addressed only by the document's UUID. The original filename is never used as the
 * storage name. Implementations may use the local filesystem (Stage 1) or object storage such as S3
 * (later stages).
 */
public interface DocumentStorage {

    /**
     * Stores the content of a document.
     *
     * @param documentId the document's ID, used to derive the storage location
     * @param content the document content; the caller is responsible for closing it
     * @return the storage path or key, to be persisted as {@code storage_path}
     * @throws DocumentStorageException if the content cannot be stored
     */
    String store(UUID documentId, InputStream content);

    /**
     * Retrieves the content of a stored document.
     *
     * @param documentId the document's ID
     * @return a stream of the stored content; the caller is responsible for closing it
     * @throws DocumentStorageException if the document does not exist or cannot be read
     */
    InputStream retrieve(UUID documentId);

    /**
     * Deletes a stored document. Does nothing if the document is already missing.
     *
     * @param documentId the document's ID
     * @throws DocumentStorageException if an existing document cannot be deleted
     */
    void delete(UUID documentId);
}
