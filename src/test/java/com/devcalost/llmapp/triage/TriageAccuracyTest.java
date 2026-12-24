package com.devcalost.llmapp.triage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.devcalost.llmapp.intent.Intent;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

/** Field-level accuracy of the triage step. Run with ./gradlew evalTest. */
@Tag("eval")
@SpringBootTest
class TriageAccuracyTest {

  record Expected(String question, Intent intent, String area, boolean needsHuman) {}

  @Autowired TriageService triage;

  @Test
  void fieldAccuracy() throws IOException {
    JsonMapper json = JsonMapper.builder().build();
    List<Expected> cases = new ClassPathResource("triage.jsonl").getContentAsString(StandardCharsets.UTF_8)
        .lines().filter(l -> !l.isBlank()).map(l -> json.readValue(l, Expected.class)).toList();
    int intent = 0, area = 0, human = 0, fallbacks = 0;
    for (Expected e : cases) {
      Triage t = triage.triage(e.question());
      if (t.confidence() == 0.0 && t.needsHuman() && t.summary().startsWith("Needs a person")) fallbacks++;
      if (t.intent() == e.intent()) intent++;
      if (t.area().toLowerCase().contains(e.area())) area++;
      if (t.needsHuman() == e.needsHuman()) human++;
    }
    int n = cases.size();
    System.out.printf("TRIAGE intent=%d/%d area=%d/%d needsHuman=%d/%d fallbacks=%d%n",
        intent, n, area, n, human, n, fallbacks);
  }
}