package com.insightagent.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {
    private static final int MAX_CHARS = 900;
    private static final int OVERLAP_CHARS = 120;

    public List<String> chunk(String text) {
        String normalized = normalize(text);
        if (normalized.isBlank()) {
            return List.of();
        }
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + MAX_CHARS, normalized.length());
            int boundary = findBoundary(normalized, start, end);
            String chunk = normalized.substring(start, boundary).trim();
            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }
            if (boundary >= normalized.length()) {
                break;
            }
            int nextStart = Math.max(0, boundary - OVERLAP_CHARS);
            start = nextStart <= start ? boundary : nextStart;
        }
        return chunks;
    }

    public int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        int asciiWords = text.split("\\s+").length;
        int cjkChars = 0;
        for (int i = 0; i < text.length(); i++) {
            Character.UnicodeScript script = Character.UnicodeScript.of(text.charAt(i));
            if (script == Character.UnicodeScript.HAN) {
                cjkChars++;
            }
        }
        return Math.max(1, asciiWords + cjkChars);
    }

    private String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[\\t ]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private int findBoundary(String text, int start, int hardEnd) {
        if (hardEnd >= text.length()) {
            return text.length();
        }
        int newline = text.lastIndexOf("\n\n", hardEnd);
        if (newline > start + MAX_CHARS / 2) {
            return newline;
        }
        int sentence = Math.max(text.lastIndexOf('。', hardEnd), Math.max(text.lastIndexOf('.', hardEnd), text.lastIndexOf('!', hardEnd)));
        if (sentence > start + MAX_CHARS / 2) {
            return sentence + 1;
        }
        return hardEnd;
    }
}
