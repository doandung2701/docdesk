package com.devcalost.llmapp.intent;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/** Compares the four classifier modes on the 10 held-out questions. Run with ./gradlew evalTest. */
@Tag("eval")
@SpringBootTest
class IntentComparisonTest {

  @Autowired
  IntentClassifier classifier;

  @Test
  void compareModes() {
    List<LabeledQuestion> test = LabeledQuestion.load("intents-test.jsonl");
    for (ClassifierMode mode : ClassifierMode.values()) {
      int correct = 0;
      long start = System.currentTimeMillis();
      for (LabeledQuestion q : test) {
        if (classifier.classify(q.question(), mode, 0.0) == q.intent()) correct++;
      }
      System.out.printf("INTENT %-17s accuracy=%d/%d  time=%dms%n",
          mode, correct, test.size(), System.currentTimeMillis() - start);
    }
  }
}
