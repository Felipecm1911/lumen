package br.com.lumen.content.domain;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Correção de lacuna: compara o que o aluno digitou com as respostas aceitas sem punir detalhes de digitação
 * (maiúsculas, acentos, espaços repetidos, pontuação no fim, vírgula ou ponto decimal).
 */
public final class TextAnswer {

    private TextAnswer() {}

    public static boolean matches(String typed, List<String> accepted) {
        String t = normalize(typed);
        return !t.isEmpty() && accepted.stream().map(TextAnswer::normalize).anyMatch(t::equals);
    }

    static String normalize(String s) {
        if (s == null) return "";
        String noAccents = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT)
                .replaceAll("(\\d),(\\d)", "$1.$2")
                .replaceAll("[.!?;:]+$", "")
                .trim()
                .replaceAll("\\s+", " ")
                .replaceAll("[.!?;:]+$", "");
    }
}
