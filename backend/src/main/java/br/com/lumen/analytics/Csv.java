package br.com.lumen.analytics;

import java.text.Normalizer;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** CSV para Excel em português: separador ";", aspas quando preciso, linhas CRLF. */
final class Csv {

    private Csv() {}

    static String row(String... cells) {
        return Stream.of(cells).map(Csv::cell).collect(Collectors.joining(";")) + "\r\n";
    }

    /**
     * Nome de aluno é texto livre: "=HYPERLINK(...)" viraria fórmula no Excel (injeção de CSV).
     * Células que começam com = + - @ (ou tab/CR) ganham um apóstrofo, que o Excel mostra como texto.
     */
    static String cell(String v) {
        String s = v == null ? "" : v;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        if (s.contains(";") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    /** "História do Brasil" → "historia-do-brasil" (nome de arquivo seguro). */
    static String slug(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isEmpty() ? "disciplina" : slug;
    }
}
