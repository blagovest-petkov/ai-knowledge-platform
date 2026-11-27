package com.example.ai_knowledge_platform.document.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * {@link DocumentStorage} backed by the local filesystem. Each document is stored as {@code
 * {directory}/{document-id}.pdf}.
 */
@Component
public class LocalDocumentStorage implements DocumentStorage {

    private static final String FILE_EXTENSION = ".pdf";

    private final Path directory;

    public LocalDocumentStorage(LocalDocumentStorageProperties properties) {
        if (properties.directory() == null) {
            throw new DocumentStorageException(
                    "Property 'document.storage.local.directory' must be set");
        }
        this.directory = properties.directory();
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new DocumentStorageException(
                    "Could not create storage directory: " + directory, e);
        }
    }

    @Override
    public String store(UUID documentId, InputStream content) {
        Path target = resolve(documentId);
        try {
            Files.copy(content, target);
        } catch (FileAlreadyExistsException e) {
            throw new DocumentStorageException("Document already stored: " + documentId, e);
        } catch (IOException e) {
            deleteQuietly(target);
            throw new DocumentStorageException("Could not store document: " + documentId, e);
        }
        return target.toString();
    }

    @Override
    public InputStream retrieve(UUID documentId) {
        try {
            return Files.newInputStream(resolve(documentId));
        } catch (NoSuchFileException e) {
            throw new DocumentStorageException("Stored document not found: " + documentId, e);
        } catch (IOException e) {
            throw new DocumentStorageException("Could not read document: " + documentId, e);
        }
    }

    @Override
    public void delete(UUID documentId) {
        try {
            Files.deleteIfExists(resolve(documentId));
        } catch (IOException e) {
            throw new DocumentStorageException("Could not delete document: " + documentId, e);
        }
    }

    private Path resolve(UUID documentId) {
        return directory.resolve(documentId + FILE_EXTENSION);
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Best effort cleanup of a partially written file.
        }
    }
}
