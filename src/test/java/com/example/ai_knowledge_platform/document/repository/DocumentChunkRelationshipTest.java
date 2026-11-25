package com.example.ai_knowledge_platform.document.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ai_knowledge_platform.document.model.Document;
import com.example.ai_knowledge_platform.document.model.DocumentChunk;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DocumentChunkRelationshipTest {

    @Autowired private DocumentRepository documentRepository;

    @Autowired private DocumentChunkRepository chunkRepository;

    @Autowired private EntityManager entityManager;

    @Test
    void chunksBelongToTheirDocument() {
        Document document = saveDocument("report.pdf");
        chunkRepository.save(DocumentChunk.create(document, 0, "first"));
        chunkRepository.save(DocumentChunk.create(document, 1, "second"));
        chunkRepository.flush();
        entityManager.clear();

        List<DocumentChunk> chunks =
                chunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId());

        assertThat(chunks).hasSize(2);
        assertThat(chunks)
                .allSatisfy(chunk -> {
                    assertThat(chunk.getDocument().getId()).isEqualTo(document.getId());
                    assertThat(chunk.getDocument().getFileName()).isEqualTo("report.pdf");
                });
    }

    @Test
    void deletingDocumentCascadesToItsChunksOnly() {
        Document document = saveDocument("delete-me.pdf");
        Document otherDocument = saveDocument("keep-me.pdf");
        chunkRepository.save(DocumentChunk.create(document, 0, "first"));
        chunkRepository.save(DocumentChunk.create(document, 1, "second"));
        chunkRepository.save(DocumentChunk.create(otherDocument, 0, "other"));
        chunkRepository.flush();
        entityManager.clear();

        documentRepository.deleteById(document.getId());
        documentRepository.flush();
        entityManager.clear();

        assertThat(documentRepository.findById(document.getId())).isEmpty();
        assertThat(chunkRepository.countByDocumentId(document.getId())).isZero();
        assertThat(chunkRepository.countByDocumentId(otherDocument.getId())).isEqualTo(1);
    }

    @Test
    void chunksAreReturnedInChunkIndexOrder() {
        Document document = saveDocument("ordered.pdf");
        for (int index : new int[] {3, 0, 2, 1}) {
            chunkRepository.save(DocumentChunk.create(document, index, "chunk " + index));
        }
        chunkRepository.flush();
        entityManager.clear();

        assertThat(chunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId()))
                .extracting(DocumentChunk::getChunkIndex)
                .containsExactly(0, 1, 2, 3);
    }

    @Test
    void allowsSameChunkIndexAcrossDifferentDocuments() {
        Document first = saveDocument("first.pdf");
        Document second = saveDocument("second.pdf");

        chunkRepository.save(DocumentChunk.create(first, 0, "first"));
        chunkRepository.save(DocumentChunk.create(second, 0, "second"));
        chunkRepository.flush();

        assertThat(chunkRepository.countByDocumentId(first.getId())).isEqualTo(1);
        assertThat(chunkRepository.countByDocumentId(second.getId())).isEqualTo(1);
    }

    @Test
    void rejectsNegativeChunkIndex() {
        Document document = saveDocument("negative.pdf");

        assertThatThrownBy(() ->
                        chunkRepository.saveAndFlush(DocumentChunk.create(document, -1, "invalid")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_document_chunks_chunk_index_non_negative");
    }

    private Document saveDocument(String fileName) {
        UUID id = UUID.randomUUID();
        return documentRepository.saveAndFlush(
                Document.create(
                        id, fileName, "application/pdf", 1024L, "./uploads/" + id + ".pdf"));
    }
}
