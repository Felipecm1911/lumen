package br.com.lumen.gamification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import br.com.lumen.IntegrationTest;
import br.com.lumen.gamification.service.LeagueService;

class LeagueIT extends IntegrationTest {

    @Autowired
    LeagueService leagues;

    private UUID newStudentId() throws Exception {
        String email = uniqueEmail();
        signup(email);
        return jdbc.queryForObject("select id from app_user where email = ?", UUID.class, email);
    }

    @Test
    void fechamentoDaSemanaSobeOsPrimeirosEDesceOsUltimos() throws Exception {
        // semana isolada (2030), para não depender do que os outros testes abriram
        LocalDate previous = LocalDate.of(2030, 1, 7);
        LocalDate week = previous.plusWeeks(1);
        List<UUID> prata = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            UUID id = newStudentId();
            prata.add(id);
            jdbc.update("insert into league_membership values (?, ?, 'PRATA')", id, Date.valueOf(previous));
            // XP na semana anterior: 50, 40, 30, 20, 10
            jdbc.update("insert into xp_event (student_id, amount, source, ref, created_at) values (?, ?, 'QUESTION', ?, ?)",
                    id, 50 - 10 * i, "liga-" + id, Timestamp.from(previous.plusDays(2).atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant()));
        }

        leagues.openWeek(week);
        leagues.openWeek(week); // idempotente

        String tierOf = "select tier from league_membership where student_id = ? and week_start = ?";
        assertThat(jdbc.queryForObject(tierOf, String.class, prata.get(0), Date.valueOf(week))).isEqualTo("OURO");
        assertThat(jdbc.queryForObject(tierOf, String.class, prata.get(2), Date.valueOf(week))).isEqualTo("PRATA");
        assertThat(jdbc.queryForObject(tierOf, String.class, prata.get(4), Date.valueOf(week))).isEqualTo("BRONZE");
        // quem não tinha liga entra no Bronze
        UUID newcomer = newStudentId();
        jdbc.update("delete from league_membership where week_start = ? and student_id = ?", Date.valueOf(week), newcomer);
        jdbc.update("delete from league_membership where week_start = ?", Date.valueOf(week.plusWeeks(1)));
        leagues.openWeek(week.plusWeeks(1));
        assertThat(jdbc.queryForObject(tierOf, String.class, newcomer, Date.valueOf(week.plusWeeks(1)))).isEqualTo("BRONZE");
    }

    @Test
    void alunoVeSuaLigaComZonasEProfessorNao() throws Exception {
        Cookie s = student();
        mvc.perform(get("/api/league").cookie(s)).andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").isString())
                .andExpect(jsonPath("$.daysLeft").value(7)) // app.today = segunda 2026-11-23
                .andExpect(jsonPath("$.standings[?(@.me == true)]").isNotEmpty());
        mvc.perform(get("/api/league").cookie(userWithRole("TEACHER"))).andExpect(status().isNoContent());
    }
}
