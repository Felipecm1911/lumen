-- limite genérico de tentativas (cadastro por IP, código de turma, sugestões da IA)
CREATE TABLE rate_event (
    id  bigserial PRIMARY KEY,
    key varchar(200) NOT NULL,
    at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX rate_event_key_idx ON rate_event (key, at);

-- quem mudou o quê na administração (perfil e acesso das contas)
CREATE TABLE audit_log (
    id        bigserial PRIMARY KEY,
    actor_id  uuid         NOT NULL REFERENCES app_user (id),
    action    varchar(40)  NOT NULL,
    target_id uuid REFERENCES app_user (id),
    details   varchar(500) NOT NULL DEFAULT '',
    at        timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX audit_log_at_idx ON audit_log (at DESC);

-- tarefas: o professor passa uma aula para a turma com prazo
CREATE TABLE assignment (
    id         uuid PRIMARY KEY,
    class_id   uuid        NOT NULL REFERENCES class_group (id) ON DELETE CASCADE,
    lesson_id  uuid        NOT NULL REFERENCES lesson (id) ON DELETE CASCADE,
    due_on     date        NOT NULL,
    created_by uuid        NOT NULL REFERENCES app_user (id),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (class_id, lesson_id)
);
