package com.devcalost.llmapp.eval;

import com.devcalost.llmapp.llm.LlmGateway;
import com.devcalost.llmapp.llm.PromptRegistry;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

@Tag("eval")
@SpringBootTest
public class PromptHarnessTest {
  @Autowired
  LlmGateway llm;
  @Autowired
  PromptRegistry prompts;

  private final AnswerScorer scorer = new AnswerScorer();

  @ParameterizedTest
  @ValueSource(strings = {"v1", "v2"})
  void scorePromptVersion(String version) {
    List<GoldenCase> cases = GoldenCase.load("golden.jsonl");
    String system = prompts.render("answer", version,
        Map.of("product", "Pagewren"));
    double length = 0, keywords =0, forbidden = 0, format = 0;
    for (GoldenCase c : cases) {
      var answer = llm.complete("answer:" + version, system, c.question()
      , 0.0).text();
      var s = scorer.score(answer, c.mustContain());
      length += s.lengthOk() ? 1 : 0;
      keywords += s.keywordShare();
      forbidden += s.noForbidden() ? 1 : 0;
      format += s.formatOk() ? 1 : 0;
    }
    int n = cases.size();
    System.out.printf("PROMPT SCORES %s  length=%.2f keywords=%.2f noForbidden=%.2f format=%.2f%n",
        version, length / n, keywords / n, forbidden / n, format / n);
  }
}
