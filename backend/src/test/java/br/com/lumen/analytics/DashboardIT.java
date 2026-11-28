package br.com.lumen.analytics;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class DashboardIT extends IntegrationTest {

    @Test
    void painelDoAlunoRecomendaRevisao() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY", "MEDIUM");
        Cookie s = student();
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        mvc.perform(get("/api/dashboard/student").cookie(s))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpByDay.length()").value(30))
                .andExpect(jsonPath("$.subjects[0].accuracy").value(0))
                .andExpect(jsonPath("$.toReview[0].lessonId").value(l.lessonId()))
                .andExpect(jsonPath("$.missed.length()").value(2));
    }

    @Test
    void quizSoAbertoContinuaEmProximasAulas() throws Exception {
        Lesson l = lesson(userWithRole("TEACHER"), true, "EASY");
        Cookie s = student();
        send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, "").andExpect(status().isCreated());

        mvc.perform(get("/api/dashboard/student").cookie(s))
                .andExpect(jsonPath("$.next[0].lessonId").value(l.lessonId()));
    }

    @Test
    void painelDaTurmaSoParaQuemEdita() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        Cookie s = student();
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.wrong())).andExpect(status().isOk());

        mvc.perform(get("/api/dashboard/subjects/" + l.subjectId()).cookie(teacher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStudents").value(1))
                .andExpect(jsonPath("$.accuracy").value(0))
                .andExpect(jsonPath("$.hardest[0].errorRate").value(100));
        mvc.perform(get("/api/dashboard/subjects/" + l.subjectId()).cookie(userWithRole("TEACHER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/dashboard/subjects/" + l.subjectId()).cookie(s)).andExpect(status().isForbidden());
    }

    /** Aluno com nome dado que responde o quiz da aula (certo ou errado). */
    private Cookie answered(String name, Lesson l, boolean right) throws Exception {
        String email = uniqueEmail();
        mvc.perform(post("/api/auth/signup").with(org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.csrf())
                .contentType("application/json")
                .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, PASSWORD)));
        Cookie s = login(email, PASSWORD);
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(right ? l.correct() : l.wrong()))
                .andExpect(status().isOk());
        return s;
    }

    @Test
    void painelEPlanilhaFiltramPorTurma() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        var created = send(post("/api/classes"), teacher, "{\"name\":\"A\"}");
        String classId = read(created, "$.id");
        String code = read(created, "$.code");
        Cookie member = answered("=1+1", l, false); // nome que vira fórmula no Excel
        send(post("/api/classes/join"), member, "{\"code\":\"" + code + "\"}").andExpect(status().isOk());
        answered("Fora Da Turma", l, true);

        String url = "/api/dashboard/subjects/" + l.subjectId();
        mvc.perform(get(url).cookie(teacher)).andExpect(jsonPath("$.attempts").value(2))
                .andExpect(jsonPath("$.accuracy").value(50));
        mvc.perform(get(url + "?classId=" + classId).cookie(teacher)).andExpect(jsonPath("$.attempts").value(1))
                .andExpect(jsonPath("$.accuracy").value(0))
                .andExpect(jsonPath("$.lessons[0].attempts").value(1))
                .andExpect(jsonPath("$.hardest[0].answers").value(1));

        var csv = mvc.perform(get(url + "/export.csv?classId=" + classId).cookie(teacher)).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment; filename=\"lumen-disciplina-")))
                .andReturn().getResponse();
        String body = new String(csv.getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(body).startsWith("﻿Aluno;E-mail;Módulo;Aula;Tentativas")
                .contains("'=1+1;").doesNotContain("Fora Da Turma");
        org.assertj.core.api.Assertions.assertThat(body.split("\r\n")).hasSize(2);

        // turma de outro professor: 404; aluno não exporta
        String otherClass = read(send(post("/api/classes"), userWithRole("TEACHER"), "{\"name\":\"B\"}"), "$.id");
        mvc.perform(get(url + "?classId=" + otherClass).cookie(teacher)).andExpect(status().isNotFound());
        mvc.perform(get(url + "/export.csv").cookie(member)).andExpect(status().isForbidden());
    }

    @Test
    void dadosDemoAparecemNoPainel() throws Exception {
        Cookie bia = login("aluno@lumen.test", "demo1234");
        mvc.perform(get("/api/dashboard/student").cookie(bia))
                .andExpect(jsonPath("$.subjects.length()").value(3))
                .andExpect(jsonPath("$.toReview").isNotEmpty());
        // o rascunho de Lógica de Programação não aparece para alunos
        org.assertj.core.api.Assertions.assertThat(readList(mvc.perform(get("/api/subjects").cookie(bia)), "$[*].name"))
                .contains("Matemática", "Biologia", "História do Brasil").doesNotContain("Lógica de Programação");
    }
}
