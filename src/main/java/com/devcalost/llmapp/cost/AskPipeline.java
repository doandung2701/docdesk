package com.devcalost.llmapp.cost;

import com.devcalost.llmapp.rag.AskResponse;
import com.devcalost.llmapp.rag.AskService;
import com.devcalost.llmapp.rag.QueryRewriter;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** /api/ask with cost control: exact cache, semantic cache, model routing and a daily token budget. */
@Service
public class AskPipeline {

  private final QueryRewriter rewriter;
  private final AskService ask;
  private final ExactCache exact;
  private final SemanticCache semantic;
  private final ModelRouter router;
  private final DailyBudget budget;

  public AskPipeline(QueryRewriter rewriter, AskService ask, ExactCache exact, SemanticCache semantic,
                     ModelRouter router, DailyBudget budget) {
    this.rewriter = rewriter;
    this.ask = ask;
    this.exact = exact;
    this.semantic = semantic;
    this.router = router;
    this.budget = budget;
  }

  public AskResponse ask(String conversationId, String question) {
    String standalone = rewriter.standalone(conversationId, question);
    Optional<AskResponse> hit = exact.get(standalone).or(() -> semantic.get(standalone));
    if (hit.isPresent()) {
      return hit.get().asCached();
    }
    String model = budget.overLimit() ? router.cheap() : router.choose(standalone);
    AskResponse response = ask.answer(conversationId, question, standalone, model);
    budget.add(response.tokens());
    if (!response.citations().isEmpty()) {
      // Cache only grounded answers, so a bad "I don't know" is not served for a day.
      exact.put(standalone, response);
      semantic.put(standalone, response);
    }
    return response;
  }
}