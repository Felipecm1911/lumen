package br.com.lumen.gamification.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.Set;

import br.com.lumen.content.domain.Difficulty;

/** Regras puras de pontuação. Tudo que dá XP passa por aqui, só no servidor. */
public final class GamificationRules {

    public static final int PERFECT_BONUS_XP = 20;

    private GamificationRules() {}

    public static int xpFor(Difficulty d) {
        return switch (d) {
            case EASY -> 10;
            case MEDIUM -> 20;
            case HARD -> 30;
        };
    }

    /** Com dica a questão vale metade (arredonda para baixo). O 1º acerto continua sendo o único pago. */
    public static int xpFor(Difficulty d, boolean hintUsed) {
        return hintUsed ? xpFor(d) / 2 : xpFor(d);
    }

    /** Nível L começa em 50·L·(L−1) XP. */
    public static long xpForLevel(int level) {
        return 50L * level * (level - 1);
    }

    public static int levelFor(long xp) {
        int level = 1;
        while (xpForLevel(level + 1) <= xp) {
            level++;
        }
        return level;
    }

    public static final int SHIELD_EVERY_DAYS = 7;
    public static final int MAX_SHIELDS = 2;

    /** days: dias de estudo da sequência atual; shields: escudos guardados para dias perdidos. */
    public record Streak(int days, int shields) {}

    /** Dias seguidos com estudo terminando hoje, ou ontem (o dia de hoje ainda não acabou). */
    public static int streak(Set<LocalDate> activeDays, LocalDate today) {
        return streakWithShields(activeDays, today).days();
    }

    /**
     * Sequência com escudos: a cada 7 dias de estudo na sequência ganha 1 escudo (no máximo 2). Um dia sem
     * estudo gasta um escudo e a sequência segue (o dia coberto não soma); sem escudo, ela zera. Hoje sem
     * estudo ainda não conta como falta. Calculado do histórico: nada para guardar nem para fraudar.
     */
    public static Streak streakWithShields(Set<LocalDate> activeDays, LocalDate today) {
        LocalDate day = activeDays.stream().min(LocalDate::compareTo).orElse(today);
        int days = 0;
        int shields = 0;
        for (; !day.isAfter(today); day = day.plusDays(1)) {
            if (activeDays.contains(day)) {
                days++;
                if (days % SHIELD_EVERY_DAYS == 0) shields = Math.min(shields + 1, MAX_SHIELDS);
            } else if (day.equals(today)) {
                break;
            } else if (shields > 0) {
                shields--;
            } else {
                days = 0;
            }
        }
        return new Streak(days, shields);
    }

    /** Determinístico pela semana ISO: todos os alunos recebem o mesmo desafio. */
    public static WeeklyChallenge challengeFor(LocalDate date) {
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int year = monday.get(IsoFields.WEEK_BASED_YEAR);
        int week = monday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        WeeklyChallenge.Kind[] kinds = WeeklyChallenge.Kind.values();
        WeeklyChallenge.Kind kind = kinds[week % kinds.length];
        int target = switch (kind) {
            case SUBMIT_QUIZZES -> 5;
            case CORRECT_ANSWERS -> 20;
            case PERFECT_QUIZZES -> 2;
        };
        return new WeeklyChallenge("%d-W%02d".formatted(year, week), monday, kind, target);
    }
}
