package br.com.lumen.content;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.lumen.IntegrationTest;
import br.com.lumen.content.ai.QuestionGenerator;
import br.com.lumen.content.ai.QuestionGenerator.SuggestedOption;
import br.com.lumen.content.ai.QuestionGenerator.SuggestedQuestion;
import br.com.lumen.content.domain.Difficulty;

/** A chamada ao Claude é simulada: o teste cobre acesso, validação das sugestões e erros, sem custo de API. */
class AiSuggestionsIT extends IntegrationTest {

    @MockitoBean
    QuestionGenerator generator;

    static SuggestedQuestion q(String statement, boolean... correct) {
        List<SuggestedOption> options = new java.util.ArrayList<>();
        for (int i = 0; i < correct.length; i++) options.add(new SuggestedOption("opção " + i, correct[i]));
        return new SuggestedQuestion(statement, Difficulty.MEDIUM, "Porque sim.", options);
    }

    @Test
    void devolveSoSugestoesValidasEOProfessorAdicionaPeloFluxoNormal() throws Exception {
        when(generator.enabled()).thenReturn(true);
        when(generator.generate(anyString(), anyString(), anyList(), anyInt())).thenReturn(List.of(
                q("Válida", false, true, false),
                q("Duas corretas", true, true, false),
                q("Uma alternativa só", true)));
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");

        mvc.perform(get("/api/features").cookie(teacher)).andExpect(jsonPath("$.aiQuestions").value(true));
        var r = send(post("/api/lessons/" + l.lessonId() + "/questions/suggestions?count=3"), teacher, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].statement").value("Válida"))
                .andExpect(jsonPath("$[0].options[1].correct").value(true));

        // nada foi salvo: a aula continua com 1 questão até o professor adicionar
        mvc.perform(get("/api/lessons/" + l.lessonId() + "/questions").cookie(teacher)).andExpect(jsonPath("$.length()").value(1));
        String suggestion = com.jayway.jsonpath.JsonPath.parse(r.andReturn().getResponse().getContentAsString()).jsonString()
                .replaceFirst("^\\[", "").replaceFirst("]$", "");
        send(post("/api/lessons/" + l.lessonId() + "/questions"), teacher, suggestion).andExpect(status().isCreated());
    }

    @Test
    void alunoNaoPedeSugestaoEFalhaDaIaVira503() throws Exception {
        when(generator.generate(anyString(), anyString(), anyList(), anyInt()))
                .thenThrow(new QuestionGenerator.GenerationException("A IA não respondeu agora."));
        Cookie teacher = userWithRole("TEACHER");
        Lesson l = lesson(teacher, true, "EASY");
        String url = "/api/lessons/" + l.lessonId() + "/questions/suggestions";

        send(post(url), student(), "").andExpect(status().isForbidden());
        send(post(url), teacher, "").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("A IA não respondeu agora."));
        org.mockito.Mockito.verify(generator, org.mockito.Mockito.atLeastOnce())
                .generate(any(), any(), anyList(), org.mockito.ArgumentMatchers.eq(5));
    }
}
