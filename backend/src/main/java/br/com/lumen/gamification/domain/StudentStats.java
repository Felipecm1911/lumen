package br.com.lumen.gamification.domain;

public record StudentStats(long quizzesSubmitted, long perfectQuizzes, int streak, long weeklyChallengesDone,
        int level) {}
