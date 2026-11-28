CREATE OR REPLACE FUNCTION pg_temp.k(key text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$ SELECT md5(key)::uuid $$;

-- revisão: o que cada aluno demo errou e não acertou depois já está vencido hoje
INSERT INTO review_item (student_id, question_id, stage, due_on)
SELECT DISTINCT a.student_id, x.question_id, 0, current_date
FROM attempt_answer x JOIN quiz_attempt a ON a.id = x.attempt_id
WHERE x.correct = false
  AND NOT EXISTS (SELECT 1 FROM attempt_answer y JOIN quiz_attempt b ON b.id = y.attempt_id
                  WHERE b.student_id = a.student_id AND y.question_id = x.question_id AND y.correct
                    AND b.submitted_at > a.submitted_at);

-- uma turma do professor demo (Enzo fica de fora, para o ranking da turma diferir do geral)
INSERT INTO class_group (id, teacher_id, name, code) VALUES
 (pg_temp.k('c-9a'), pg_temp.k('u-prof'), '9º ano A', 'LUMEN9');
INSERT INTO class_member (class_id, student_id) VALUES
 (pg_temp.k('c-9a'), pg_temp.k('u-bia')),
 (pg_temp.k('c-9a'), pg_temp.k('u-caio')),
 (pg_temp.k('c-9a'), pg_temp.k('u-duda')),
 (pg_temp.k('c-9a'), pg_temp.k('u-fer'));
