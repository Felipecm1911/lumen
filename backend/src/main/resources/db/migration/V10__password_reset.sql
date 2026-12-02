-- recuperação de senha: guardamos só o hash do token (quem lê o banco não consegue redefinir a senha de ninguém)
CREATE TABLE password_reset (
    id         bigserial PRIMARY KEY,
    user_id    uuid        NOT NULL REFERENCES app_user (id),
    token_hash char(64)    NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX password_reset_user_idx ON password_reset (user_id);
