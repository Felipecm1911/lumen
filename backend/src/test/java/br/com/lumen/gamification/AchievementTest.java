package br.com.lumen.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import br.com.lumen.gamification.domain.Achievement;
import br.com.lumen.gamification.domain.StudentStats;

class AchievementTest {

    @Test
    void todaConquistaTemTituloDescricaoEIcone() {
        for (Achievement a : Achievement.values()) {
            assertThat(a.title()).as(a.name()).isNotBlank();
            assertThat(a.description()).as(a.name()).isNotBlank();
            assertThat(a.icon()).as(a.name()).matches("[a-z-]+");
        }
        assertThat(Achievement.FIRST_QUIZ.title()).isEqualTo("Primeiro passo");
    }

    @Test
    void tituloDoDesafioMostraAMeta() {
        assertThat(br.com.lumen.gamification.domain.GamificationRules.challengeFor(java.time.LocalDate.of(2026, 11, 23)).title())
                .isEqualTo("Faça o quiz de 5 aulas diferentes nesta semana");
    }

    @Test
    void alunoNovoNaoTemConquistas() {
        assertThat(Achievement.earned(new StudentStats(0, 0, 0, 0, 0))).isEmpty();
    }

    @Test
    void primeiroQuiz() {
        assertThat(Achievement.earned(new StudentStats(1, 0, 1, 0, 1))).containsExactly(Achievement.FIRST_QUIZ);
    }

    @Test
    void todasAsConquistas() {
        assertThat(Achievement.earned(new StudentStats(10, 1, 7, 1, 5, 1)))
                .containsExactlyInAnyOrder(Achievement.values());
    }

    @Test
    void duelistaPrecisaVencerUmDuelo() {
        assertThat(Achievement.earned(new StudentStats(1, 0, 1, 0, 1, 0))).doesNotContain(Achievement.DUELIST);
        assertThat(Achievement.earned(new StudentStats(1, 0, 1, 0, 1, 1))).contains(Achievement.DUELIST);
    }

    @Test
    void limitesExatos() {
        assertThat(Achievement.earned(new StudentStats(9, 0, 2, 0, 4)))
                .containsExactly(Achievement.FIRST_QUIZ);
        assertThat(Achievement.earned(new StudentStats(10, 0, 3, 0, 4)))
                .containsExactlyInAnyOrder(Achievement.FIRST_QUIZ, Achievement.QUIZZES_10, Achievement.STREAK_3);
    }

    @Test
    void cadaConquistaDaRecompensa() {
        for (Achievement a : Achievement.values()) {
            assertThat(a.rewardXp()).isEqualTo(25);
        }
    }
}
