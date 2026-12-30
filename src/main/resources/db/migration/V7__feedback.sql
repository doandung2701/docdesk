-- Thumbs up or down from users, the cheapest eval data you will ever get.
CREATE TABLE feedback (
                          id              BIGSERIAL PRIMARY KEY,
                          conversation_id TEXT        NOT NULL,
                          question        TEXT        NOT NULL,
                          answer          TEXT        NOT NULL,
                          rating          SMALLINT    NOT NULL CHECK (rating IN (-1, 1)),
                          comment         TEXT,
                          created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);