package br.com.lumen.gamification.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Ligas semanais: cada aluno disputa com os da mesma liga. Ao fechar a semana, os 20% de cima (com XP) sobem e
 * os 20% de baixo descem; Bronze não cai, Diamante não sobe. Ninguém sobe e cai ao mesmo tempo.
 */
public final class LeagueRules {

    public enum Tier {
        BRONZE, PRATA, OURO, DIAMANTE;

        Tier up() { return this == DIAMANTE ? this : values()[ordinal() + 1]; }
        Tier down() { return this == BRONZE ? this : values()[ordinal() - 1]; }
    }

    /** XP do aluno na semana que fechou, na liga em que estava. */
    public record Standing(UUID studentId, Tier tier, long weekXp) {}

    private LeagueRules() {}

    /** Quantos sobem (e quantos descem) numa liga com n alunos: 20%, pelo menos 1 quando há alguém. */
    public static int promoteCount(int n) {
        return n == 0 ? 0 : Math.max(1, n / 5);
    }

    public static Map<UUID, Tier> next(List<Standing> closed) {
        Map<UUID, Tier> result = new HashMap<>();
        Map<Tier, List<Standing>> byTier = closed.stream().collect(Collectors.groupingBy(Standing::tier));
        byTier.forEach((tier, members) -> {
            // mais XP primeiro; empate decidido pelo id (o resultado não depende da ordem de leitura)
            List<Standing> sorted = new ArrayList<>(members);
            sorted.sort(Comparator.comparingLong(Standing::weekXp).reversed().thenComparing(Standing::studentId));
            int n = sorted.size();
            int up = tier == Tier.DIAMANTE ? 0 : promoteCount(n);
            int down = tier == Tier.BRONZE ? 0 : promoteCount(n);
            for (int i = 0; i < n; i++) {
                Standing s = sorted.get(i);
                boolean promoted = i < up && s.weekXp() > 0;
                boolean demoted = !promoted && (i >= n - down || (tier != Tier.BRONZE && s.weekXp() == 0));
                result.put(s.studentId(), promoted ? tier.up() : demoted ? tier.down() : tier);
            }
        });
        return result;
    }
}
