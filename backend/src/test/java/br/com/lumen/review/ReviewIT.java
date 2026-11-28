package br.com.lumen.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Map;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class ReviewIT extends IntegrationTest {

    static final LocalDate TODAY = LocalDate.of(2026, 11, 23); // app.today dos testes

    private String studentId(Cookie s) throws Exception {
        return read(mvc.perform(get("/api/auth/me").cookie(s)), "$.id");
    }

    private void makeDue(String studentId) {
        jdbc.update("update review_item set due_on = ? where student_id = ?::uuid", TODAY, studentId);
    }

    @Test
    void erroVoltaNaRevisaoEAcertoEmpurraParaDaquiA3Dias() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "MEDIUM");
        Cookie s = student();
        String id = studentId(s);
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        // errou hoje: volta amanhã, não hoje
        mvc.perform(get("/api/dashboard/student").cookie(s)).andExpect(jsonPath("$.reviewDue").value(0));
        send(post("/api/review/attempts"), s, "").andExpect(status().isBadRequest());

        makeDue(id);
        mvc.perform(get("/api/dashboard/student").cookie(s)).andExpect(jsonPath("$.reviewDue").value(2));
        var start = send(post("/api/review/attempts"), s, "").andExpect(status().isCreated())
                .andExpect(jsonPath("$.lessonId").doesNotExist())
                .andExpect(jsonPath("$.lessonTitle").value("Revisão do dia"))
                .andExpect(jsonPath("$.questions.length()").value(2));
        String review = read(start, "$.attemptId");

        // acertar tudo na revisão: XP das questões (1º acerto) + 10 da revisão, sem bônus de gabarito
        send(post("/api/attempts/" + review + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk())
                .andExpect(jsonPath("$.xpQuestions").value(30))
                .andExpect(jsonPath("$.xpPerfectBonus").value(0))
                .andExpect(jsonPath("$.xpRewards").value(org.hamcrest.Matchers.greaterThanOrEqualTo(10)));
        Map<String, Object> item = jdbc.queryForMap("select stage, due_on from review_item where student_id = ?::uuid limit 1", id);
        assertThat(item.get("stage")).isEqualTo(1);
        assertThat(item.get("due_on").toString()).isEqualTo(TODAY.plusDays(3).toString());

        // a revisão aparece no histórico e na revisão da tentativa
        mvc.perform(get("/api/attempts").cookie(s)).andExpect(jsonPath("$[0].lessonTitle").value("Revisão do dia"));
        mvc.perform(get("/api/attempts/" + review).cookie(s)).andExpect(jsonPath("$.feedback.length()").value(2));
    }

    @Test
    void bonusDaRevisaoSoUmaVezPorDia() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie s = student();
        String id = studentId(s);
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        for (int i = 0; i < 2; i++) {
            makeDue(id);
            String review = read(send(post("/api/review/attempts"), s, ""), "$.attemptId");
            send(post("/api/attempts/" + review + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());
        }
        assertThat(jdbc.queryForObject("select count(*) from xp_event where student_id = ?::uuid and source = 'REVIEW'",
                Long.class, id)).isEqualTo(1);
        // errou de novo: continua na revisão, recomeçando em 1 dia
        assertThat(jdbc.queryForObject("select due_on from review_item where student_id = ?::uuid", LocalDate.class, id))
                .isEqualTo(TODAY.plusDays(1));
    }

    @Test
    void soAlunoFazRevisao() throws Exception {
        send(post("/api/review/attempts"), userWithRole("TEACHER"), "").andExpect(status().isForbidden());
    }
}
