package br.com.lumen.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import br.com.lumen.IntegrationTest;
import br.com.lumen.quiz.service.QuizService;

class ContentIT extends IntegrationTest {

    @Autowired
    QuizService quizzes;

    private static final String SUBJECT = "{\"name\":\"Física\",\"description\":\"\",\"color\":\"#00aa00\",\"published\":true}";

    @Test
    void alunoNaoCriaConteudo() throws Exception {
        send(post("/api/subjects"), student(), SUBJECT).andExpect(status().isForbidden());
    }

    @Test
    void professorEditaSoAsProprias() throws Exception {
        Cookie owner = userWithRole("TEACHER");
        Lesson l = lesson(owner, true, "EASY");
        Cookie other = userWithRole("TEACHER");
        send(put("/api/subjects/" + l.subjectId()), other, SUBJECT).andExpect(status().isForbidden());
        mvc.perform(get("/api/lessons/" + l.lessonId() + "/questions").cookie(other)).andExpect(status().isForbidden());
        send(post("/api/lessons/" + l.lessonId() + "/questions"), other, """
                {"statement":"x","difficulty":"EASY","options":[{"text":"a","correct":true},{"text":"b","correct":false}]}
                """).andExpect(status().isForbidden());
        // admin edita qualquer uma
        send(put("/api/subjects/" + l.subjectId()), userWithRole("ADMIN"), SUBJECT).andExpect(status().isOk());
        // o dono vê o gabarito
        mvc.perform(get("/api/lessons/" + l.lessonId() + "/questions").cookie(owner))
                .andExpect(jsonPath("$[0].options[1].correct").value(true));
    }

    @Test
    void rascunhoSoParaDonoEAdmin() throws Exception {
        Cookie owner = userWithRole("TEACHER");
        Lesson l = lesson(owner, false, "EASY");
        mvc.perform(get("/api/subjects/" + l.subjectId()).cookie(student())).andExpect(status().isNotFound());
        mvc.perform(get("/api/lessons/" + l.lessonId()).cookie(userWithRole("TEACHER"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/subjects/" + l.subjectId()).cookie(owner))
                .andExpect(jsonPath("$.canEdit").value(true))
                .andExpect(jsonPath("$.modules[0].lessons[0].questionCount").value(1));
        mvc.perform(get("/api/subjects/" + l.subjectId()).cookie(userWithRole("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void validaQuestao() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true);
        Cookie t = userWithRole("ADMIN");
        String url = "/api/lessons/" + l.lessonId() + "/questions";
        // duas corretas
        send(post(url), t, """
                {"statement":"x","difficulty":"EASY","options":[{"text":"a","correct":true},{"text":"b","correct":true}]}
                """).andExpect(status().isBadRequest());
        // uma alternativa só: vale para lacuna, não para múltipla escolha
        send(post(url), t, """
                {"statement":"x","difficulty":"EASY","options":[{"text":"a","correct":true}]}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").value("Use de 2 a 6 alternativas."));
        send(post(url), t, """
                {"statement":"x","difficulty":"EASY","kind":"TEXT","options":[]}
                """).andExpect(status().isBadRequest());
        // sem enunciado
        send(post(url), t, """
                {"statement":"","difficulty":"EASY","options":[{"text":"a","correct":true},{"text":"b","correct":false}]}
                """).andExpect(status().isBadRequest());
        send(post("/api/subjects"), t, "{\"name\":\"X\",\"color\":\"vermelho\",\"published\":true}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void questaoArquivadaSaiDoQuiz() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY", "EASY");
        String q = l.correct().keySet().iterator().next();
        send(delete("/api/questions/" + q), teacher, "").andExpect(status().isNoContent());
        send(post("/api/lessons/" + l.lessonId() + "/attempts"), student(), "")
                .andExpect(jsonPath("$.questions.length()").value(1));
    }

    @Test
    void naoApagaAulaComHistoricoDeAlunos() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        send(post("/api/lessons/" + l.lessonId() + "/attempts"), student(), "").andExpect(status().isCreated());
        send(delete("/api/lessons/" + l.lessonId()), teacher, "").andExpect(status().isConflict());
        send(delete("/api/subjects/" + l.subjectId()), teacher, "").andExpect(status().isConflict());

        Lesson fresh = lesson(teacher, true, "EASY");
        send(delete("/api/subjects/" + fresh.subjectId()), teacher, "").andExpect(status().isNoContent());
        mvc.perform(get("/api/subjects/" + fresh.subjectId()).cookie(teacher)).andExpect(status().isNotFound());
    }

    @Test
    void quizAbandonadoEhLimpoELiberaApagarAAula() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        send(post("/api/lessons/" + l.lessonId() + "/attempts"), student(), "").andExpect(status().isCreated());
        jdbc.update("update quiz_attempt set started_at = now() - interval '2 days' where lesson_id = ?::uuid", l.lessonId());

        quizzes.purgeAbandoned();

        send(delete("/api/lessons/" + l.lessonId()), teacher, "").andExpect(status().isNoContent());
    }

    @Test
    void corrigirTextoDaAlternativaPreservaAEscolhaDoAluno() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        String q = l.correct().keySet().iterator().next();
        String before = l.correct().get(q);
        Cookie s = student();
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        // só o texto muda: as alternativas mantêm o id
        send(put("/api/questions/" + q), teacher, """
                {"statement":"Quanto é 1 + 1?","difficulty":"EASY","explanation":"Soma.",
                 "options":[{"text":"um","correct":false},{"text":"dois","correct":true},{"text":"três","correct":false}]}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.options[1].id").value(before))
                .andExpect(jsonPath("$.options[1].text").value("dois"));
        // a revisão guarda o texto que o aluno viu
        mvc.perform(get("/api/attempts/" + attempt).cookie(s))
                .andExpect(jsonPath("$.feedback[0].chosenOptionId").value(l.wrong().get(q)))
                .andExpect(jsonPath("$.feedback[0].chosenText").value("1"));

        // outra alternativa correta: recria, para a escolha antiga não virar "acerto"
        send(put("/api/questions/" + q), teacher, """
                {"statement":"Quanto é 1 + 1?","difficulty":"EASY","explanation":"Soma.",
                 "options":[{"text":"dois","correct":true},{"text":"um","correct":false},{"text":"três","correct":false}]}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.options[1].id").value(org.hamcrest.Matchers.not(before)));
    }

    @Test
    void progressoDoAlunoNaDisciplina() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie s = student();
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk());
        mvc.perform(get("/api/subjects/" + l.subjectId()).cookie(s))
                .andExpect(jsonPath("$.canEdit").value(false))
                .andExpect(jsonPath("$.modules[0].lessons[0].bestPercent").value(100));
        mvc.perform(get("/api/subjects").cookie(s))
                .andExpect(jsonPath("$[?(@.id == '%s')].completedLessons".formatted(l.subjectId())).value(1));
    }
}
