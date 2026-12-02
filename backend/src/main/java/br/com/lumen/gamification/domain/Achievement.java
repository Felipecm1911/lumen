package br.com.lumen.gamification.domain;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

public enum Achievement {
    FIRST_QUIZ("Primeiro passo", "Envie seu primeiro quiz", "footprints", s -> s.quizzesSubmitted() >= 1),
    PERFECT_SCORE("Gabaritou", "Acerte 100% de um quiz", "target", s -> s.perfectQuizzes() >= 1),
    STREAK_3("Constância", "Estude 3 dias seguidos", "flame", s -> s.streak() >= 3),
    STREAK_7("Imparável", "Estude 7 dias seguidos", "zap", s -> s.streak() >= 7),
    QUIZZES_10("Maratonista", "Envie 10 quizzes", "medal", s -> s.quizzesSubmitted() >= 10),
    LEVEL_5("Nível 5", "Alcance o nível 5", "star", s -> s.level() >= 5),
    WEEKLY_CHAMPION("Campeão da semana", "Complete um desafio semanal", "trophy", s -> s.weeklyChallengesDone() >= 1),
    DUELIST("Duelista", "Vença um duelo contra um colega", "swords", s -> s.duelsWon() >= 1);

    private final String title;
    private final String description;
    private final String icon;
    private final Predicate<StudentStats> rule;

    Achievement(String title, String description, String icon, Predicate<StudentStats> rule) {
        this.title = title;
        this.description = description;
        this.icon = icon;
        this.rule = rule;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public String icon() {
        return icon;
    }

    public int rewardXp() {
        return 25;
    }

    public static List<Achievement> earned(StudentStats stats) {
        return Arrays.stream(values()).filter(a -> a.rule.test(stats)).toList();
    }
}
