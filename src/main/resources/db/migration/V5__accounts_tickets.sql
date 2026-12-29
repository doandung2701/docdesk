-- Demo accounts for the agent's tools. In a real app this data lives in your account service.
CREATE TABLE accounts (
    user_id      TEXT PRIMARY KEY,
    email        TEXT NOT NULL,
    plan         TEXT NOT NULL,
    devices_used INT  NOT NULL DEFAULT 0,
    renews_on    DATE
);

CREATE TABLE tickets (
    id         BIGSERIAL PRIMARY KEY,
    user_id    TEXT        NOT NULL REFERENCES accounts (user_id),
    category   TEXT        NOT NULL,
    summary    TEXT        NOT NULL,
    status     TEXT        NOT NULL DEFAULT 'DRAFT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO accounts (user_id, email, plan, devices_used, renews_on) VALUES
    ('u-100', 'ana@example.com', 'FREE', 2, NULL),
    ('u-200', 'ben@example.com', 'PRO', 4, DATE '2027-03-01');