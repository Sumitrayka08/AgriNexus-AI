package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class KnowledgeDocumentRequest {

    @NotBlank(message = "Document title is required")
    @Size(max = 255, message = "Document title must be at most 255 characters")
    private String title;

    @Size(max = 100, message = "Category must be at most 100 characters")
    private String category;

    @NotBlank(message = "Document content is required")
    private String content;

    @Size(max = 255, message = "Source must be at most 255 characters")
    private String source;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
