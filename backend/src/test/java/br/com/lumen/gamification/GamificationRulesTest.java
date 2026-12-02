package br.com.lumen.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import br.com.lumen.content.domain.Difficulty;
import br.com.lumen.gamification.domain.GamificationRules;
import br.com.lumen.gamification.domain.WeeklyChallenge;

class GamificationRulesTest {

    @Test
    void xpPorDificuldade() {
        assertThat(GamificationRules.xpFor(Difficulty.EASY)).isEqualTo(10);
        assertThat(GamificationRules.xpFor(Difficulty.MEDIUM)).isEqualTo(20);
        assertThat(GamificationRules.xpFor(Difficulty.HARD)).isEqualTo(30);
    }

    @Test
    void dicaCustaMetadeDoXp() {
        assertThat(GamificationRules.xpFor(Difficulty.EASY, true)).isEqualTo(5);
        assertThat(GamificationRules.xpFor(Difficulty.MEDIUM, true)).isEqualTo(10);
        assertThat(GamificationRules.xpFor(Difficulty.HARD, true)).isEqualTo(15);
        assertThat(GamificationRules.xpFor(Difficulty.HARD, false)).isEqualTo(30);
    }

    @ParameterizedTest
    @CsvSource({ "0,1", "99,1", "100,2", "299,2", "300,3", "600,4", "999,4", "1000,5", "4500,10" })
    void nivelPorXp(long xp, int level) {
        assertThat(GamificationRules.levelFor(xp)).isEqualTo(level);
    }

    @Test
    void xpNegativoFicaNoNivel1() {
        assertThat(GamificationRules.levelFor(-5)).isEqualTo(1);
    }

    @Test
    void inicioDeCadaNivel() {
        assertThat(GamificationRules.xpForLevel(1)).isZero();
        assertThat(GamificationRules.xpForLevel(2)).isEqualTo(100);
        assertThat(GamificationRules.xpForLevel(5)).isEqualTo(1000);
    }

    @Test
    void sequenciaContaDiasSeguidosAteHoje() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streak(Set.of(hoje, hoje.minusDays(1), hoje.minusDays(2)), hoje)).isEqualTo(3);
    }

    @Test
    void sequenciaAindaValeSeEstudouOntemMasNaoHoje() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streak(Set.of(hoje.minusDays(1), hoje.minusDays(2)), hoje)).isEqualTo(2);
    }

    @Test
    void sequenciaQuebraComDiaVazio() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streak(Set.of(hoje, hoje.minusDays(2), hoje.minusDays(3)), hoje)).isEqualTo(1);
        assertThat(GamificationRules.streak(Set.of(hoje.minusDays(2)), hoje)).isZero();
        assertThat(GamificationRules.streak(Set.of(), hoje)).isZero();
    }

    /** Dias seguidos de estudo terminando em `last` (inclusive). */
    private static Set<LocalDate> run(LocalDate last, int days) {
        Set<LocalDate> s = new java.util.HashSet<>();
        for (int i = 0; i < days; i++) s.add(last.minusDays(i));
        return s;
    }

    @Test
    void seteDiasSeguidosDaoUmEscudo() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streakWithShields(run(hoje, 6), hoje)).isEqualTo(new GamificationRules.Streak(6, 0));
        assertThat(GamificationRules.streakWithShields(run(hoje, 7), hoje)).isEqualTo(new GamificationRules.Streak(7, 1));
        assertThat(GamificationRules.streakWithShields(run(hoje, 14), hoje)).isEqualTo(new GamificationRules.Streak(14, 2));
    }

    @Test
    void escudoSalvaUmDiaPerdido() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        // 7 dias, falta anteontem, estuda ontem e hoje: o escudo cobre a falta e a sequência segue (dia coberto não soma)
        Set<LocalDate> days = run(hoje.minusDays(3), 7);
        days.add(hoje.minusDays(1));
        days.add(hoje);
        assertThat(GamificationRules.streakWithShields(days, hoje)).isEqualTo(new GamificationRules.Streak(9, 0));
    }

    @Test
    void semEscudoAFaltaQuebraASequencia() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        Set<LocalDate> days = run(hoje.minusDays(3), 6);
        days.add(hoje);
        assertThat(GamificationRules.streakWithShields(days, hoje)).isEqualTo(new GamificationRules.Streak(1, 0));
    }

    @Test
    void doisDiasPerdidosGastamDoisEscudosOuQuebram() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        Set<LocalDate> doisEscudos = run(hoje.minusDays(3), 14);
        doisEscudos.add(hoje);
        assertThat(GamificationRules.streakWithShields(doisEscudos, hoje)).isEqualTo(new GamificationRules.Streak(15, 0));
        Set<LocalDate> umEscudo = run(hoje.minusDays(3), 7);
        umEscudo.add(hoje);
        assertThat(GamificationRules.streakWithShields(umEscudo, hoje)).isEqualTo(new GamificationRules.Streak(1, 0));
    }

    @Test
    void escudosNaoPassamDeDois() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streakWithShields(run(hoje, 30), hoje).shields()).isEqualTo(2);
    }

    @Test
    void hojeSemEstudoAindaNaoGastaEscudo() {
        LocalDate hoje = LocalDate.of(2026, 11, 27);
        assertThat(GamificationRules.streakWithShields(run(hoje.minusDays(1), 7), hoje)).isEqualTo(new GamificationRules.Streak(7, 1));
    }

    @Test
    void desafioSemanalEhIgualParaTodosNaMesmaSemana() {
        LocalDate segunda = LocalDate.of(2026, 11, 23);
        WeeklyChallenge a = GamificationRules.challengeFor(segunda);
        WeeklyChallenge b = GamificationRules.challengeFor(segunda.plusDays(6)); // domingo
        assertThat(a).isEqualTo(b);
        assertThat(a.weekStart()).isEqualTo(segunda);
        assertThat(a.target()).isPositive();
    }

    @Test
    void desafioMudaEntreSemanas() {
        LocalDate d = LocalDate.of(2026, 1, 5);
        var tipos = new java.util.HashSet<WeeklyChallenge.Kind>();
        for (int i = 0; i < 6; i++) {
            tipos.add(GamificationRules.challengeFor(d.plusWeeks(i)).kind());
        }
        assertThat(tipos).hasSize(WeeklyChallenge.Kind.values().length);
    }

    @Test
    void chaveDaSemanaUsaSemanaIso() {
        assertThat(GamificationRules.challengeFor(LocalDate.of(2026, 11, 27)).key()).isEqualTo("2026-W48");
    }
}
