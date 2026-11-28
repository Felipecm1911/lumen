-- texto da alternativa no momento do envio: a revisão mostra o que o aluno viu, mesmo que o professor edite depois
ALTER TABLE attempt_answer ADD COLUMN chosen_text varchar(500);
