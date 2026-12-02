package br.com.lumen.gamification.domain;

public record StudentStats(long quizzesSubmitted, long perfectQuizzes, int streak, long weeklyChallengesDone,
        int level, long duelsWon) {

    public StudentStats(long quizzesSubmitted, long perfectQuizzes, int streak, long weeklyChallengesDone, int level) {
        this(quizzesSubmitted, perfectQuizzes, streak, weeklyChallengesDone, level, 0);
    }
}
