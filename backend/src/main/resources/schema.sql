-- Create Users Table
CREATE TABLE IF NOT EXISTS users (
    sub VARCHAR(255) PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
    last_login_at TIMESTAMP WITH TIME ZONE
);

-- Create Vocabulary Items Table
CREATE TABLE IF NOT EXISTS vocab_items (
    id UUID PRIMARY KEY,
    user_sub VARCHAR(255) NOT NULL REFERENCES users(sub),
    
    word VARCHAR(255) NOT NULL,
    normalized_word VARCHAR(255) NOT NULL,
    source_lang VARCHAR(10) NOT NULL DEFAULT 'en',
    target_lang VARCHAR(10) NOT NULL DEFAULT 'zh',
    translation TEXT,
    definition TEXT,
    context_sentence TEXT,
    
    url TEXT,
    page_title TEXT,
    
    added_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE,
    times_seen INT DEFAULT 1,
    is_deleted BOOLEAN DEFAULT FALSE,
    
    UNIQUE(user_sub, normalized_word, source_lang, target_lang)
);

-- Note: ElementCollection for tags will create a separate table automatically by Hibernate if not defined here.
-- But DDL-auto is usually safer if we let Hibernate handle it or we define it explicitly.
-- Given strict schema request, let's add it.

CREATE TABLE IF NOT EXISTS vocab_tags (
    vocab_id UUID NOT NULL REFERENCES vocab_items(id),
    tag VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_vocab_sync ON vocab_items(user_sub, updated_at);
