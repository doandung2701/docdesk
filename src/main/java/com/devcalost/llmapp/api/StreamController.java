package com.devcalost.llmapp.api;

import com.devcalost.llmapp.rag.StreamingAnswers;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/** Server-sent events: the browser shows the answer while the model is still writing it. */
@RestController
@RequestMapping("/api")
class StreamController {

  record StreamRequest(@NotBlank String conversationId, @NotBlank @Size(max = 2000) String question) {}

  private final StreamingAnswers answers;

  StreamController(StreamingAnswers answers) {
    this.answers = answers;
  }

  @PostMapping(path = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  Flux<String> stream(@Valid @RequestBody StreamRequest req) {
    return answers.stream(req.conversationId(), req.question());
  }
}