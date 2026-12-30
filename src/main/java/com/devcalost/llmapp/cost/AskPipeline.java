package com.devcalost.llmapp.cost;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.QueryRewriter;
import com.devcalost.llmapp.ship.ResilientAnswerer;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * /api/ask with cost control (step 10) and fallbacks (step 12):
 * chosen model, then the cheap model, then a looser cache match, then a polite "busy" answer.
 */
@Service
public class AskPipeline {

  public static final String BUSY = "DocDesk is busy right now. Please try again in a minute.";

  private static final Logger log = LoggerFactory.getLogger(AskPipeline.class);

  private final QueryRewriter rewriter;
  private final ResilientAnswerer answerer;
  private final ExactCache exact;
  private final SemanticCache semantic;
  private final ModelRouter router;
  private final DailyBudget budget;
  private final MeterRegistry meters;

  public AskPipeline(QueryRewriter rewriter, ResilientAnswerer answerer, ExactCache exact, SemanticCache semantic,
                     ModelRouter router, DailyBudget budget, MeterRegistry meters) {
    this.rewriter = rewriter;
    this.answerer = answerer;
    this.exact = exact;
    this.semantic = semantic;
    this.router = router;
    this.budget = budget;
    this.meters = meters;
  }

  public AskResponse ask(String conversationId, String question) {
    String standalone;
    try {
      standalone = rewriter.standalone(conversationId, question);
    } catch (RuntimeException e) {
      standalone = question; // rewriting is nice to have; answer the raw question instead
    }
    Optional<AskResponse> hit = exact.get(standalone).or(semanticHit(standalone));
    if (hit.isPresent()) {
      meters.counter("docdesk.cache.hit").increment();
      return hit.get().asCached();
    }
    String model = budget.overLimit() ? router.cheap() : router.choose(standalone);
    AskResponse response = answerWithFallback(conversationId, question, standalone, model);
    budget.add(response.tokens());
    if (!response.citations().isEmpty()) {
      // Cache only grounded answers, so a bad "I don't know" is not served for a day.
      exact.put(standalone, response);
      semantic.put(standalone, response);
    }
    return response;
  }

  private AskResponse answerWithFallback(String conversationId, String question, String standalone, String model) {
    try {
      return answerer.answer(conversationId, question, standalone, model);
    } catch (RuntimeException e) {
      log.warn("Model {} failed: {}", model, e.getMessage());
    }
    if (!model.equals(router.cheap())) {
      try {
        meters.counter("docdesk.fallback", "level", "cheap").increment();
        return answerer.answer(conversationId, question, standalone, router.cheap());
      } catch (RuntimeException e) {
        log.warn("Cheap model failed too: {}", e.getMessage());
      }
    }
    Optional<AskResponse> near = safe(() -> semantic.get(standalone, 0.2));
    if (near.isPresent()) {
      meters.counter("docdesk.fallback", "level", "cache").increment();
      return near.get().asCached();
    }
    meters.counter("docdesk.fallback", "level", "busy").increment();
    return new AskResponse(BUSY, List.of(), standalone, "none", 0, false);
  }

  private Supplier<Optional<AskResponse>> semanticHit(String standalone) {
    return () -> safe(() -> semantic.get(standalone));
  }

  /** The caches need the embedding model; if Ollama is down, skip the cache instead of failing. */
  private static Optional<AskResponse> safe(Supplier<Optional<AskResponse>> lookup) {
    try {
      return lookup.get();
    } catch (RuntimeException e) {
      return Optional.empty();
    }
  }
}