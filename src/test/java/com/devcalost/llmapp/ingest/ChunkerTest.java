package com.devcalost.llmapp.ingest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ChunkerTest {

  @Test
  void packsParagraphsAndOverlaps() {
    String text = "one two three four\n\nfive six seven eight\n\nnine ten";
    List<String> chunks = Chunker.chunk(text, 4, 1);
    assertThat(chunks).containsExactly("one two three four", "four five six seven eight", "eight nine ten");
  }
}