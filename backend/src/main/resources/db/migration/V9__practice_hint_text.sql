-- modo treino: a tentativa não vale XP, conquista, desafio nem sequência
ALTER TABLE quiz_attempt ADD COLUMN practice boolean NOT NULL DEFAULT false;

-- tipo de questão: CHOICE (múltipla escolha) ou TEXT (completar a lacuna; as "alternativas" são as respostas aceitas)
ALTER TABLE question ADD COLUMN kind varchar(6) NOT NULL DEFAULT 'CHOICE' CHECK (kind IN ('CHOICE', 'TEXT'));

-- dica opcional escrita pelo professor; usar a dica faz a questão valer metade do XP
ALTER TABLE question ADD COLUMN hint varchar(300) NOT NULL DEFAULT '';
ALTER TABLE attempt_answer ADD COLUMN hint_used boolean NOT NULL DEFAULT false;
