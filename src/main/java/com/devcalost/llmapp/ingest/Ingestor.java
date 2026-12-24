package com.devcalost.llmapp.ingest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;

@Service
public class Ingestor {
  private static final Logger log = LoggerFactory.getLogger(Ingestor.class);

  private final VectorStore store;
  private final JdbcClient jdbc;
  private final int chunkSize;
  private final int overlap;

  public Ingestor(VectorStore store, JdbcClient jdbc,
                  @Value("${docdesk.ingest.chunk-size:300}") int chunkSize,
                  @Value("${docdesk.ingest.overlap:50}") int overlap) {
    this.store = store;
    this.jdbc = jdbc;
    this.chunkSize = chunkSize;
    this.overlap = overlap;
  }
  /** Embeds every new chunk under root and returns how many were added. Unchanged chunks are skipped. */
  public int ingest(Path root) throws IOException {
    var batch = new ArrayList<Document>();
    try(var files = Files.walk(root)) {
      for(var file: files.filter(
          p -> p.toString().endsWith(".md")).sorted().toList()
      ) {
        var page = CorpusPage.read(file);
        for (var piece : Chunker.chunk(page.body(), chunkSize, overlap)) {
          var hash = DigestUtils
              .md5DigestAsHex(piece.getBytes(StandardCharsets.UTF_8));
          if (alreadyStored(hash)) {
            continue;
          }
          var meta = new HashMap<String, Object>() ;
          meta.put("source", page.file());
          meta.put("title", page.title());
          meta.put("category", page.category());
          meta.put("updated", page.meta().getOrDefault("updated", ""));
          meta.put("hash", hash);
          batch.add(new Document(piece, meta));
        }
      }
    }
    if (!batch.isEmpty()) {
      store.add(batch);
    }
    log.info("Embedded {} new chunks from {}", batch.size(), root);
    return batch.size();
  }
  private boolean alreadyStored(String hash) {
    return jdbc.sql("SELECT count(*) FROM vector_store WHERE metadata->>'hash' = ?")
        .param(hash).query(Long.class).single() > 0;
  }
}
