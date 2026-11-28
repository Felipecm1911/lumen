CREATE TABLE app_user (
    id                 uuid PRIMARY KEY,
    name               varchar(120) NOT NULL,
    email              varchar(254) NOT NULL UNIQUE, -- sempre normalizado (minúsculo, sem espaços)
    password_hash      varchar(100) NOT NULL,
    role               varchar(10)  NOT NULL CHECK (role IN ('STUDENT', 'TEACHER', 'ADMIN')),
    ranking_visibility varchar(10)  NOT NULL DEFAULT 'PUBLIC' CHECK (ranking_visibility IN ('PUBLIC', 'ANONYMOUS', 'HIDDEN')),
    weekly_goal        int          NOT NULL DEFAULT 3 CHECK (weekly_goal BETWEEN 1 AND 50),
    active             boolean      NOT NULL DEFAULT true,
    created_at         timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE subject (
    id          uuid PRIMARY KEY,
    owner_id    uuid         NOT NULL REFERENCES app_user (id),
    name        varchar(120) NOT NULL,
    description varchar(500) NOT NULL DEFAULT '',
    color       varchar(7)   NOT NULL DEFAULT '#6d5efc' CHECK (color ~ '^#[0-9a-fA-F]{6}$'),
    published   boolean      NOT NULL DEFAULT false,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    version     int          NOT NULL DEFAULT 0
);

CREATE TABLE module (
    id         uuid PRIMARY KEY,
    subject_id uuid         NOT NULL REFERENCES subject (id) ON DELETE CASCADE,
    title      varchar(160) NOT NULL,
    position   int          NOT NULL DEFAULT 0
);
CREATE INDEX module_subject_idx ON module (subject_id, position);

CREATE TABLE lesson (
    id         uuid PRIMARY KEY,
    module_id  uuid         NOT NULL REFERENCES module (id) ON DELETE CASCADE,
    title      varchar(160) NOT NULL,
    content    text         NOT NULL DEFAULT '',
    position   int          NOT NULL DEFAULT 0
);
CREATE INDEX lesson_module_idx ON lesson (module_id, position);

-- questões nunca são apagadas de fato (archived): o histórico de respostas continua íntegro
CREATE TABLE question (
    id          uuid PRIMARY KEY,
    lesson_id   uuid          NOT NULL REFERENCES lesson (id) ON DELETE CASCADE,
    statement   varchar(1000) NOT NULL,
    difficulty  varchar(6)    NOT NULL CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    explanation varchar(1000) NOT NULL DEFAULT '',
    archived    boolean       NOT NULL DEFAULT false,
    created_at  timestamptz   NOT NULL DEFAULT now()
);
CREATE INDEX question_lesson_idx ON question (lesson_id) WHERE NOT archived;

CREATE TABLE question_option (
    id          uuid PRIMARY KEY,
    question_id uuid         NOT NULL REFERENCES question (id) ON DELETE CASCADE,
    text        varchar(500) NOT NULL,
    correct     boolean      NOT NULL,
    position    int          NOT NULL
);
CREATE INDEX question_option_question_idx ON question_option (question_id);

-- apagar aula/módulo/disciplina com tentativas é barrado (RESTRICT): o histórico do aluno não some
CREATE TABLE quiz_attempt (
    id            uuid PRIMARY KEY,
    student_id    uuid        NOT NULL REFERENCES app_user (id),
    lesson_id     uuid        NOT NULL REFERENCES lesson (id) ON DELETE RESTRICT,
    started_at    timestamptz NOT NULL DEFAULT now(),
    submitted_at  timestamptz,
    correct_count int,
    total         int         NOT NULL,
    xp_awarded    int
);
CREATE INDEX quiz_attempt_student_idx ON quiz_attempt (student_id, submitted_at);
CREATE INDEX quiz_attempt_lesson_idx ON quiz_attempt (lesson_id);

-- linhas criadas ao abrir a tentativa (questões servidas); o envio preenche a escolha
CREATE TABLE attempt_answer (
    id               bigserial PRIMARY KEY,
    attempt_id       uuid NOT NULL REFERENCES quiz_attempt (id) ON DELETE CASCADE,
    question_id      uuid NOT NULL REFERENCES question (id),
    position         int  NOT NULL,
    chosen_option_id uuid REFERENCES question_option (id) ON DELETE SET NULL,
    correct          boolean,
    UNIQUE (attempt_id, question_id)
);
CREATE INDEX attempt_answer_question_idx ON attempt_answer (question_id);

-- livro-razão de XP: a chave única impede o mesmo prêmio duas vezes, mesmo com envios simultâneos
CREATE TABLE xp_event (
    id         bigserial PRIMARY KEY,
    student_id uuid        NOT NULL REFERENCES app_user (id),
    amount     int         NOT NULL CHECK (amount > 0),
    source     varchar(12) NOT NULL CHECK (source IN ('QUESTION', 'PERFECT', 'ACHIEVEMENT', 'CHALLENGE')),
    ref        varchar(64) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (student_id, source, ref)
);
CREATE INDEX xp_event_created_idx ON xp_event (created_at, student_id);

CREATE TABLE student_achievement (
    student_id  uuid        NOT NULL REFERENCES app_user (id),
    code        varchar(32) NOT NULL,
    unlocked_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (student_id, code)
);

CREATE TABLE login_attempt (
    id           bigserial PRIMARY KEY,
    email        varchar(254) NOT NULL,
    ip           varchar(45)  NOT NULL,
    attempted_at timestamptz  NOT NULL DEFAULT now(),
    success      boolean      NOT NULL
);
CREATE INDEX login_attempt_email_ip_idx ON login_attempt (email, ip, attempted_at);
CREATE INDEX login_attempt_email_idx ON login_attempt (email, attempted_at);

-- Spring Session JDBC (schema oficial para PostgreSQL)
CREATE TABLE spring_session (
    primary_id            char(36) NOT NULL,
    session_id            char(36) NOT NULL,
    creation_time         bigint   NOT NULL,
    last_access_time      bigint   NOT NULL,
    max_inactive_interval int      NOT NULL,
    expiry_time           bigint   NOT NULL,
    principal_name        varchar(100),
    CONSTRAINT spring_session_pk PRIMARY KEY (primary_id)
);
CREATE UNIQUE INDEX spring_session_ix1 ON spring_session (session_id);
CREATE INDEX spring_session_ix2 ON spring_session (expiry_time);
CREATE INDEX spring_session_ix3 ON spring_session (principal_name);

CREATE TABLE spring_session_attributes (
    session_primary_id char(36)     NOT NULL,
    attribute_name     varchar(200) NOT NULL,
    attribute_bytes    bytea        NOT NULL,
    CONSTRAINT spring_session_attributes_pk PRIMARY KEY (session_primary_id, attribute_name),
    CONSTRAINT spring_session_attributes_fk FOREIGN KEY (session_primary_id)
        REFERENCES spring_session (primary_id) ON DELETE CASCADE
);
