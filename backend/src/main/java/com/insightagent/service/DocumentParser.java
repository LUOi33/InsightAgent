package com.insightagent.service;

import com.insightagent.common.AppException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class DocumentParser {
    public String parse(MultipartFile file) {
        if (file.isEmpty()) {
            throw AppException.badRequest("Uploaded file is empty");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String lower = filename.toLowerCase(Locale.ROOT);
        try {
            if (lower.endsWith(".pdf") || "application/pdf".equalsIgnoreCase(file.getContentType())) {
                return parsePdf(file.getBytes());
            }
            if (lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".markdown")) {
                return new String(file.getBytes(), StandardCharsets.UTF_8);
            }
            throw AppException.badRequest("Only PDF, TXT and Markdown files are supported");
        } catch (IOException ex) {
            throw AppException.badRequest("Failed to parse document: " + ex.getMessage());
        }
    }

    private String parsePdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }
}

