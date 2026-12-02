-- Per-task accent strictness flag for typed answers (W9 / F1).
ALTER TABLE task
    ADD COLUMN is_strict boolean NOT NULL DEFAULT false;
