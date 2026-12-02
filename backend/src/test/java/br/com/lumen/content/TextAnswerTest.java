package br.com.lumen.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.lumen.content.domain.TextAnswer;

class TextAnswerTest {

    @Test
    void ignoraMaiusculasAcentosEspacosEPontoFinal() {
        List<String> accepted = List.of("Pedro Álvares Cabral");
        assertThat(TextAnswer.matches("pedro alvares cabral", accepted)).isTrue();
        assertThat(TextAnswer.matches("  PEDRO   ÁLVARES  Cabral. ", accepted)).isTrue();
        assertThat(TextAnswer.matches("Cabral", accepted)).isFalse();
    }

    @Test
    void aceitaQualquerUmaDasRespostas() {
        assertThat(TextAnswer.matches("1500", List.of("1500", "mil e quinhentos"))).isTrue();
        assertThat(TextAnswer.matches("Mil e Quinhentos", List.of("1500", "mil e quinhentos"))).isTrue();
    }

    @Test
    void vazioNuncaAcerta() {
        assertThat(TextAnswer.matches("", List.of(""))).isFalse();
        assertThat(TextAnswer.matches(null, List.of("x"))).isFalse();
        assertThat(TextAnswer.matches("   ", List.of("x"))).isFalse();
    }

    @Test
    void numerosComVirgulaOuPontoSaoIguais() {
        assertThat(TextAnswer.matches("0,5", List.of("0.5"))).isTrue();
        assertThat(TextAnswer.matches("2,50", List.of("2.5"))).isFalse(); // não interpreta número: só a vírgula decimal
    }
}
