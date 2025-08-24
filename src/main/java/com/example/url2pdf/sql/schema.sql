CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE TABLE IF NOT EXISTS users (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  external_id TEXT UNIQUE NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS requests (
  id UUID PRIMARY KEY,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

DO $$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'item_state') THEN
    CREATE TYPE item_state AS ENUM ('PENDING','ASSIGNED','PROCESSING','COMPLETED','FAILED','EXPIRED');
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS request_items (
  id UUID PRIMARY KEY,
  request_id UUID NOT NULL REFERENCES requests(id) ON DELETE CASCADE,
  url TEXT NOT NULL,
  state item_state NOT NULL DEFAULT 'PENDING',
  attempts INT NOT NULL DEFAULT 0,
  assigned_node_id TEXT,
  assigned_at TIMESTAMPTZ,
  lease_until TIMESTAMPTZ,
  processing_started_at TIMESTAMPTZ,
  completed_at TIMESTAMPTZ,
  output_path TEXT,
  output_filename TEXT,
  last_error TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_items_state ON request_items(state);
CREATE INDEX IF NOT EXISTS idx_items_request ON request_items(request_id);
CREATE INDEX IF NOT EXISTS idx_items_lease ON request_items(lease_until);

CREATE TABLE IF NOT EXISTS nodes (
  node_id TEXT PRIMARY KEY,
  capacity INT NOT NULL,
  last_seen TIMESTAMPTZ NOT NULL DEFAULT now(),
  active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Optional: view for request progress
CREATE OR REPLACE VIEW request_progress AS
SELECT r.id as request_id,
       count(*) FILTER (WHERE i.state='COMPLETED') as done,
       count(*) FILTER (WHERE i.state in ('PENDING','ASSIGNED','PROCESSING','FAILED','EXPIRED')) as remaining,
       count(*) as total
FROM requests r
JOIN request_items i ON i.request_id = r.id
GROUP BY r.id;

CREATE TABLE IF NOT EXISTS files (
  id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  request_id UUID NOT NULL REFERENCES requests(id) ON DELETE CASCADE,
  item_id UUID NOT NULL REFERENCES request_items(id) ON DELETE CASCADE,
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  original_filename TEXT,
  stored_path TEXT NOT NULL,
  stored_filename TEXT NOT NULL,
  size BIGINT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_files_user ON files(user_id);
CREATE INDEX IF NOT EXISTS idx_files_request ON files(request_id);
