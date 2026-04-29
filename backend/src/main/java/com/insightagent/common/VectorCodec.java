package com.insightagent.common;

import java.util.Arrays;
import java.util.stream.Collectors;

public final class VectorCodec {
    private VectorCodec() {
    }

    public static String toPgVector(float[] vector) {
        return Arrays.stream(toDoubleArray(vector))
                .mapToObj(value -> String.format(java.util.Locale.ROOT, "%.6f", value))
                .collect(Collectors.joining(",", "[", "]"));
    }

    public static float[] parsePgVector(String value) {
        if (value == null || value.length() < 2) {
            return new float[0];
        }
        String content = value.substring(1, value.length() - 1).trim();
        if (content.isEmpty()) {
            return new float[0];
        }
        String[] parts = content.split(",");
        float[] vector = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Float.parseFloat(parts[i].trim());
        }
        return vector;
    }

    private static double[] toDoubleArray(float[] vector) {
        double[] result = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            result[i] = vector[i];
        }
        return result;
    }
}

