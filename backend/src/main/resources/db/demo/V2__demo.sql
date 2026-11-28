-- Dados demonstrativos. Todas as contas usam a senha "demo1234".
-- Ids determinísticos via md5(chave)::uuid para as referências ficarem legíveis.

CREATE FUNCTION pg_temp.k(key text) RETURNS uuid LANGUAGE sql IMMUTABLE AS $$ SELECT md5(key)::uuid $$;

INSERT INTO app_user (id, name, email, password_hash, role, ranking_visibility, weekly_goal, created_at) VALUES
 (pg_temp.k('u-admin'), 'Ana Administradora', 'admin@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'ADMIN', 'HIDDEN', 3, now() - interval '60 days'),
 (pg_temp.k('u-prof'), 'Paulo Prado', 'professor@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'TEACHER', 'HIDDEN', 3, now() - interval '60 days'),
 (pg_temp.k('u-bia'), 'Bia Souza', 'aluno@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'STUDENT', 'PUBLIC', 5, now() - interval '30 days'),
 (pg_temp.k('u-caio'), 'Caio Lima', 'caio@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'STUDENT', 'PUBLIC', 3, now() - interval '30 days'),
 (pg_temp.k('u-duda'), 'Duda Martins', 'duda@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'STUDENT', 'ANONYMOUS', 3, now() - interval '30 days'),
 (pg_temp.k('u-enzo'), 'Enzo Rocha', 'enzo@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'STUDENT', 'PUBLIC', 3, now() - interval '30 days'),
 (pg_temp.k('u-fer'), 'Fernanda Alves', 'fernanda@lumen.test', '{bcrypt}$2a$10$lOxvOw.poaczJBy8N0Oee.wthxzZNzXM5dL/WsNjeYiSgAErLkr7m', 'STUDENT', 'HIDDEN', 3, now() - interval '30 days');

INSERT INTO subject (id, owner_id, name, description, color, published) VALUES
 (pg_temp.k('s-mat'), pg_temp.k('u-prof'), 'Matemática', 'Frações, porcentagem e equações do 1º grau para o dia a dia.', '#f59e0b', true),
 (pg_temp.k('s-bio'), pg_temp.k('u-prof'), 'Biologia', 'A célula, o corpo humano e como a vida se organiza.', '#10b981', true),
 (pg_temp.k('s-his'), pg_temp.k('u-prof'), 'História do Brasil', 'Da chegada dos portugueses à República.', '#6366f1', true),
 (pg_temp.k('s-prog'), pg_temp.k('u-prof'), 'Lógica de Programação', 'Rascunho: variáveis, condições e laços.', '#ec4899', false);

INSERT INTO module (id, subject_id, title, position) VALUES
 (pg_temp.k('m-mat1'), pg_temp.k('s-mat'), 'Números racionais', 0),
 (pg_temp.k('m-mat2'), pg_temp.k('s-mat'), 'Álgebra inicial', 1),
 (pg_temp.k('m-bio1'), pg_temp.k('s-bio'), 'Citologia', 0),
 (pg_temp.k('m-bio2'), pg_temp.k('s-bio'), 'Corpo humano', 1),
 (pg_temp.k('m-his1'), pg_temp.k('s-his'), 'Brasil Colônia', 0),
 (pg_temp.k('m-his2'), pg_temp.k('s-his'), 'Império e República', 1),
 (pg_temp.k('m-prog1'), pg_temp.k('s-prog'), 'Primeiros passos', 0);

INSERT INTO lesson (id, module_id, title, position, content) VALUES
 (pg_temp.k('l-fracoes'), pg_temp.k('m-mat1'), 'Frações', 0, $md$
## O que é uma fração

Uma fração representa **partes de um inteiro**. Em 3/4, o denominador (4) diz em quantas partes iguais o inteiro foi dividido e o numerador (3) diz quantas partes foram tomadas.

## Frações equivalentes

Multiplicar ou dividir numerador e denominador pelo mesmo número não muda o valor:

- 1/2 = 2/4 = 4/8
- 6/9 = 2/3 (dividindo por 3)

## Somando frações

Com o mesmo denominador, some os numeradores: 1/5 + 2/5 = 3/5. Com denominadores diferentes, encontre um denominador comum antes.
$md$),
 (pg_temp.k('l-porcent'), pg_temp.k('m-mat1'), 'Porcentagem', 1, $md$
## Porcentagem é fração de 100

25% significa 25/100, ou 0,25. Para calcular 25% de 80, multiplique: 0,25 × 80 = 20.

## Aumentos e descontos

- Aumento de 10%: multiplique por 1,10
- Desconto de 10%: multiplique por 0,90

Dois descontos seguidos de 10% **não** são 20%: 0,9 × 0,9 = 0,81, ou seja, 19% de desconto.
$md$),
 (pg_temp.k('l-equacoes'), pg_temp.k('m-mat2'), 'Equações do 1º grau', 0, $md$
## Encontrando o valor de x

Uma equação é uma balança em equilíbrio: o que fazemos de um lado, fazemos do outro.

- 2x + 3 = 11
- 2x = 11 − 3 = 8
- x = 8 / 2 = 4

## Confira sempre

Substitua o resultado na equação original: 2·4 + 3 = 11. ✔
$md$),
 (pg_temp.k('l-celula'), pg_temp.k('m-bio1'), 'A célula', 0, $md$
## A unidade da vida

Todo ser vivo é formado por células. Elas podem ser **procariontes** (sem núcleo organizado, como as bactérias) ou **eucariontes** (com núcleo, como as nossas).

## Partes principais

- **Membrana plasmática**: controla o que entra e sai
- **Citoplasma**: onde ficam as organelas
- **Núcleo**: guarda o material genético (DNA)
$md$),
 (pg_temp.k('l-organelas'), pg_temp.k('m-bio1'), 'Organelas', 1, $md$
## Cada organela, uma função

- **Mitocôndria**: respiração celular, produz energia (ATP)
- **Ribossomo**: produz proteínas
- **Cloroplasto**: fotossíntese (só em plantas e algas)
- **Lisossomo**: digestão dentro da célula
$md$),
 (pg_temp.k('l-digestorio'), pg_temp.k('m-bio2'), 'Sistema digestório', 0, $md$
## Do alimento à energia

A digestão começa na **boca**, com a saliva. No **estômago**, o suco gástrico quebra proteínas. A maior parte da absorção acontece no **intestino delgado**, e o **intestino grosso** absorve água.
$md$),
 (pg_temp.k('l-descobrimento'), pg_temp.k('m-his1'), 'A chegada dos portugueses', 0, $md$
## 1500

A esquadra de **Pedro Álvares Cabral** chegou ao litoral da atual Bahia em abril de 1500. A terra já era habitada por milhões de indígenas de muitos povos diferentes.

## Primeiras atividades

A primeira riqueza explorada foi o **pau-brasil**, usado para tingir tecidos de vermelho.
$md$),
 (pg_temp.k('l-ciclos'), pg_temp.k('m-his1'), 'Ciclos econômicos', 1, $md$
## Açúcar e ouro

- Séculos XVI e XVII: **cana-de-açúcar** no Nordeste, com trabalho escravizado
- Século XVIII: **ouro** em Minas Gerais, que levou a capital para o Rio de Janeiro (1763)
$md$),
 (pg_temp.k('l-independencia'), pg_temp.k('m-his2'), 'Independência e Império', 0, $md$
## 7 de setembro de 1822

**Dom Pedro I** proclamou a independência às margens do Ipiranga. O Brasil virou um império, governado depois por **Dom Pedro II** até 1889.

## Abolição

A **Lei Áurea** (1888) aboliu a escravidão — o Brasil foi o último país das Américas a fazê-lo.
$md$),
 (pg_temp.k('l-republica'), pg_temp.k('m-his2'), 'Proclamação da República', 1, $md$
## 15 de novembro de 1889

O marechal **Deodoro da Fonseca** liderou o movimento que derrubou a monarquia e se tornou o primeiro presidente.
$md$),
 (pg_temp.k('l-variaveis'), pg_temp.k('m-prog1'), 'Variáveis', 0, $md$
## Caixinhas com nome

Uma variável guarda um valor que o programa pode ler e mudar: `idade = 15`.
$md$);

-- questão com alternativas; `correct` é o índice (0-based) da alternativa certa
CREATE FUNCTION pg_temp.q(lesson text, key text, statement text, difficulty text, explanation text, opts text[], correct int, age interval DEFAULT '30 days')
RETURNS void LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO question (id, lesson_id, statement, difficulty, explanation, created_at)
    VALUES (pg_temp.k(key), pg_temp.k(lesson), statement, difficulty, explanation, now() - age);
    FOR i IN 1 .. array_length(opts, 1) LOOP
        INSERT INTO question_option (id, question_id, text, correct, position)
        VALUES (pg_temp.k(key || '-o' || i), pg_temp.k(key), opts[i], i - 1 = correct, i - 1);
    END LOOP;
END $$;

SELECT pg_temp.q('l-fracoes', 'q-fr1', 'Qual fração é equivalente a 1/2?', 'EASY', 'Multiplicando 1 e 2 por 3 obtemos 3/6.', ARRAY['2/3', '3/6', '1/4', '2/5'], 1, '30 days');
SELECT pg_temp.q('l-fracoes', 'q-fr2', 'Quanto é 1/5 + 2/5?', 'EASY', 'Mesmo denominador: some os numeradores (1 + 2 = 3).', ARRAY['3/10', '3/5', '2/5', '1/5'], 1, '29 days');
SELECT pg_temp.q('l-fracoes', 'q-fr3', 'Simplificando 6/9 chegamos a:', 'MEDIUM', 'Dividindo numerador e denominador por 3: 2/3.', ARRAY['3/4', '1/3', '2/3', '6/3'], 2, '28 days');
SELECT pg_temp.q('l-fracoes', 'q-fr4', 'Quanto é 1/2 + 1/3?', 'HARD', 'Denominador comum 6: 3/6 + 2/6 = 5/6.', ARRAY['2/5', '5/6', '1/6', '2/6'], 1, '27 days');

SELECT pg_temp.q('l-porcent', 'q-pc1', 'Quanto é 25% de 80?', 'EASY', '0,25 × 80 = 20.', ARRAY['20', '25', '40', '8'], 0, '30 days');
SELECT pg_temp.q('l-porcent', 'q-pc2', 'Um produto de R$ 200 teve 10% de aumento. Novo preço?', 'MEDIUM', '200 × 1,10 = 220.', ARRAY['R$ 210', 'R$ 220', 'R$ 202', 'R$ 180'], 1, '29 days');
SELECT pg_temp.q('l-porcent', 'q-pc3', 'Dois descontos seguidos de 10% equivalem a um desconto de:', 'HARD', '0,9 × 0,9 = 0,81 → 19% de desconto.', ARRAY['20%', '19%', '21%', '10%'], 1, '28 days');

SELECT pg_temp.q('l-equacoes', 'q-eq1', 'Resolva: x + 5 = 12', 'EASY', 'x = 12 − 5 = 7.', ARRAY['5', '7', '17', '12'], 1, '30 days');
SELECT pg_temp.q('l-equacoes', 'q-eq2', 'Resolva: 2x + 3 = 11', 'MEDIUM', '2x = 8, logo x = 4.', ARRAY['4', '7', '3', '5,5'], 0, '29 days');
SELECT pg_temp.q('l-equacoes', 'q-eq3', 'Resolva: 3(x − 2) = 9', 'HARD', 'x − 2 = 3, logo x = 5.', ARRAY['3', '5', '11/3', '1'], 1, '28 days');

SELECT pg_temp.q('l-celula', 'q-ce1', 'Qual estrutura controla o que entra e sai da célula?', 'EASY', 'A membrana plasmática tem permeabilidade seletiva.', ARRAY['Núcleo', 'Membrana plasmática', 'Ribossomo', 'Citoplasma'], 1, '30 days');
SELECT pg_temp.q('l-celula', 'q-ce2', 'Bactérias são células:', 'MEDIUM', 'Não têm núcleo organizado: são procariontes.', ARRAY['Eucariontes', 'Procariontes', 'Vegetais', 'Sem DNA'], 1, '29 days');
SELECT pg_temp.q('l-celula', 'q-ce3', 'Onde fica o material genético nas células eucariontes?', 'EASY', 'O DNA fica dentro do núcleo.', ARRAY['Na membrana', 'No núcleo', 'No lisossomo', 'Fora da célula'], 1, '28 days');

SELECT pg_temp.q('l-organelas', 'q-or1', 'Qual organela produz energia (ATP)?', 'EASY', 'A respiração celular acontece na mitocôndria.', ARRAY['Ribossomo', 'Mitocôndria', 'Lisossomo', 'Cloroplasto'], 1, '30 days');
SELECT pg_temp.q('l-organelas', 'q-or2', 'Qual organela existe em plantas mas não em animais?', 'MEDIUM', 'O cloroplasto faz fotossíntese.', ARRAY['Mitocôndria', 'Cloroplasto', 'Ribossomo', 'Núcleo'], 1, '29 days');
SELECT pg_temp.q('l-organelas', 'q-or3', 'Os ribossomos são responsáveis por:', 'HARD', 'Ribossomos traduzem o RNA em proteínas.', ARRAY['Digestão celular', 'Síntese de proteínas', 'Fotossíntese', 'Armazenar DNA'], 1, '28 days');

SELECT pg_temp.q('l-digestorio', 'q-di1', 'Onde começa a digestão?', 'EASY', 'Na boca, com a mastigação e a saliva.', ARRAY['Estômago', 'Boca', 'Intestino', 'Fígado'], 1, '30 days');
SELECT pg_temp.q('l-digestorio', 'q-di2', 'Onde ocorre a maior parte da absorção dos nutrientes?', 'MEDIUM', 'O intestino delgado tem vilosidades que aumentam a área de absorção.', ARRAY['Estômago', 'Intestino grosso', 'Intestino delgado', 'Esôfago'], 2, '29 days');

SELECT pg_temp.q('l-descobrimento', 'q-de1', 'Em que ano a esquadra de Cabral chegou ao Brasil?', 'EASY', 'Abril de 1500.', ARRAY['1492', '1500', '1822', '1530'], 1, '30 days');
SELECT pg_temp.q('l-descobrimento', 'q-de2', 'Qual foi a primeira riqueza explorada pelos portugueses?', 'MEDIUM', 'O pau-brasil, usado como corante.', ARRAY['Ouro', 'Café', 'Pau-brasil', 'Borracha'], 2, '29 days');

SELECT pg_temp.q('l-ciclos', 'q-ci1', 'O ciclo do ouro aconteceu principalmente em:', 'EASY', 'Minas Gerais, no século XVIII.', ARRAY['Bahia', 'Minas Gerais', 'Pernambuco', 'São Paulo'], 1, '30 days');
SELECT pg_temp.q('l-ciclos', 'q-ci2', 'Em que ano a capital foi transferida para o Rio de Janeiro?', 'HARD', 'Em 1763, por causa do ouro de Minas.', ARRAY['1500', '1763', '1808', '1960'], 1, '29 days');

SELECT pg_temp.q('l-independencia', 'q-in1', 'Quem proclamou a independência do Brasil?', 'EASY', 'Dom Pedro I, em 7 de setembro de 1822.', ARRAY['Dom Pedro II', 'Dom Pedro I', 'Tiradentes', 'Deodoro'], 1, '30 days');
SELECT pg_temp.q('l-independencia', 'q-in2', 'Qual lei aboliu a escravidão no Brasil?', 'MEDIUM', 'A Lei Áurea, assinada em 13 de maio de 1888.', ARRAY['Lei do Ventre Livre', 'Lei Áurea', 'Lei Eusébio de Queirós', 'Lei dos Sexagenários'], 1, '29 days');

SELECT pg_temp.q('l-republica', 'q-re1', 'Quem foi o primeiro presidente do Brasil?', 'EASY', 'Marechal Deodoro da Fonseca.', ARRAY['Floriano Peixoto', 'Deodoro da Fonseca', 'Getúlio Vargas', 'Prudente de Morais'], 1, '30 days');
SELECT pg_temp.q('l-republica', 'q-re2', 'Em que data foi proclamada a República?', 'MEDIUM', '15 de novembro de 1889.', ARRAY['7/9/1822', '13/5/1888', '15/11/1889', '21/4/1792'], 2, '29 days');

SELECT pg_temp.q('l-variaveis', 'q-va1', 'Depois de `x = 2` e `x = x + 3`, quanto vale x?', 'EASY', 'x recebe 2 + 3.', ARRAY['2', '3', '5', '23'], 2, '30 days');

-- Histórico: uma tentativa enviada há `ago` dias. `hits` diz quais questões (na ordem de criação) o aluno acertou.
-- XP segue as regras do servidor: 1ª vez que acerta cada questão + bônus de gabarito por aula.
CREATE FUNCTION pg_temp.attempt(student text, lesson text, ago int, hits boolean[]) RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    a uuid := gen_random_uuid();
    at timestamptz := now() - make_interval(days => ago, hours => 2);
    q record;
    n int := 0;
    ok int := 0;
    xp int;
BEGIN
    INSERT INTO quiz_attempt (id, student_id, lesson_id, started_at, submitted_at, total)
    VALUES (a, pg_temp.k(student), pg_temp.k(lesson), at - interval '5 minutes', at,
            (SELECT count(*) FROM question WHERE lesson_id = pg_temp.k(lesson)));
    FOR q IN SELECT * FROM question WHERE lesson_id = pg_temp.k(lesson) ORDER BY created_at LOOP
        n := n + 1;
        INSERT INTO attempt_answer (attempt_id, question_id, position, chosen_option_id, correct)
        VALUES (a, q.id, n - 1,
                (SELECT id FROM question_option WHERE question_id = q.id AND correct = hits[n] ORDER BY position LIMIT 1),
                hits[n]);
        IF hits[n] THEN
            ok := ok + 1;
            INSERT INTO xp_event (student_id, amount, source, ref, created_at)
            VALUES (pg_temp.k(student), CASE q.difficulty WHEN 'EASY' THEN 10 WHEN 'MEDIUM' THEN 20 ELSE 30 END,
                    'QUESTION', q.id::text, at)
            ON CONFLICT DO NOTHING;
        END IF;
    END LOOP;
    IF ok = n THEN
        INSERT INTO xp_event (student_id, amount, source, ref, created_at)
        VALUES (pg_temp.k(student), 20, 'PERFECT', pg_temp.k(lesson)::text, at) ON CONFLICT DO NOTHING;
    END IF;
    SELECT coalesce(sum(amount), 0) INTO xp FROM xp_event WHERE student_id = pg_temp.k(student) AND created_at = at;
    UPDATE quiz_attempt SET correct_count = ok, xp_awarded = xp WHERE id = a;
END $$;

-- Bia: estuda há vários dias seguidos, vai bem em História, tropeça em porcentagem
SELECT pg_temp.attempt('u-bia', 'l-fracoes', 12, ARRAY[true, true, false, false]);
SELECT pg_temp.attempt('u-bia', 'l-fracoes', 11, ARRAY[true, true, true, false]);
SELECT pg_temp.attempt('u-bia', 'l-porcent', 9, ARRAY[true, false, false]);
SELECT pg_temp.attempt('u-bia', 'l-celula', 8, ARRAY[true, true, true]);
SELECT pg_temp.attempt('u-bia', 'l-organelas', 6, ARRAY[true, false, false]);
SELECT pg_temp.attempt('u-bia', 'l-descobrimento', 5, ARRAY[true, true]);
SELECT pg_temp.attempt('u-bia', 'l-ciclos', 4, ARRAY[true, false]);
SELECT pg_temp.attempt('u-bia', 'l-porcent', 3, ARRAY[true, true, false]);
SELECT pg_temp.attempt('u-bia', 'l-independencia', 2, ARRAY[true, true]);
SELECT pg_temp.attempt('u-bia', 'l-ciclos', 1, ARRAY[true, true]);

SELECT pg_temp.attempt('u-caio', 'l-fracoes', 6, ARRAY[true, true, true, true]);
SELECT pg_temp.attempt('u-caio', 'l-porcent', 5, ARRAY[true, true, true]);
SELECT pg_temp.attempt('u-caio', 'l-equacoes', 2, ARRAY[true, true, false]);
SELECT pg_temp.attempt('u-caio', 'l-celula', 1, ARRAY[true, false, true]);

SELECT pg_temp.attempt('u-duda', 'l-celula', 3, ARRAY[true, true, true]);
SELECT pg_temp.attempt('u-duda', 'l-organelas', 2, ARRAY[true, true, true]);
SELECT pg_temp.attempt('u-duda', 'l-digestorio', 1, ARRAY[true, true]);

SELECT pg_temp.attempt('u-enzo', 'l-descobrimento', 4, ARRAY[false, true]);
SELECT pg_temp.attempt('u-enzo', 'l-republica', 1, ARRAY[true, false]);

SELECT pg_temp.attempt('u-fer', 'l-fracoes', 2, ARRAY[true, true, true, true]);
SELECT pg_temp.attempt('u-fer', 'l-equacoes', 1, ARRAY[true, true, true]);

-- conquistas que o histórico acima já garante (as demais o servidor libera no próximo envio)
INSERT INTO student_achievement (student_id, code, unlocked_at)
SELECT student_id, 'FIRST_QUIZ', min(submitted_at) FROM quiz_attempt GROUP BY student_id;
INSERT INTO student_achievement (student_id, code, unlocked_at)
SELECT student_id, 'PERFECT_SCORE', min(submitted_at) FROM quiz_attempt WHERE correct_count = total GROUP BY student_id;
INSERT INTO student_achievement (student_id, code, unlocked_at)
SELECT student_id, 'QUIZZES_10', max(submitted_at) FROM quiz_attempt GROUP BY student_id HAVING count(*) >= 10;
INSERT INTO xp_event (student_id, amount, source, ref, created_at)
SELECT student_id, 25, 'ACHIEVEMENT', code, unlocked_at FROM student_achievement;
