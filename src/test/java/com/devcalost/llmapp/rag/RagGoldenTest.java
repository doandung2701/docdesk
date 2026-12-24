package com.devcalost.llmapp.rag;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Real model, real embeddings. Ingest the corpus first, then run ./gradlew evalTest --tests '*RagGoldenTest'. */
@Tag("eval")
@SpringBootTest
class RagGoldenTest {

  @Autowired AskService ask;

  @Test
  void goldenSet() {
    List<RagCase> cases = RagCase.load();
    int retrieved = 0, cited = 0, correct = 0;
    for (RagCase c : cases) {
      AskResponse r = ask.ask("eval-" + UUID.randomUUID(), c.question());
      boolean inSources = ask.sources(c.question()).stream()
          .anyMatch(d -> c.expectedSource().equals(d.getMetadata().get("source")));
      boolean citesIt = r.citations().stream().anyMatch(x -> x.source().equals(c.expectedSource()));
      boolean hasWords = c.mustContain().stream()
          .allMatch(w -> r.answer().toLowerCase().contains(w.toLowerCase()));
      if (inSources || c.expectedSource().isEmpty()) retrieved++;
      if (citesIt || c.expectedSource().isEmpty()) cited++;
      if (hasWords) correct++;
      System.out.printf("%s retrieved=%s cited=%s correct=%s | %s%n", c.id(), inSources, citesIt, hasWords,
          r.answer().replace('\n', ' '));
    }
    System.out.printf("RETRIEVED %d/%d  CITED %d/%d  CORRECT %d/%d%n",
        retrieved, cases.size(), cited, cases.size(), correct, cases.size());
  }
}