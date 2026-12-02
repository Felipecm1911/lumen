-- duelo: dois colegas de turma fazem o quiz da mesma aula; vale a 1ª tentativa de cada um depois do desafio
CREATE TABLE duel (
    id                   uuid PRIMARY KEY,
    lesson_id            uuid        NOT NULL REFERENCES lesson (id) ON DELETE CASCADE,
    challenger_id        uuid        NOT NULL REFERENCES app_user (id),
    opponent_id          uuid        NOT NULL REFERENCES app_user (id),
    challenger_attempt   uuid REFERENCES quiz_attempt (id) ON DELETE SET NULL,
    opponent_attempt     uuid REFERENCES quiz_attempt (id) ON DELETE SET NULL,
    created_at           timestamptz NOT NULL DEFAULT now(),
    expires_at           timestamptz NOT NULL,
    CHECK (challenger_id <> opponent_id)
);
CREATE INDEX duel_challenger_idx ON duel (challenger_id);
CREATE INDEX duel_opponent_idx ON duel (opponent_id);

-- imagens das aulas (guardadas no próprio banco: um backup leva tudo junto)
CREATE TABLE file_blob (
    id           uuid PRIMARY KEY,
    owner_id     uuid         NOT NULL REFERENCES app_user (id),
    content_type varchar(40)  NOT NULL,
    size_bytes   int          NOT NULL,
    data         bytea        NOT NULL,
    created_at   timestamptz  NOT NULL DEFAULT now()
);
