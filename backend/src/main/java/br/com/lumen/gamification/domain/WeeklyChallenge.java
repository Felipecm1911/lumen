package br.com.lumen.gamification.domain;

import java.time.LocalDate;

/** Desafio da semana ISO que começa em weekStart (segunda). key = "2026-W48". */
public record WeeklyChallenge(String key, LocalDate weekStart, Kind kind, int target) {

    public static final int REWARD_XP = 50;

    public enum Kind {
        // contam aulas/questões diferentes: repetir o mesmo quiz não cumpre o desafio
        SUBMIT_QUIZZES("Faça o quiz de %d aulas diferentes nesta semana"),
        CORRECT_ANSWERS("Acerte %d questões diferentes nesta semana"),
        PERFECT_QUIZZES("Gabarite %d aulas diferentes nesta semana");

        private final String template;

        Kind(String template) {
            this.template = template;
        }
    }

    public String title() {
        return kind.template.formatted(target);
    }
}
