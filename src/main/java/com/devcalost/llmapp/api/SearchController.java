package com.devcalost.llmapp.api;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
class SearchController {

  record Hit(String source, String title, Double score, String text) {}

  private final VectorStore store;

  SearchController(VectorStore store) {
    this.store = store;
  }

  @GetMapping("/search")
  List<Hit> search(@RequestParam String q, @RequestParam(defaultValue = "5") int k) {
    return store.similaritySearch(SearchRequest.builder().query(q).topK(k).build()).stream()
        .map(SearchController::toHit)
        .toList();
  }

  private static Hit toHit(Document d) {
    String text = d.getText() == null ? "" : d.getText();
    return new Hit((String) d.getMetadata().get("source"), (String) d.getMetadata().get("title"),
        d.getScore(), text.substring(0, Math.min(200, text.length())));
  }
}