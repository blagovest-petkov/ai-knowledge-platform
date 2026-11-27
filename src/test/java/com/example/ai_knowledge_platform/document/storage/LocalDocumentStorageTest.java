package com.example.ai_knowledge_platform.document.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalDocumentStorageTest {

    @TempDir Path tempDir;

    private Path storageDir;
    private LocalDocumentStorage storage;

    @BeforeEach
    void setUp() {
        storageDir = tempDir.resolve("storage").resolve("documents");
        storage = new LocalDocumentStorage(new LocalDocumentStorageProperties(storageDir));
    }

    @Test
    void createsStorageDirectoryIfMissing() {
        assertThat(storageDir).isDirectory();
    }

    @Test
    void failsWhenDirectoryIsNotConfigured() {
        assertThatThrownBy(() -> new LocalDocumentStorage(new LocalDocumentStorageProperties(null)))
                .isInstanceOf(DocumentStorageException.class);
    }

    @Test
    void failsWhenDirectoryCannotBeCreated() throws IOException {
        Path regularFile = Files.createFile(tempDir.resolve("not-a-directory"));

        assertThatThrownBy(() ->
                        new LocalDocumentStorage(
                                new LocalDocumentStorageProperties(
                                        regularFile.resolve("documents"))))
                .isInstanceOf(DocumentStorageException.class);
    }

    @Test
    void storesContentUnderUuidBasedPath() throws IOException {
        UUID id = UUID.randomUUID();
        byte[] content = "pdf content".getBytes(StandardCharsets.UTF_8);

        String storagePath = storage.store(id, new ByteArrayInputStream(content));

        Path expected = storageDir.resolve(id + ".pdf");
        assertThat(storagePath).isEqualTo(expected.toString());
        assertThat(expected).exists().hasBinaryContent(content);
    }

    @Test
    void storedFileNameContainsOnlyTheUuid() {
        UUID id = UUID.randomUUID();

        String storagePath = storage.store(id, stream("content"));

        assertThat(Path.of(storagePath).getFileName().toString()).isEqualTo(id + ".pdf");
    }

    @Test
    void returnsPathRelativeToConfiguredDirectory() {
        LocalDocumentStorage relativeStorage =
                new LocalDocumentStorage(new LocalDocumentStorageProperties(relativeDir()));
        UUID id = UUID.randomUUID();

        String storagePath = relativeStorage.store(id, stream("content"));

        assertThat(Path.of(storagePath).isAbsolute()).isFalse();
        assertThat(storagePath).isEqualTo(relativeDir().resolve(id + ".pdf").toString());
        relativeStorage.delete(id);
    }

    @Test
    void differentDocumentsAreStoredInSeparateFiles() throws IOException {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        String firstPath = storage.store(first, stream("first"));
        String secondPath = storage.store(second, stream("second"));

        assertThat(firstPath).isNotEqualTo(secondPath);
        assertThat(Files.readString(Path.of(firstPath))).isEqualTo("first");
        assertThat(Files.readString(Path.of(secondPath))).isEqualTo("second");
    }

    @Test
    void doesNotOverwriteExistingDocument() throws IOException {
        UUID id = UUID.randomUUID();
        String storagePath = storage.store(id, stream("original"));

        assertThatThrownBy(() -> storage.store(id, stream("replacement")))
                .isInstanceOf(DocumentStorageException.class)
                .hasMessageContaining(id.toString());
        assertThat(Files.readString(Path.of(storagePath))).isEqualTo("original");
    }

    @Test
    void removesPartialFileWhenStoringFails() {
        UUID id = UUID.randomUUID();
        InputStream failing =
                new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("read failed");
                    }
                };

        assertThatThrownBy(() -> storage.store(id, failing))
                .isInstanceOf(DocumentStorageException.class);
        assertThat(storageDir.resolve(id + ".pdf")).doesNotExist();
    }

    @Test
    void retrievesStoredContent() throws IOException {
        UUID id = UUID.randomUUID();
        byte[] content = "stored bytes".getBytes(StandardCharsets.UTF_8);
        storage.store(id, new ByteArrayInputStream(content));

        try (InputStream retrieved = storage.retrieve(id)) {
            assertThat(retrieved.readAllBytes()).isEqualTo(content);
        }
    }

    @Test
    void retrievingMissingDocumentThrows() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> storage.retrieve(id))
                .isInstanceOf(DocumentStorageException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void deletesStoredDocument() {
        UUID id = UUID.randomUUID();
        String storagePath = storage.store(id, stream("content"));

        storage.delete(id);

        assertThat(Path.of(storagePath)).doesNotExist();
    }

    @Test
    void deletingMissingDocumentDoesNothing() {
        assertThatCode(() -> storage.delete(UUID.randomUUID())).doesNotThrowAnyException();
    }

    @Test
    void deleteRemovesOnlyTheRequestedDocument() {
        UUID kept = UUID.randomUUID();
        UUID deleted = UUID.randomUUID();
        String keptPath = storage.store(kept, stream("kept"));
        storage.store(deleted, stream("deleted"));

        storage.delete(deleted);

        assertThat(Path.of(keptPath)).exists();
        assertThat(storageDir.resolve(deleted + ".pdf")).doesNotExist();
    }

    private Path relativeDir() {
        return Path.of("").toAbsolutePath().relativize(tempDir.resolve("relative"));
    }

    private static InputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
