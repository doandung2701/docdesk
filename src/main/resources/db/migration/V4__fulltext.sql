-- Keyword search next to vector search. Postgres fills the column for old and new rows.
ALTER TABLE vector_store
    ADD COLUMN content_tsv tsvector
        GENERATED ALWAYS AS (to_tsvector('english', coalesce(content, ''))) STORED;
CREATE INDEX vector_store_content_tsv_idx ON vector_store USING GIN (content_tsv);