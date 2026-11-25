package com.example.ai_knowledge_platform.document.repository;

import com.example.ai_knowledge_platform.document.model.Document;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {}
