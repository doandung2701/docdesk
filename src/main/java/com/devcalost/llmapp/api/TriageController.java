package com.devcalost.llmapp.api;

import com.devcalost.llmapp.triage.Triage;
import com.devcalost.llmapp.triage.TriageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class TriageController {

  record TriageRequest(@NotBlank String question) {}

  private final TriageService triage;

  TriageController(TriageService triage) {
    this.triage = triage;
  }

  @PostMapping("/triage")
  Triage triage(@Valid @RequestBody TriageRequest req) {
    return triage.triage(req.question());
  }
}