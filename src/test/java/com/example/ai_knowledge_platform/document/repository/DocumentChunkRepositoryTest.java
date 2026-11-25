package com.example.ai_knowledge_platform.document.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import com.example.ai_knowledge_platform.document.model.Document;
import com.example.ai_knowledge_platform.document.model.DocumentChunk;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DocumentChunkRepositoryTest {

    @Autowired private DocumentRepository documentRepository;

    @Autowired private DocumentChunkRepository chunkRepository;

    @Autowired private EntityManager entityManager;

    @Test
    void savesAndFindsChunkById() {
        Document document = saveDocument();
        DocumentChunk chunk =
                chunkRepository.saveAndFlush(DocumentChunk.create(document, 0, "first chunk"));
        entityManager.clear();

        DocumentChunk found = chunkRepository.findById(chunk.getId()).orElseThrow();

        assertThat(found.getChunkIndex()).isZero();
        assertThat(found.getContent()).isEqualTo("first chunk");
        assertThat(found.getDocument().getId()).isEqualTo(document.getId());
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void newChunkIsPersistedWithoutMerge() {
        Document document = saveDocument();
        DocumentChunk chunk = DocumentChunk.create(document, 0, "content");
        assertThat(chunk.isNew()).isTrue();

        DocumentChunk saved = chunkRepository.saveAndFlush(chunk);

        // persist() keeps the same instance, merge() would return a copy
        assertThat(saved).isSameAs(chunk);
        assertThat(saved.isNew()).isFalse();

        entityManager.clear();
        assertThat(chunkRepository.findById(chunk.getId()).orElseThrow().isNew()).isFalse();
    }

    @Test
    void findsChunksOfDocumentOrderedByChunkIndex() {
        Document document = saveDocument();
        Document otherDocument = saveDocument();
        chunkRepository.save(DocumentChunk.create(document, 2, "third"));
        chunkRepository.save(DocumentChunk.create(document, 0, "first"));
        chunkRepository.save(DocumentChunk.create(document, 1, "second"));
        chunkRepository.save(DocumentChunk.create(otherDocument, 0, "other"));
        chunkRepository.flush();
        entityManager.clear();

        assertThat(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId()))
                .extracting(DocumentChunk::getChunkIndex, DocumentChunk::getContent)
                .containsExactly(tuple(0, "first"), tuple(1, "second"), tuple(2, "third"));
    }

    @Test
    void findByDocumentIdReturnsEmptyListForDocumentWithoutChunks() {
        Document document = saveDocument();

        assertThat(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId()))
                .isEmpty();
    }

    @Test
    void countsChunksOfDocument() {
        Document document = saveDocument();
        Document otherDocument = saveDocument();
        chunkRepository.save(DocumentChunk.create(document, 0, "first"));
        chunkRepository.save(DocumentChunk.create(document, 1, "second"));
        chunkRepository.save(DocumentChunk.create(otherDocument, 0, "other"));
        chunkRepository.flush();

        assertThat(chunkRepository.countByDocumentId(document.getId())).isEqualTo(2);
        assertThat(chunkRepository.countByDocumentId(UUID.randomUUID())).isZero();
    }

    @Test
    void deletesChunk() {
        Document document = saveDocument();
        DocumentChunk chunk =
                chunkRepository.saveAndFlush(DocumentChunk.create(document, 0, "content"));

        chunkRepository.delete(chunk);
        chunkRepository.flush();
        entityManager.clear();

        assertThat(chunkRepository.findById(chunk.getId())).isEmpty();
        assertThat(documentRepository.findById(document.getId())).isPresent();
    }

    @Test
    void rejectsDuplicateChunkIndexWithinDocument() {
        Document document = saveDocument();
        chunkRepository.saveAndFlush(DocumentChunk.create(document, 0, "first"));

        assertThatThrownBy(() ->
                        chunkRepository.saveAndFlush(
                                DocumentChunk.create(document, 0, "duplicate")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_document_chunk_index");
    }

    private Document saveDocument() {
        UUID id = UUID.randomUUID();
        return documentRepository.saveAndFlush(
                Document.create(
                        id, "test.pdf", "application/pdf", 1024L, "./uploads/" + id + ".pdf"));
    }
}
