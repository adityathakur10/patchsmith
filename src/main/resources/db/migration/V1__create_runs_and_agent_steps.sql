CREATE TABLE runs (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    issue_url  TEXT        NOT NULL,
    status     VARCHAR(20) NOT NULL,
    error      TEXT,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE agent_steps (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    run_id        BIGINT       NOT NULL REFERENCES runs (id) ON DELETE CASCADE,
    step_key      VARCHAR(100) NOT NULL,
    input         JSONB        NOT NULL,
    output        JSONB        NOT NULL,
    input_tokens  INTEGER,
    output_tokens INTEGER,
    latency_ms    BIGINT       NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    UNIQUE (run_id, step_key)
);
