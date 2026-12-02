package br.com.lumen.gamification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import br.com.lumen.gamification.domain.LeagueRules;
import br.com.lumen.gamification.domain.LeagueRules.Standing;
import br.com.lumen.gamification.domain.LeagueRules.Tier;

class LeagueRulesTest {

    static UUID id(int n) {
        return new UUID(0, n);
    }

    /** n alunos na mesma liga com XP n, n-1, ..., 1 (o aluno 1 tem mais XP). */
    static List<Standing> league(Tier tier, int n) {
        return IntStream.rangeClosed(1, n).mapToObj(i -> new Standing(id(i), tier, n - i + 1)).toList();
    }

    @Test
    void sobemOs20PorCentoDeCimaECaemOs20PorCentoDeBaixo() {
        Map<UUID, Tier> next = LeagueRules.next(league(Tier.PRATA, 10));
        assertThat(next.get(id(1))).isEqualTo(Tier.OURO);
        assertThat(next.get(id(2))).isEqualTo(Tier.OURO);
        assertThat(next.get(id(3))).isEqualTo(Tier.PRATA);
        assertThat(next.get(id(8))).isEqualTo(Tier.PRATA);
        assertThat(next.get(id(9))).isEqualTo(Tier.BRONZE);
        assertThat(next.get(id(10))).isEqualTo(Tier.BRONZE);
    }

    @Test
    void bronzeNaoCaiEDiamanteNaoSobe() {
        assertThat(LeagueRules.next(league(Tier.BRONZE, 5)).get(id(5))).isEqualTo(Tier.BRONZE);
        assertThat(LeagueRules.next(league(Tier.DIAMANTE, 5)).get(id(1))).isEqualTo(Tier.DIAMANTE);
    }

    @Test
    void quemNaoGanhouXpNaoSobeEQuemFicouSemXpForaDoBronzeCai() {
        List<Standing> s = List.of(new Standing(id(1), Tier.PRATA, 0), new Standing(id(2), Tier.PRATA, 0),
                new Standing(id(3), Tier.PRATA, 0));
        Map<UUID, Tier> next = LeagueRules.next(s);
        assertThat(next.values()).doesNotContain(Tier.OURO).contains(Tier.BRONZE);
    }

    @Test
    void sozinhoNaLigaComXpSobePeloMenosUm() {
        assertThat(LeagueRules.next(List.of(new Standing(id(1), Tier.BRONZE, 40))).get(id(1))).isEqualTo(Tier.PRATA);
    }

    @Test
    void ninguemSobeECaiAoMesmoTempo() {
        // 2 alunos: um sobe (o de mais XP), o outro cai; nunca os dois para o mesmo lado
        Map<UUID, Tier> next = LeagueRules.next(league(Tier.OURO, 2));
        assertThat(next.get(id(1))).isEqualTo(Tier.DIAMANTE);
        assertThat(next.get(id(2))).isEqualTo(Tier.PRATA);
    }

    @Test
    void empateDecidePeloIdParaSerDeterministico() {
        List<Standing> s = List.of(new Standing(id(2), Tier.BRONZE, 10), new Standing(id(1), Tier.BRONZE, 10),
                new Standing(id(3), Tier.BRONZE, 1), new Standing(id(4), Tier.BRONZE, 1), new Standing(id(5), Tier.BRONZE, 1));
        assertThat(LeagueRules.next(s).get(id(1))).isEqualTo(Tier.PRATA);
        assertThat(LeagueRules.next(s).get(id(2))).isEqualTo(Tier.BRONZE);
    }

    @Test
    void zonaDeSubidaEQuedaParaATela() {
        assertThat(LeagueRules.promoteCount(10)).isEqualTo(2);
        assertThat(LeagueRules.promoteCount(3)).isEqualTo(1);
        assertThat(LeagueRules.promoteCount(0)).isZero();
    }
}
