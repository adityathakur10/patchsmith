-- One row for each file content already parsed, so it is not parsed again.
CREATE TABLE code_files (
    hash TEXT PRIMARY KEY
);

-- One row for each method found in that content.
CREATE TABLE code_chunks (
    id          BIGINT  GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    file_hash   TEXT    NOT NULL REFERENCES code_files (hash) ON DELETE CASCADE,
    class_name  TEXT    NOT NULL,
    method_name TEXT    NOT NULL,
    start_line  INTEGER NOT NULL,
    end_line    INTEGER NOT NULL,
    search_text TEXT    NOT NULL
);

CREATE INDEX code_chunks_file_hash ON code_chunks (file_hash);
