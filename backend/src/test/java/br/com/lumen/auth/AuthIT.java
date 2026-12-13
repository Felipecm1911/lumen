package br.com.lumen.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import br.com.lumen.IntegrationTest;

class AuthIT extends IntegrationTest {

    @Test
    void cadastroPublicoEhSempreAluno() throws Exception {
        String email = uniqueEmail();
        Cookie s = signup(email);
        mvc.perform(get("/api/auth/me").cookie(s))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("STUDENT"));
        // um campo role no cadastro é ignorado
        String other = uniqueEmail();
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"%s\",\"password\":\"%s\",\"role\":\"ADMIN\"}".formatted(other, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void emailDuplicadoMesmoComMaiusculas() throws Exception {
        String email = uniqueEmail();
        signup(email);
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email.toUpperCase(), PASSWORD)))
                .andExpect(status().isConflict());
    }

    @Test
    void cadastroInvalidoDevolveCampos() throws Exception {
        mvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"nao-e-email\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3));
    }

    @Test
    void contaInexistenteComASenhaDoHashFicticioDa401() throws Exception {
        // antes dava 500 (get() em Optional vazio) e o 500 revelava que a conta não existe
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"senha-que-nao-existe\"}".formatted(uniqueEmail())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginESenhaErrada() throws Exception {
        String email = uniqueEmail();
        signup(email);
        mvc.perform(get("/api/auth/me").cookie(login(email, PASSWORD))).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"errada\"}".formatted(email)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void limitaTentativas() throws Exception {
        String email = uniqueEmail();
        signup(email);
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"%s\",\"password\":\"errada\"}".formatted(i % 2 == 0 ? email : email.toUpperCase())))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void rotasExigemSessaoECsrf() throws Exception {
        mvc.perform(get("/api/subjects")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void logoutEncerraSessao() throws Exception {
        Cookie s = student();
        mvc.perform(post("/api/auth/logout").with(csrf()).cookie(s)).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").cookie(s)).andExpect(status().isUnauthorized());
    }

    @Test
    void soAdminGerenciaUsuariosEMudancaDerrubaSessao() throws Exception {
        Cookie admin = userWithRole("ADMIN");
        mvc.perform(get("/api/admin/users").cookie(userWithRole("TEACHER"))).andExpect(status().isForbidden());

        String email = uniqueEmail();
        Cookie s = signup(email);
        String id = jdbc.queryForObject("select id::text from app_user where email = ?", String.class, email);
        send(patch("/api/admin/users/" + id), admin, "{\"role\":\"TEACHER\",\"active\":true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("TEACHER"));
        // a sessão antiga (de aluno) caiu
        mvc.perform(get("/api/auth/me").cookie(s)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").cookie(login(email, PASSWORD))).andExpect(jsonPath("$.role").value("TEACHER"));

        send(patch("/api/admin/users/" + id), admin, "{\"role\":\"TEACHER\",\"active\":false}").andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
                .andExpect(status().isUnauthorized());

        // as duas mudanças ficaram registradas, a mais recente primeiro; só admin vê
        mvc.perform(get("/api/admin/audit").cookie(admin))
                .andExpect(jsonPath("$[0].action").value("DEACTIVATED"))
                .andExpect(jsonPath("$[0].targetName").value("Aluno Teste"))
                .andExpect(jsonPath("$[1].action").value("ROLE_CHANGED"))
                .andExpect(jsonPath("$[1].details").value("STUDENT → TEACHER"));
        mvc.perform(get("/api/admin/audit").cookie(userWithRole("TEACHER"))).andExpect(status().isForbidden());
    }

    @Test
    void adminNaoRebaixaASiMesmo() throws Exception {
        String email = uniqueEmail();
        signup(email);
        jdbc.update("update app_user set role = 'ADMIN' where email = ?", email);
        Cookie admin = login(email, PASSWORD);
        String id = jdbc.queryForObject("select id::text from app_user where email = ?", String.class, email);
        send(patch("/api/admin/users/" + id), admin, "{\"role\":\"STUDENT\",\"active\":true}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void contasDemoEntram() throws Exception {
        mvc.perform(get("/api/auth/me").cookie(login("aluno@lumen.test", "demo1234")))
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }
}
