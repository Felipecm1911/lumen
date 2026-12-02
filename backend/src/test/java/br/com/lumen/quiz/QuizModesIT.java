package br.com.lumen.quiz;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

/** Modo treino, dica que custa metade do XP e questão de lacuna. */
class QuizModesIT extends IntegrationTest {

    @Test
    void treinoCorrigeMasNaoPagaNadaENaoContaConquista() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "HARD");
        Cookie s = student();
        String practice = read(send(post("/api/lessons/" + l.lessonId() + "/attempts?practice=true"), s, "")
                .andExpect(jsonPath("$.practice").value(true)), "$.attemptId");
        send(post("/api/attempts/" + practice + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(1))
                .andExpect(jsonPath("$.xpQuestions").value(0))
                .andExpect(jsonPath("$.xpPerfectBonus").value(0))
                .andExpect(jsonPath("$.achievements.length()").value(0))
                .andExpect(jsonPath("$.practice").value(true));
        mvc.perform(get("/api/me/progress").cookie(s))
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.streak").value(0))
                .andExpect(jsonPath("$.quizzesThisWeek").value(0));
        mvc.perform(get("/api/attempts").cookie(s)).andExpect(jsonPath("$[0].practice").value(true));

        // valendo: o 1º acerto ainda paga tudo (o treino não "gastou" a questão)
        String real = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + real + "/submit"), s, answersJson(l.correct())).andExpect(jsonPath("$.xpQuestions").value(30));
    }

    @Test
    void dicaRevelaOTextoEFazAQuestaoValerMetade() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true);
        String q = read(send(post("/api/lessons/" + l.lessonId() + "/questions"), teacher, """
                {"statement":"Capital do Brasil?","difficulty":"HARD","hint":"Foi construída nos anos 1950.",
                 "options":[{"text":"Rio","correct":false},{"text":"Brasília","correct":true}]}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.hint").value("Foi construída nos anos 1950.")), "$.id");
        Cookie s = student();
        var start = send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, "")
                .andExpect(jsonPath("$.questions[0].hasHint").value(true))
                .andExpect(jsonPath("$.questions[0].hint").doesNotExist());
        String attempt = read(start, "$.attemptId");
        String right = read(start, "$.questions[0].options[?(@.text == 'Brasília')].id").replaceAll("[\\[\\]\"]", "");

        send(post("/api/attempts/" + attempt + "/questions/" + q + "/hint"), s, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.hint").value("Foi construída nos anos 1950."));
        send(post("/api/attempts/" + attempt + "/submit"), s, "{\"answers\":{\"%s\":\"%s\"}}".formatted(q, right))
                .andExpect(jsonPath("$.xpQuestions").value(15))
                .andExpect(jsonPath("$.feedback[0].hintUsed").value(true));
        // depois do envio a dica não abre mais
        send(post("/api/attempts/" + attempt + "/questions/" + q + "/hint"), s, "").andExpect(status().isConflict());
    }

    @Test
    void lacunaAceitaVariacoesEMostraAsRespostasDepois() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true);
        String q = read(send(post("/api/lessons/" + l.lessonId() + "/questions"), teacher, """
                {"statement":"Quem chegou ao Brasil em 1500? Pedro Álvares ____","difficulty":"MEDIUM","kind":"TEXT",
                 "options":[{"text":"Cabral","correct":false}]}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.options[0].correct").value(true)), "$.id");
        Cookie s = student();
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, "")
                .andExpect(jsonPath("$.questions[0].kind").value("TEXT"))
                .andExpect(jsonPath("$.questions[0].options.length()").value(0)), "$.attemptId");

        // alternativa de múltipla escolha numa lacuna: o conjunto de respostas não bate
        send(post("/api/attempts/" + attempt + "/submit"), s, "{\"answers\":{}}").andExpect(status().isBadRequest());
        send(post("/api/attempts/" + attempt + "/submit"), s, "{\"answers\":{},\"texts\":{\"%s\":\"  CABRAL. \"}}".formatted(q))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(1))
                .andExpect(jsonPath("$.feedback[0].chosenText").value("CABRAL."))
                .andExpect(jsonPath("$.feedback[0].options[0].text").value("Cabral"));

        String wrong = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + wrong + "/submit"), s, "{\"answers\":{},\"texts\":{\"%s\":\"Colombo\"}}".formatted(q))
                .andExpect(jsonPath("$.correct").value(0));
    }
}
