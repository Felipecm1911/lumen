package br.com.lumen.review.domain;

import java.time.LocalDate;

/**
 * Revisão espaçada: questão errada volta em 1 dia; cada acerto no prazo empurra para 3 e depois 7 dias;
 * o terceiro acerto tira a questão da revisão. Errar de novo recomeça.
 */
public final class SpacedReview {

    public static final int[] INTERVAL_DAYS = {1, 3, 7};

    /** stage = índice em INTERVAL_DAYS do intervalo atual. */
    public record Item(int stage, LocalDate dueOn) {}

    private SpacedReview() {}

    /** Estado depois de responder a questão; null = fora da revisão. */
    public static Item after(Item current, boolean correct, LocalDate today) {
        if (!correct) return new Item(0, today.plusDays(INTERVAL_DAYS[0]));
        if (current == null) return null;
        if (current.dueOn().isAfter(today)) return current; // acertar antes da hora (ex.: refazendo a aula) não adianta
        int next = current.stage() + 1;
        return next >= INTERVAL_DAYS.length ? null : new Item(next, today.plusDays(INTERVAL_DAYS[next]));
    }
}
