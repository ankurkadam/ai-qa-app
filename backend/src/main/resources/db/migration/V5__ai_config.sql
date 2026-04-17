CREATE TABLE ai_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider VARCHAR(50) NOT NULL DEFAULT 'GROQ',
    model VARCHAR(100) NOT NULL DEFAULT 'llama3-8b-8192',
    api_key VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_ai_configs_user_id UNIQUE (user_id)
);

CREATE INDEX idx_ai_configs_user_id ON ai_configs (user_id);
