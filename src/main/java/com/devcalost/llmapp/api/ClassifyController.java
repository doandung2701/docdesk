package com.devcalost.llmapp.api;

import com.devcalost.llmapp.intent.ClassifierMode;
import com.devcalost.llmapp.intent.SelfConsistency;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ClassifyController {

  record ClassifyRequest(@NotBlank String question, ClassifierMode mode, Integer votes) {}

  private final SelfConsistency selfConsistency;

  ClassifyController(SelfConsistency selfConsistency) {
    this.selfConsistency = selfConsistency;
  }

  @PostMapping("/classify")
  SelfConsistency.Vote classify(@Valid @RequestBody ClassifyRequest req) {
    ClassifierMode mode = req.mode() == null ? ClassifierMode.FEW_SHOT_SIMILAR : req.mode();
    int votes = req.votes() == null ? 3 : req.votes();
    return selfConsistency.vote(req.question(), mode, votes);
  }
}
