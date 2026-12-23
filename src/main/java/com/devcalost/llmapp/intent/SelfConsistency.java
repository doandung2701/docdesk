package com.devcalost.llmapp.intent;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

@Service
public class SelfConsistency {

  public record Vote(Intent intent, double confidence) {}

  private final IntentClassifier classifier;

  public SelfConsistency(IntentClassifier classifier) {
    this.classifier = classifier;
  }

  /** Asks n times at temperature 0.7 and returns the majority label; agreement is the confidence. */
  public Vote vote(String question, ClassifierMode mode, int n) {
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      List<Future<Intent>> calls = IntStream.range(0, n)
          .mapToObj(i -> pool.submit(() -> classifier.classify(question, mode, 0.7)))
          .toList();
      Map<Intent, Long> counts = new EnumMap<>(Intent.class);
      for (Future<Intent> f : calls) {
        counts.merge(f.get(), 1L, Long::sum);
      }
      var best = Collections.max(counts.entrySet(), Map.Entry.comparingByValue());
      return new Vote(best.getKey(), best.getValue() / (double) n);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    } catch (ExecutionException e) {
      throw new IllegalStateException(e.getCause());
    }
  }
}