package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.KnowledgeDocumentRequest;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.entity.KnowledgeDocument;
import com.agrinexus.service.KnowledgeBaseService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/knowledge")
public class AdminKnowledgeController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "title", "category", "createdAt");

    private final KnowledgeBaseService knowledgeBaseService;

    public AdminKnowledgeController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @PostMapping
    public ResponseEntity<?> addDocument(@Valid @RequestBody KnowledgeDocumentRequest request) {
        KnowledgeDocument doc = knowledgeBaseService.addDocument(
                request.getTitle(),
                request.getCategory(),
                request.getContent(),
                request.getSource()
        );
        return ResponseEntity.ok(doc);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<KnowledgeDocument>> getAllDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        return ResponseEntity.ok(PagedResponse.from(knowledgeBaseService.getAllDocuments(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<KnowledgeDocument> getDocumentById(@PathVariable Long id) {
        return ResponseEntity.ok(knowledgeBaseService.getDocumentById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteDocument(@PathVariable Long id) {
        knowledgeBaseService.deleteDocument(id);
        return ResponseEntity.ok(Map.of("message", "Knowledge document deleted and removed from RAG index", "id", id));
    }
}

