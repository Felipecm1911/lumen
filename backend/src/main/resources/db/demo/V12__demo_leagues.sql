CREATE OR REPLACE FUNCTION pg_temp.k(key text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$ SELECT md5(key)::uuid $$;

-- ligas da semana atual (segunda-feira no fuso da escola), para a tela já mostrar a disputa
INSERT INTO league_membership (student_id, week_start, tier)
SELECT pg_temp.k(k), date_trunc('week', now() AT TIME ZONE 'America/Sao_Paulo')::date, t
FROM (VALUES ('u-bia', 'OURO'), ('u-duda', 'OURO'), ('u-fer', 'OURO'), ('u-caio', 'PRATA'), ('u-enzo', 'PRATA')) AS v(k, t)
ON CONFLICT DO NOTHING;
