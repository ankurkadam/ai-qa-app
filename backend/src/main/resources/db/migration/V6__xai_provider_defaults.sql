-- Replace Groq with xAI (Grok) as the default; migrate existing GROQ rows.
ALTER TABLE ai_configs
    ALTER COLUMN provider SET DEFAULT 'XAI';

ALTER TABLE ai_configs
    ALTER COLUMN model SET DEFAULT 'grok-3-mini';

UPDATE ai_configs
SET provider = 'XAI',
    model    = 'grok-3-mini'
WHERE UPPER(TRIM(provider)) = 'GROQ';
