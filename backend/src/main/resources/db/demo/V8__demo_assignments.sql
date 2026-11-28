CREATE OR REPLACE FUNCTION pg_temp.k(key text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$ SELECT md5(key)::uuid $$;

-- tarefas da turma demo: uma no prazo e uma que já venceu
INSERT INTO assignment (id, class_id, lesson_id, due_on, created_by) VALUES
 (pg_temp.k('t-equacoes'), pg_temp.k('c-9a'), pg_temp.k('l-equacoes'), current_date + 5, pg_temp.k('u-prof')),
 (pg_temp.k('t-organelas'), pg_temp.k('c-9a'), pg_temp.k('l-organelas'), current_date - 1, pg_temp.k('u-prof'));
