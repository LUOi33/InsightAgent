package com.insightagent.ai;

import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.document.Document;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DeterministicEmbeddingModel implements EmbeddingModel {
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\p{L}\\p{N}]+");
    private final int dimensions;

    public DeterministicEmbeddingModel(int dimensions) {
        this.dimensions = dimensions;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        List<String> instructions = request.getInstructions();
        for (int i = 0; i < instructions.size(); i++) {
            embeddings.add(new Embedding(embedText(instructions.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document.getText());
    }

    public float[] embedText(String text) {
        float[] vector = new float[dimensions];
        Matcher matcher = TOKEN_PATTERN.matcher(text == null ? "" : text.toLowerCase(Locale.ROOT));
        int tokenCount = 0;
        while (matcher.find()) {
            String token = matcher.group();
            addToken(vector, token, 1.0f);
            tokenCount++;
            if (token.length() > 8) {
                for (int i = 0; i < token.length() - 1; i++) {
                    addToken(vector, token.substring(i, i + 2), 0.35f);
                }
            }
        }
        if (tokenCount == 0 && text != null) {
            for (int i = 0; i < text.length(); i++) {
                addToken(vector, String.valueOf(text.charAt(i)), 0.25f);
            }
        }
        normalize(vector);
        return vector;
    }

    private void addToken(float[] vector, String token, float weight) {
        byte[] digest = sha256(token);
        int index = Math.floorMod(((digest[0] & 0xff) << 8) + (digest[1] & 0xff), dimensions);
        int sign = (digest[2] & 1) == 0 ? 1 : -1;
        vector[index] += sign * weight;
    }

    private byte[] sha256(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(token.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void normalize(float[] vector) {
        double sum = 0;
        for (float v : vector) {
            sum += v * v;
        }
        double norm = Math.sqrt(sum);
        if (norm == 0) {
            return;
        }
        for (int i = 0; i < vector.length; i++) {
            vector[i] = (float) (vector[i] / norm);
        }
    }
}
