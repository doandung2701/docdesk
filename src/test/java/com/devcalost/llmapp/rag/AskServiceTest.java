package com.devcalost.llmapp.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class AskServiceTest {

  private final List<Document> sources = List.of(
      new Document("Pro costs $6 per month.", Map.of("source", "plans-and-pricing.md", "title", "Plans and pricing")),
      new Document("Pro costs $5 per month.", Map.of("source", "billing-faq.md", "title", "Billing FAQ")));

  @Test
  void numbersEverySource() {
    String text = AskService.numbered(sources);
    assertThat(text).contains("[1] plans-and-pricing.md | Plans and pricing").contains("[2] billing-faq.md");
  }

  @Test
  void keepsOnlyTheCitedSourcesAndIgnoresBadNumbers() {
    List<Citation> cited = AskService.cited("Pro costs $6 per month [1]. See also [1] and [7].", sources);
    assertThat(cited).containsExactly(new Citation(1, "plans-and-pricing.md", "Plans and pricing"));
  }
}