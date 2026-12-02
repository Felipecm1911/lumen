-- liga de cada aluno em cada semana (semana = segunda-feira no fuso da escola). Calculada ao abrir a semana
-- a partir da semana anterior; quem chega no meio da semana entra no Bronze.
CREATE TABLE league_membership (
    student_id uuid        NOT NULL REFERENCES app_user (id),
    week_start date        NOT NULL,
    tier       varchar(10) NOT NULL CHECK (tier IN ('BRONZE', 'PRATA', 'OURO', 'DIAMANTE')),
    PRIMARY KEY (student_id, week_start)
);
CREATE INDEX league_membership_week_idx ON league_membership (week_start, tier);
