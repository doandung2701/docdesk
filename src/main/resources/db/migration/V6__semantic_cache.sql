-- Answers keyed by the meaning of the question, not its exact words.
CREATE TABLE semantic_cache (
                                id          BIGSERIAL PRIMARY KEY,
                                question    TEXT        NOT NULL,
                                answer_json TEXT        NOT NULL,
                                embedding   vector(768) NOT NULL,
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX semantic_cache_embedding_idx ON semantic_cache USING hnsw (embedding vector_cosine_ops);