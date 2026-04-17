ALTER TABLE chat_sessions
    ADD COLUMN file_id UUID REFERENCES uploaded_files (id) ON DELETE SET NULL;

ALTER TABLE chat_sessions
    DROP COLUMN IF EXISTS updated_at;

ALTER TABLE chat_messages
    RENAME COLUMN message_role TO chat_role;

ALTER TABLE chat_messages
    ADD COLUMN msg_timestamps JSONB;
