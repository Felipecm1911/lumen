package br.com.lumen.duel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class DuelIT extends IntegrationTest {

    private String idOf(Cookie s) throws Exception {
        return read(mvc.perform(get("/api/auth/me").cookie(s)), "$.id");
    }

    private void submit(Cookie s, Lesson l, boolean right) throws Exception {
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(right ? l.correct() : l.wrong())).andExpect(status().isOk());
    }

    @Test
    void colegasDuelamQuemAcertaMaisVenceEGanhaAConquista() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        var created = send(post("/api/classes"), teacher, "{\"name\":\"Duelo\"}");
        String code = read(created, "$.code");
        Lesson l = lesson(teacher, true, "EASY", "MEDIUM");
        Cookie a = student();
        Cookie b = student();
        Cookie anonymous = student();
        for (Cookie s : new Cookie[] {a, b, anonymous}) {
            send(post("/api/classes/join"), s, "{\"code\":\"" + code + "\"}").andExpect(status().isOk());
        }
        send(patch("/api/me/preferences"), anonymous, "{\"rankingVisibility\":\"ANONYMOUS\",\"weeklyGoal\":3}");
        String bId = idOf(b);

        // só colegas que aparecem no ranking com nome
        var opponents = mvc.perform(get("/api/duels/opponents").cookie(a));
        assertThat(readList(opponents, "$[*].id")).containsExactly(bId);

        send(post("/api/duels"), a, "{\"opponentId\":\"%s\",\"lessonId\":\"%s\"}".formatted(bId, l.lessonId()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.outcome").value("WAITING_ME"));
        send(post("/api/duels"), a, "{\"opponentId\":\"%s\",\"lessonId\":\"%s\"}".formatted(bId, l.lessonId()))
                .andExpect(status().isConflict());

        submit(a, l, true);
        mvc.perform(get("/api/duels").cookie(a)).andExpect(jsonPath("$[0].outcome").value("WAITING_THEM"))
                .andExpect(jsonPath("$[0].theirPercent").doesNotExist());
        // B ainda não respondeu: não vê a nota de A (ninguém responde sabendo a nota a bater)
        mvc.perform(get("/api/duels").cookie(b)).andExpect(jsonPath("$[0].outcome").value("WAITING_ME"))
                .andExpect(jsonPath("$[0].theirPercent").doesNotExist());

        submit(b, l, false);
        mvc.perform(get("/api/duels").cookie(b)).andExpect(jsonPath("$[0].outcome").value("LOST"))
                .andExpect(jsonPath("$[0].theirPercent").value(100));
        mvc.perform(get("/api/duels").cookie(a)).andExpect(jsonPath("$[0].outcome").value("WON"));
        // a conquista do vencedor sai quando o duelo fecha, mesmo que o envio seja do outro
        mvc.perform(get("/api/me/progress").cookie(a))
                .andExpect(jsonPath("$.achievements[?(@.code == 'DUELIST')].unlockedAt").isNotEmpty());
    }

    @Test
    void naoDuelaComQuemNaoEhDaTurmaNemProfessorDuela() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie a = student();
        String stranger = idOf(student());
        send(post("/api/duels"), a, "{\"opponentId\":\"%s\",\"lessonId\":\"%s\"}".formatted(stranger, l.lessonId()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/duels").cookie(userWithRole("TEACHER"))).andExpect(status().isForbidden());
    }
}
