CREATE TABLE calls (
                       id             BIGSERIAL PRIMARY KEY,
                       created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
                       model          TEXT,
                       prompt_version TEXT NOT NULL,
                       input_tokens   INT,
                       output_tokens  INT,
                       latency_ms     BIGINT NOT NULL
);