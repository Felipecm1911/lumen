package br.com.lumen.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class RankingIT extends IntegrationTest {

    /** Aluno com nome único que faz um quiz perfeito de 3 questões difíceis: 90 + 20 de gabarito + 50 de conquistas = 160 XP. */
    private Cookie scorer(String name, String visibility) throws Exception {
        String email = uniqueEmail();
        mvc.perform(post("/api/auth/signup").with(org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.csrf())
                .contentType("application/json")
                .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, PASSWORD)));
        Cookie s = login(email, PASSWORD);
        send(patch("/api/me/preferences"), s, "{\"rankingVisibility\":\"%s\",\"weeklyGoal\":3}".formatted(visibility))
                .andExpect(status().isOk());
        Lesson l = lesson(userWithRole("TEACHER"), true, "HARD", "HARD", "HARD");
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk());
        return s;
    }

    @Test
    void privacidadeNoRanking() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        Cookie pub = scorer("Publico " + suffix, "PUBLIC");
        Cookie anon = scorer("Anonimo " + suffix, "ANONYMOUS");
        Cookie hidden = scorer("Oculto " + suffix, "HIDDEN");

        var r = mvc.perform(get("/api/ranking?period=all").cookie(pub)).andExpect(status().isOk());
        List<String> names = readList(r, "$.top[*].name");
        assertThat(names).contains("Publico " + suffix).doesNotContain("Anonimo " + suffix, "Oculto " + suffix);
        assertThat(names).contains("Estudante anônimo");
        r.andExpect(jsonPath("$.me.name").value("Publico " + suffix));

        // o anônimo vê o próprio nome
        mvc.perform(get("/api/ranking?period=week").cookie(anon)).andExpect(jsonPath("$.me.name").value("Anonimo " + suffix));

        // o oculto vê a própria posição, fora da lista, e não empurra ninguém
        var h = mvc.perform(get("/api/ranking?period=week").cookie(hidden))
                .andExpect(jsonPath("$.me.hidden").value(true))
                .andExpect(jsonPath("$.me.xp").value(160));
        assertThat(readList(h, "$.top[*].name")).doesNotContain("Oculto " + suffix);
        int hiddenPos = Integer.parseInt(read(h, "$.me.position"));
        int pubPos = Integer.parseInt(read(mvc.perform(get("/api/ranking?period=week").cookie(pub)), "$.me.position"));
        assertThat(hiddenPos).isEqualTo(pubPos); // empatados em 160 XP
    }

    @Test
    void professorNaoApareceNoRanking() throws Exception {
        Cookie t = userWithRole("TEACHER");
        mvc.perform(get("/api/ranking").cookie(t)).andExpect(jsonPath("$.me").isEmpty());
    }

    @Test
    void validaPreferencias() throws Exception {
        Cookie s = student();
        send(patch("/api/me/preferences"), s, "{\"rankingVisibility\":\"PUBLIC\",\"weeklyGoal\":0}")
                .andExpect(status().isBadRequest());
        send(patch("/api/me/preferences"), s, "{\"rankingVisibility\":\"TUDO\",\"weeklyGoal\":3}")
                .andExpect(status().isBadRequest());
        send(patch("/api/me/preferences"), s, "{\"rankingVisibility\":\"ANONYMOUS\",\"weeklyGoal\":7}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/me/progress").cookie(s)).andExpect(jsonPath("$.weeklyGoal").value(7));
    }

    @Test
    void progressoMostraNivelDesafioEConquistas() throws Exception {
        Cookie s = scorer("Prog " + System.nanoTime(), "PUBLIC");
        mvc.perform(get("/api/me/progress").cookie(s))
                .andExpect(jsonPath("$.xp").value(160))
                .andExpect(jsonPath("$.level").value(2))
                .andExpect(jsonPath("$.levelStartXp").value(100))
                .andExpect(jsonPath("$.nextLevelXp").value(300))
                .andExpect(jsonPath("$.quizzesThisWeek").value(1))
                .andExpect(jsonPath("$.challenge.key").value("2026-W48"))
                .andExpect(jsonPath("$.challenge.progress").value(1))
                .andExpect(jsonPath("$.achievements.length()").value(7))
                .andExpect(jsonPath("$.achievements[?(@.code == 'FIRST_QUIZ')].unlockedAt").isNotEmpty());
    }

    @Test
    void desafioSemanalPagaUmaVez() throws Exception {
        Cookie s = student();
        Cookie teacher = userWithRole("TEACHER");
        for (int i = 0; i < 6; i++) {
            Lesson l = lesson(teacher, true, "EASY");
            String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
            var r = send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong()));
            r.andExpect(jsonPath("$.challengeCompleted").value(i == 4));
        }
        // 5 envios = desafio (50) + Campeão da semana (25) + Primeiro passo (25), nenhuma questão certa
        mvc.perform(get("/api/me/progress").cookie(s))
                .andExpect(jsonPath("$.xp").value(100))
                .andExpect(jsonPath("$.challenge.completed").value(true));
    }

    @Test
    void repetirOMesmoQuizNaoCumpreODesafio() throws Exception {
        Cookie s = student();
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        for (int i = 0; i < 5; i++) {
            String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
            send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong()))
                    .andExpect(jsonPath("$.challengeCompleted").value(false));
        }
        mvc.perform(get("/api/me/progress").cookie(s))
                .andExpect(jsonPath("$.quizzesThisWeek").value(5))
                .andExpect(jsonPath("$.challenge.progress").value(1));
    }
}
