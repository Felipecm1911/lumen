-- revisão espaçada: uma linha por questão que o aluno ainda precisa rever
CREATE TABLE review_item (
    student_id  uuid NOT NULL REFERENCES app_user (id),
    question_id uuid NOT NULL REFERENCES question (id) ON DELETE CASCADE,
    stage       int  NOT NULL CHECK (stage >= 0),
    due_on      date NOT NULL,
    PRIMARY KEY (student_id, question_id)
);
CREATE INDEX review_item_due_idx ON review_item (student_id, due_on);

-- quiz de revisão não pertence a uma aula
ALTER TABLE quiz_attempt ALTER COLUMN lesson_id DROP NOT NULL;

-- +XP uma vez por dia ao completar a revisão
ALTER TABLE xp_event DROP CONSTRAINT xp_event_source_check;
ALTER TABLE xp_event ADD CONSTRAINT xp_event_source_check
    CHECK (source IN ('QUESTION', 'PERFECT', 'ACHIEVEMENT', 'CHALLENGE', 'REVIEW'));

-- turmas: o professor cria e divulga o código; o aluno entra com ele
CREATE TABLE class_group (
    id         uuid PRIMARY KEY,
    teacher_id uuid         NOT NULL REFERENCES app_user (id),
    name       varchar(120) NOT NULL,
    code       varchar(8)   NOT NULL UNIQUE,
    created_at timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX class_group_teacher_idx ON class_group (teacher_id);

CREATE TABLE class_member (
    class_id   uuid        NOT NULL REFERENCES class_group (id) ON DELETE CASCADE,
    student_id uuid        NOT NULL REFERENCES app_user (id),
    joined_at  timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (class_id, student_id)
);
CREATE INDEX class_member_student_idx ON class_member (student_id);
