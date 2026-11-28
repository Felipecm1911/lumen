package br.com.lumen;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.servlet.http.Cookie;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/**
 * Base dos testes de integração: Postgres real (Testcontainers), contexto compartilhado, dados isolados por teste.
 * Data fixa numa semana cujo desafio é "envie 5 quizzes": nenhum teste chega lá sem querer.
 */
// todos os cadastros dos testes vêm do mesmo IP: o limite por IP fica alto aqui (é testado direto no RateLimiterIT)
@SpringBootTest(properties = { "app.today=2026-11-23", "app.rate.signups-per-hour=100000" })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "senha-forte-123";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    /** Aluno novo logado. */
    protected Cookie student() throws Exception {
        return signup(uniqueEmail());
    }

    protected Cookie signup(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Aluno Teste\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isCreated()).andReturn();
        return sessionCookie(r);
    }

    /** Usuário com o perfil pedido (promovido direto no banco) e logado. */
    protected Cookie userWithRole(String role) throws Exception {
        String email = uniqueEmail();
        signup(email);
        jdbc.update("update app_user set role = ? where email = ?", role, email);
        return login(email, PASSWORD);
    }

    protected Cookie login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk()).andReturn();
        return sessionCookie(r);
    }

    protected ResultActions send(MockHttpServletRequestBuilder req, Cookie session, String json) throws Exception {
        return mvc.perform(req.with(csrf()).cookie(session).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected static String read(ResultActions r, String path) throws Exception {
        Object v = JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
        return String.valueOf(v);
    }

    protected static <T> List<T> readList(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
    }

    /** Aula criada pelo professor, com uma questão por dificuldade pedida. */
    protected record Lesson(String subjectId, String lessonId, Map<String, String> correct, Map<String, String> wrong) {}

    protected Lesson lesson(Cookie teacher, boolean published, String... difficulties) throws Exception {
        String subject = read(send(post("/api/subjects"), teacher,
                "{\"name\":\"Disciplina\",\"description\":\"\",\"color\":\"#123456\",\"published\":%s}".formatted(published))
                .andExpect(status().isCreated()), "$.id");
        String module = read(send(post("/api/subjects/" + subject + "/modules"), teacher,
                "{\"title\":\"Módulo\",\"position\":0}").andExpect(status().isCreated()), "$.id");
        String lesson = read(send(post("/api/modules/" + module + "/lessons"), teacher,
                "{\"title\":\"Aula\",\"content\":\"texto\",\"position\":0}").andExpect(status().isCreated()), "$.id");
        Map<String, String> correct = new LinkedHashMap<>();
        Map<String, String> wrong = new LinkedHashMap<>();
        for (String d : difficulties) {
            ResultActions q = send(post("/api/lessons/" + lesson + "/questions"), teacher, """
                    {"statement":"Quanto é 1+1?","difficulty":"%s","explanation":"Soma.",
                     "options":[{"text":"1","correct":false},{"text":"2","correct":true},{"text":"3","correct":false}]}
                    """.formatted(d)).andExpect(status().isCreated());
            String id = read(q, "$.id");
            correct.put(id, read(q, "$.options[1].id"));
            wrong.put(id, read(q, "$.options[0].id"));
        }
        return new Lesson(subject, lesson, correct, wrong);
    }

    protected static String answersJson(Map<String, String> answers) {
        StringBuilder sb = new StringBuilder("{\"answers\":{");
        answers.forEach((q, o) -> sb.append('"').append(q).append("\":\"").append(o).append("\","));
        if (!answers.isEmpty()) sb.setLength(sb.length() - 1);
        return sb.append("}}").toString();
    }

    protected static Cookie sessionCookie(MvcResult r) {
        Cookie c = r.getResponse().getCookie("SESSION");
        if (c == null) throw new AssertionError("Resposta sem cookie SESSION");
        return c;
    }

    protected static String uniqueEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@teste.com";
    }
}
