package com.insightagent;

import com.insightagent.service.TextChunker;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextChunkerTest {
    private final TextChunker chunker = new TextChunker();

    @Test
    void returnsNoChunksForBlankText() {
        assertThat(chunker.chunk("   \n\n")).isEmpty();
    }

    @Test
    void keepsShortTextAsSingleChunk() {
        assertThat(chunker.chunk("refund policy requires approval")).containsExactly("refund policy requires approval");
    }

    @Test
    void splitsLongTextIntoOverlappedChunks() {
        String text = "A ".repeat(1200) + "final policy";
        assertThat(chunker.chunk(text)).hasSizeGreaterThan(1);
    }

    @Test
    void normalizesWhitespace() {
        assertThat(chunker.chunk("alpha\t\tbeta\r\n\r\n\r\n gamma").getFirst()).contains("alpha beta");
    }

    @Test
    void estimatesCjkAndAsciiTokens() {
        assertThat(chunker.estimateTokens("hello world 退款政策")).isGreaterThanOrEqualTo(6);
    }
}

