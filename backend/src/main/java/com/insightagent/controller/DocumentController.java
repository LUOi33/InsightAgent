package com.insightagent.controller;

import com.insightagent.common.ApiResponse;
import com.insightagent.dto.DocumentDtos;
import com.insightagent.security.SecurityUtils;
import com.insightagent.service.DocumentService;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/knowledge-bases/{knowledgeBaseId}/documents")
public class DocumentController {
    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<DocumentDtos.UploadResult> upload(@PathVariable UUID knowledgeBaseId,
                                                         @RequestParam("file") MultipartFile file,
                                                         Authentication authentication) {
        return ApiResponse.created(documentService.upload(knowledgeBaseId, file, SecurityUtils.principal(authentication)));
    }

    @GetMapping
    public ApiResponse<List<DocumentDtos.DocumentView>> list(@PathVariable UUID knowledgeBaseId,
                                                             Authentication authentication) {
        return ApiResponse.ok(documentService.list(knowledgeBaseId, SecurityUtils.principal(authentication)));
    }
}

