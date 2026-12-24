package com.devcalost.llmapp.support;


import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

/**
 * A 768-dimension stand-in for nomic-embed-text, so tests run without Ollama.
 * It hashes words into buckets, like the lesson's TF-IDF embedder: texts that share words end up close.
 */
public class FakeEmbeddingModel implements EmbeddingModel {

  public static final int DIMENSIONS = 768;

  @Override
  public EmbeddingResponse call(EmbeddingRequest request) {
    List<Embedding> out = new ArrayList<>();
    for (int i = 0; i < request.getInstructions().size(); i++) {
      out.add(new Embedding(vector(request.getInstructions().get(i)), i));
    }
    return new EmbeddingResponse(out);
  }

  @Override
  public float[] embed(Document document) {
    return vector(document.getText());
  }

  @Override
  public int dimensions() {
    return DIMENSIONS;
  }

  static float[] vector(String text) {
    float[] v = new float[DIMENSIONS];
    for (String word : text.toLowerCase().split("[^a-z0-9]+")) {
      if (word.length() < 3) continue;
      v[Math.floorMod(word.hashCode(), DIMENSIONS)] += 1f;
    }
    double norm = 0;
    for (float x : v) norm += x * x;
    norm = Math.sqrt(norm);
    if (norm == 0) {
      v[0] = 1f;
      return v;
    }
    for (int i = 0; i < v.length; i++) v[i] = (float) (v[i] / norm);
    return v;
  }
}