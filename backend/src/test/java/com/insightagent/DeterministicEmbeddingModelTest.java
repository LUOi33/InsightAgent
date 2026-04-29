package com.insightagent;

import com.insightagent.ai.DeterministicEmbeddingModel;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DeterministicEmbeddingModelTest {
    private final DeterministicEmbeddingModel model = new DeterministicEmbeddingModel(384);

    @Test
    void producesConfiguredDimensions() {
        assertThat(model.embedText("refund order policy")).hasSize(384);
    }

    @Test
    void producesDeterministicVectors() {
        assertThat(model.embedText("same text")).containsExactly(model.embedText("same text"));
    }

    @Test
    void normalizesNonEmptyVector() {
        float[] vector = model.embedText("customer order refund");
        double norm = 0;
        for (float value : vector) {
            norm += value * value;
        }
        assertThat(Math.sqrt(norm)).isCloseTo(1.0, org.assertj.core.data.Offset.offset(0.0001));
    }

    @Test
    void similarTextSharesPositiveDotProduct() {
        float[] left = model.embedText("refund order policy");
        float[] right = model.embedText("order refund amount");
        assertThat(dot(left, right)).isGreaterThan(0);
    }

    private double dot(float[] left, float[] right) {
        double sum = 0;
        for (int i = 0; i < left.length; i++) {
            sum += left[i] * right[i];
        }
        return sum;
    }
}

