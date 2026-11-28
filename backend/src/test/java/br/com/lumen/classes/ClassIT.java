package br.com.lumen.classes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;

import br.com.lumen.IntegrationTest;

class ClassIT extends IntegrationTest {

    /** Aluno com nome próprio que pontua num quiz (para aparecer no ranking). */
    private Cookie scorer(String name, Lesson l) throws Exception {
        String email = uniqueEmail();
        mvc.perform(post("/api/auth/signup").with(org.springframework.security.test.web.servlet.request
                        .SecurityMockMvcRequestPostProcessors.csrf())
                .contentType("application/json")
                .content("{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(name, email, PASSWORD)));
        Cookie s = login(email, PASSWORD);
        String attempt = read(send(post("/api/lessons/" + l.lessonId() + "/attempts"), s, ""), "$.attemptId");
        send(post("/api/attempts/" + attempt + "/submit"), s, answersJson(l.correct())).andExpect(status().isOk());
        return s;
    }

    @Test
    void professorCriaAlunoEntraPeloCodigoERankingDaTurmaSoTemMembros() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        var created = send(post("/api/classes"), teacher, "{\"name\":\"7º B\"}").andExpect(status().isCreated());
        String classId = read(created, "$.id");
        String code = read(created, "$.code");
        assertThat(code).matches("[A-HJKMNP-Z2-9]{6}");

        String suffix = Long.toString(System.nanoTime());
        Lesson l = lesson(teacher, true, "EASY");
        Cookie in = scorer("Dentro " + suffix, l);
        Cookie out = scorer("Fora " + suffix, l);

        // código sem diferenciar maiúsculas e com espaços
        send(post("/api/classes/join"), in, "{\"code\":\" " + code.toLowerCase() + " \"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("7º B"))
                .andExpect(jsonPath("$.code").doesNotExist());
        mvc.perform(get("/api/classes").cookie(in)).andExpect(jsonPath("$[0].id").value(classId));

        var ranking = mvc.perform(get("/api/ranking?period=week&classId=" + classId).cookie(in)).andExpect(status().isOk());
        assertThat(readList(ranking, "$.top[*].name")).containsExactly("Dentro " + suffix);
        ranking.andExpect(jsonPath("$.me.position").value(1));

        // quem não está na turma não vê o ranking dela; o professor vê os membros
        mvc.perform(get("/api/ranking?classId=" + classId).cookie(out)).andExpect(status().isNotFound());
        mvc.perform(get("/api/ranking?classId=" + classId).cookie(teacher)).andExpect(status().isOk());
        mvc.perform(get("/api/classes/" + classId + "/members").cookie(teacher))
                .andExpect(jsonPath("$[0].name").value("Dentro " + suffix));
    }

    @Test
    void tarefaMostraQuemFezEQuemFaltaEAlunoVeOStatus() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        var created = send(post("/api/classes"), teacher, "{\"name\":\"T\"}");
        String classId = read(created, "$.id");
        String code = read(created, "$.code");
        Lesson l = lesson(teacher, true, "EASY");
        String url = "/api/classes/" + classId + "/assignments";

        send(post(url), teacher, "{\"lessonId\":\"%s\",\"dueOn\":\"2026-11-20\"}".formatted(l.lessonId()))
                .andExpect(status().isBadRequest()); // prazo no passado (hoje = 2026-11-23 nos testes)
        String assignment = read(send(post(url), teacher, "{\"lessonId\":\"%s\",\"dueOn\":\"2026-11-30\"}".formatted(l.lessonId()))
                .andExpect(status().isCreated()), "$.id");
        send(post(url), teacher, "{\"lessonId\":\"%s\",\"dueOn\":\"2026-12-01\"}".formatted(l.lessonId()))
                .andExpect(status().isConflict());

        String suffix = Long.toString(System.nanoTime());
        Cookie did = scorer("Fez " + suffix, l);
        Cookie didnt = student();
        for (Cookie s : new Cookie[] {did, didnt}) {
            send(post("/api/classes/join"), s, "{\"code\":\"" + code + "\"}").andExpect(status().isOk());
        }

        mvc.perform(get(url).cookie(teacher))
                .andExpect(jsonPath("$[0].done").value(1))
                .andExpect(jsonPath("$[0].members").value(2))
                .andExpect(jsonPath("$[0].pending[0]").value("Aluno Teste"));
        mvc.perform(get("/api/classes/assignments/mine").cookie(did)).andExpect(jsonPath("$[0].status").value("DONE"));
        mvc.perform(get("/api/classes/assignments/mine").cookie(didnt))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].className").value("T"));

        // aluno não gerencia tarefas; o professor apaga
        mvc.perform(get(url).cookie(did)).andExpect(status().isForbidden());
        send(delete("/api/classes/assignments/" + assignment), teacher, "").andExpect(status().isNoContent());
        mvc.perform(get("/api/classes/assignments/mine").cookie(didnt)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void permissoes() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        String classId = read(send(post("/api/classes"), teacher, "{\"name\":\"Turma\"}"), "$.id");
        String code = read(mvc.perform(get("/api/classes").cookie(teacher)), "$[0].code");
        Cookie s = student();

        send(post("/api/classes"), s, "{\"name\":\"X\"}").andExpect(status().isForbidden());
        send(post("/api/classes/join"), teacher, "{\"code\":\"" + code + "\"}").andExpect(status().isForbidden());
        send(post("/api/classes/join"), s, "{\"code\":\"ZZZZZZ\"}").andExpect(status().isNotFound());
        send(post("/api/classes"), teacher, "{\"name\":\"\"}").andExpect(status().isBadRequest());

        // outro professor nem vê a turma; o aluno membro vê, mas não gerencia
        Cookie other = userWithRole("TEACHER");
        mvc.perform(get("/api/classes/" + classId + "/members").cookie(other)).andExpect(status().isNotFound());
        send(post("/api/classes/join"), s, "{\"code\":\"" + code + "\"}").andExpect(status().isOk());
        mvc.perform(get("/api/classes/" + classId + "/members").cookie(s)).andExpect(status().isForbidden());
        send(delete("/api/classes/" + classId), s, "").andExpect(status().isForbidden());

        // o aluno sai sozinho; o admin apaga qualquer turma
        String me = read(mvc.perform(get("/api/auth/me").cookie(s)), "$.id");
        send(delete("/api/classes/" + classId + "/members/" + me), s, "").andExpect(status().isNoContent());
        mvc.perform(get("/api/classes").cookie(s)).andExpect(jsonPath("$.length()").value(0));
        send(delete("/api/classes/" + classId), userWithRole("ADMIN"), "").andExpect(status().isNoContent());
    }
}
