package br.com.lumen.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class QuizIT extends IntegrationTest {

    private String start(Cookie student, String lessonId) throws Exception {
        return read(send(post("/api/lessons/" + lessonId + "/attempts"), student, "")
                .andExpect(status().isCreated()), "$.attemptId");
    }

    private long xp(Cookie student) throws Exception {
        return Long.parseLong(read(mvc.perform(get("/api/me/progress").cookie(student)), "$.xp"));
    }

    @Test
    void tentativaNaoEntregaGabarito() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "HARD");
        String body = send(post("/api/lessons/" + l.lessonId() + "/attempts"), student(), "")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("correct").doesNotContain("explanation").doesNotContain("Soma.");
    }

    @Test
    void corrigeNoServidorEPontuaPorDificuldadeComBonusDeGabarito() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "MEDIUM", "HARD");
        Cookie s = student();
        String attempt = start(s, l.lessonId());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(3))
                .andExpect(jsonPath("$.percent").value(100))
                .andExpect(jsonPath("$.passed").value(true))
                .andExpect(jsonPath("$.xpQuestions").value(60))
                .andExpect(jsonPath("$.xpPerfectBonus").value(20))
                // Primeiro passo + Gabaritou, 25 cada
                .andExpect(jsonPath("$.xpRewards").value(50))
                .andExpect(jsonPath("$.achievements.length()").value(2))
                .andExpect(jsonPath("$.levelBefore").value(1))
                .andExpect(jsonPath("$.levelAfter").value(2))
                .andExpect(jsonPath("$.totalXp").value(130))
                .andExpect(jsonPath("$.feedback[0].explanation").value("Soma."));
        assertThat(xp(s)).isEqualTo(130);
    }

    @Test
    void refazerNaoPagaDeNovoQuestaoJaAcertada() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "MEDIUM");
        Cookie s = student();
        Map<String, String> half = new HashMap<>(l.wrong());
        String easy = l.correct().keySet().iterator().next();
        half.put(easy, l.correct().get(easy));

        send(post("/api/attempts/" + start(s, l.lessonId()) + "/submit"), s, answersJson(half))
                .andExpect(jsonPath("$.correct").value(1))
                .andExpect(jsonPath("$.xpQuestions").value(10))
                .andExpect(jsonPath("$.feedback[?(@.correct == false)].correctOptionId").isNotEmpty());

        // acerta tudo: só a questão média é nova, mais o bônus de gabarito
        send(post("/api/attempts/" + start(s, l.lessonId()) + "/submit"), s, answersJson(l.correct()))
                .andExpect(jsonPath("$.xpQuestions").value(20))
                .andExpect(jsonPath("$.xpPerfectBonus").value(20));

        // de novo 100%: nada novo
        send(post("/api/attempts/" + start(s, l.lessonId()) + "/submit"), s, answersJson(l.correct()))
                .andExpect(jsonPath("$.xpQuestions").value(0))
                .andExpect(jsonPath("$.xpPerfectBonus").value(0));
    }

    @Test
    void envioUnicoMesmoEmParalelo() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "HARD");
        Cookie s = student();
        String attempt = start(s, l.lessonId());
        String body = answersJson(l.correct());
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            calls.add(() -> send(post("/api/attempts/" + attempt + "/submit"), s, body)
                    .andReturn().getResponse().getStatus());
        }
        List<Integer> statuses = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(5)) {
            for (var f : pool.invokeAll(calls)) statuses.add(f.get());
        }
        assertThat(statuses).containsOnlyOnce(200).containsOnly(200, 409);
        // 30 da questão + 20 bônus + 50 de conquistas
        assertThat(xp(s)).isEqualTo(100);
    }

    @Test
    void tentativasSimultaneasNaoDuplicamXp() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "HARD");
        Cookie s = student();
        List<String> attempts = List.of(start(s, l.lessonId()), start(s, l.lessonId()), start(s, l.lessonId()));
        List<Callable<Integer>> calls = new ArrayList<>();
        for (String a : attempts) {
            calls.add(() -> send(post("/api/attempts/" + a + "/submit"), s, answersJson(l.correct()))
                    .andReturn().getResponse().getStatus());
        }
        try (var pool = Executors.newFixedThreadPool(3)) {
            for (var f : pool.invokeAll(calls)) assertThat(f.get()).isEqualTo(200);
        }
        assertThat(xp(s)).isEqualTo(100);
    }

    @Test
    void rejeitaEnviosManipulados() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "EASY");
        Lesson other = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie s = student();
        String attempt = start(s, l.lessonId());

        // faltando questão
        Map<String, String> partial = new HashMap<>();
        var first = l.correct().entrySet().iterator().next();
        partial.put(first.getKey(), first.getValue());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(partial)).andExpect(status().isBadRequest());

        // questão de outra aula no lugar
        Map<String, String> foreign = new HashMap<>(partial);
        foreign.putAll(other.correct());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(foreign)).andExpect(status().isBadRequest());

        // alternativa de outra questão
        Map<String, String> swapped = new HashMap<>(l.correct());
        swapped.put(first.getKey(), other.correct().values().iterator().next());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(swapped)).andExpect(status().isConflict());

        // tentativa de outro aluno
        send(post("/api/attempts/" + attempt + "/submit"), student(), answersJson(l.correct()))
                .andExpect(status().isNotFound());

        // campo "xp" inventado é ignorado: o servidor só usa as escolhas
        send(post("/api/attempts/" + attempt + "/submit"), s,
                answersJson(l.correct()).replaceFirst("\\{", "{\"xp\":99999,"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpQuestions").value(20));

        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct())).andExpect(status().isConflict());
        assertThat(xp(s)).isEqualTo(20 + 20 + 50);
    }

    @Test
    void historicoERevisaoSaoDoProprioAluno() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie s = student();
        String attempt = start(s, l.lessonId());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        mvc.perform(get("/api/attempts").cookie(s))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].percent").value(0));
        mvc.perform(get("/api/attempts/" + attempt).cookie(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feedback[0].correct").value(false));
        mvc.perform(get("/api/attempts/" + attempt).cookie(student())).andExpect(status().isNotFound());
    }

    @Test
    void soAlunoFazQuizEAulaNaoPublicadaFicaInvisivel() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson draft = lesson(teacher, false, "EASY");
        send(post("/api/lessons/" + draft.lessonId() + "/attempts"), teacher, "").andExpect(status().isForbidden());
        send(post("/api/lessons/" + draft.lessonId() + "/attempts"), student(), "").andExpect(status().isNotFound());
    }

    @Test
    void persisteTentativaEResposta() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "MEDIUM");
        Cookie s = student();
        String attempt = start(s, l.lessonId());
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk());
        Map<String, Object> row = jdbc.queryForMap(
                "select correct_count, total, xp_awarded, submitted_at from quiz_attempt where id = ?::uuid", attempt);
        assertThat(row.get("correct_count")).isEqualTo(1);
        assertThat(row.get("xp_awarded")).isEqualTo(40);
        assertThat(row.get("submitted_at")).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from attempt_answer where attempt_id = ?::uuid and correct",
                Long.class, attempt)).isEqualTo(1);
    }
}
