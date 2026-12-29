package com.devcalost.llmapp.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.AskService;
import com.devcalost.llmapp.rag.RagCase;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Grades /api/ask on the golden set with three checks: required words, Spring AI's RelevancyEvaluator
 * and the rubric judge. Fails when a pass rate drops more than 10 points under eval-baseline.json.
 * Run: ./gradlew evalTest --tests '*RagJudgeTest'   (add -Deval.sample=10 for a quick run)
 */
@Tag("eval")
@SpringBootTest
class RagJudgeTest {

  @Autowired AskService ask;
  @Autowired @Qualifier("judgeClient") ChatClient judgeClient;

  @Test
  void judgeTheGoldenSet() throws Exception {
    int sample = Integer.parseInt(System.getProperty("eval.sample", "1000"));
    List<RagCase> cases = RagCase.load().stream().limit(sample).toList();
    RelevancyEvaluator relevancy = RelevancyEvaluator.builder().chatClientBuilder(judgeClient.mutate()).build();
    RubricJudge rubric = new RubricJudge(judgeClient);

    int words = 0, relevant = 0, rubricPass = 0;
    for (RagCase c : cases) {
      List<Document> sources = ask.sources(c.question());
      AskResponse r = ask.ask("eval-" + UUID.randomUUID(), c.question());
      boolean hasWords = c.mustContain().stream().allMatch(w -> r.answer().toLowerCase().contains(w.toLowerCase()));
      boolean isRelevant = relevancy.evaluate(new EvaluationRequest(c.question(), sources, r.answer())).isPass();
      RubricJudge.Verdict v = rubric.grade(c.question(), AskService.numbered(sources), r.answer());
      if (hasWords) words++;
      if (isRelevant) relevant++;
      if (v.pass()) rubricPass++;
      System.out.printf("%s words=%s relevant=%s rubric=%d/%d %s%n", c.id(), hasWords, isRelevant,
          v.faithfulness(), v.helpfulness(), v.reason());
    }
    int n = cases.size();
    Map<String, Double> rates = Map.of(
        "words", (double) words / n, "relevant", (double) relevant / n, "rubric", (double) rubricPass / n);
    System.out.printf("words %d/%d (%s)  relevant %d/%d (%s)  rubric %d/%d (%s)%n",
        words, n, Stats.wilson(words, n), relevant, n, Stats.wilson(relevant, n),
        rubricPass, n, Stats.wilson(rubricPass, n));

    JsonMapper json = JsonMapper.builder().build();
    Files.createDirectories(Path.of("build/eval"));
    json.writeValue(Path.of("build/eval/rag-judge.json").toFile(), rates);

    @SuppressWarnings("unchecked")
    Map<String, Double> baseline = json.readValue(new ClassPathResource("eval-baseline.json").getInputStream(), Map.class);
    baseline.forEach((metric, base) ->
        assertThat(rates.get(metric)).as(metric + " against baseline " + base).isGreaterThanOrEqualTo(base - 0.10));
  }
}