package com.example.ai_knowledge_platform.document.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ai_knowledge_platform.document.model.Document;
import com.example.ai_knowledge_platform.document.model.DocumentStatus;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DocumentRepositoryTest {

    @Autowired private DocumentRepository documentRepository;

    @Autowired private EntityManager entityManager;

    @Test
    void savesAndFindsDocumentById() {
        UUID id = UUID.randomUUID();
        documentRepository.saveAndFlush(newDocument(id));
        entityManager.clear();

        Document found = documentRepository.findById(id).orElseThrow();

        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getFileName()).isEqualTo("test.pdf");
        assertThat(found.getContentType()).isEqualTo("application/pdf");
        assertThat(found.getFileSize()).isEqualTo(1024L);
        assertThat(found.getStoragePath()).isEqualTo("./uploads/" + id + ".pdf");
        assertThat(found.getStatus()).isEqualTo(DocumentStatus.UPLOADED);
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getUpdatedAt()).isNotNull();
    }

    @Test
    void findAllReturnsSavedDocuments() {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        documentRepository.saveAndFlush(newDocument(firstId));
        documentRepository.saveAndFlush(newDocument(secondId));

        assertThat(documentRepository.findAll())
                .extracting(Document::getId)
                .contains(firstId, secondId);
    }

    @Test
    void persistsStatusChange() {
        UUID id = UUID.randomUUID();
        Document document = documentRepository.saveAndFlush(newDocument(id));

        document.changeStatus(DocumentStatus.PROCESSED);
        documentRepository.saveAndFlush(document);
        entityManager.clear();

        assertThat(documentRepository.findById(id))
                .get()
                .extracting(Document::getStatus)
                .isEqualTo(DocumentStatus.PROCESSED);
    }

    @Test
    void deletesDocumentById() {
        UUID id = UUID.randomUUID();
        documentRepository.saveAndFlush(newDocument(id));

        documentRepository.deleteById(id);
        documentRepository.flush();
        entityManager.clear();

        assertThat(documentRepository.findById(id)).isEmpty();
    }

    @Test
    void newDocumentIsPersistedWithoutMerge() {
        Document document = newDocument(UUID.randomUUID());
        assertThat(document.isNew()).isTrue();

        Document saved = documentRepository.saveAndFlush(document);

        // persist() keeps the same instance, merge() would return a copy
        assertThat(saved).isSameAs(document);
        assertThat(saved.isNew()).isFalse();
    }

    @Test
    void loadedDocumentIsNotNew() {
        UUID id = UUID.randomUUID();
        documentRepository.saveAndFlush(newDocument(id));
        entityManager.clear();

        assertThat(documentRepository.findById(id).orElseThrow().isNew()).isFalse();
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        assertThat(documentRepository.findById(UUID.randomUUID())).isEmpty();
    }

    private static Document newDocument(UUID id) {
        return Document.create(
                id, "test.pdf", "application/pdf", 1024L, "./uploads/" + id + ".pdf");
    }
}
