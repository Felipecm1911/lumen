package br.com.lumen.files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import br.com.lumen.IntegrationTest;

class FilesIT extends IntegrationTest {

    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};

    private ResultActions upload(Cookie who, String name, String declaredType, byte[] data) throws Exception {
        return mvc.perform(multipart("/api/files").file(new MockMultipartFile("file", name, declaredType, data)).with(csrf()).cookie(who));
    }

    @Test
    void professorEnviaImagemEAlunoVe() throws Exception {
        String url = read(upload(userWithRole("TEACHER"), "celula.png", "image/png", PNG).andExpect(status().isCreated()), "$.url");
        assertThat(url).startsWith("/api/files/");
        var r = mvc.perform(get(url).cookie(student())).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("immutable")));
        assertThat(r.andReturn().getResponse().getContentAsByteArray()).isEqualTo(PNG);
    }

    @Test
    void tipoVemDosBytesNaoDoNome() throws Exception {
        Cookie teacher = userWithRole("TEACHER");
        // HTML com nome e tipo de imagem: recusado
        upload(teacher, "foto.png", "image/png", "<html><script>alert(1)</script>".getBytes()).andExpect(status().isBadRequest());
        // PNG declarado como texto: aceito como PNG
        String url = read(upload(teacher, "x.txt", "text/plain", PNG).andExpect(status().isCreated()), "$.url");
        mvc.perform(get(url).cookie(teacher)).andExpect(header().string("Content-Type", "image/png"));
    }

    @Test
    void alunoNaoEnviaEArquivoGrandeEhRecusado() throws Exception {
        upload(student(), "a.png", "image/png", PNG).andExpect(status().isForbidden());
        byte[] big = new byte[2 * 1024 * 1024 + 10];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        upload(userWithRole("TEACHER"), "grande.png", "image/png", big).andExpect(status().is4xxClientError());
        mvc.perform(get("/api/files/00000000-0000-0000-0000-000000000000").cookie(student())).andExpect(status().isNotFound());
    }
}
