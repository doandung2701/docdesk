package com.devcalost.llmapp.api;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class FeedbackController {

  record FeedbackRequest(@NotBlank String conversationId, @NotBlank String question, @NotBlank String answer,
                         @NotNull Integer rating, @Size(max = 1000) String comment) {}

  private final JdbcClient jdbc;
  private final MeterRegistry meters;

  FeedbackController(JdbcClient jdbc, MeterRegistry meters) {
    this.jdbc = jdbc;
    this.meters = meters;
  }

  @PostMapping("/feedback")
  @ResponseStatus(HttpStatus.CREATED)
  void feedback(@Valid @RequestBody FeedbackRequest req) {
    if (req.rating() != 1 && req.rating() != -1) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "rating must be 1 or -1");
    }
    jdbc.sql("""
                INSERT INTO feedback (conversation_id, question, answer, rating, comment)
                VALUES (?, ?, ?, ?, ?)""")
        .params(req.conversationId(), req.question(), req.answer(), req.rating(), req.comment())
        .update();
    meters.counter("docdesk.feedback", "rating", req.rating() > 0 ? "up" : "down").increment();
  }
}