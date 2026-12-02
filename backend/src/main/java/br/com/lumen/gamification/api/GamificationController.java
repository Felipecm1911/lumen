package br.com.lumen.gamification.api;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.classes.ClassService;
import br.com.lumen.gamification.domain.Achievement;
import br.com.lumen.gamification.domain.WeeklyChallenge;
import br.com.lumen.gamification.service.GamificationService;
import br.com.lumen.gamification.service.LeagueService;
import br.com.lumen.gamification.service.RankingService;
import br.com.lumen.gamification.service.RankingService.Ranking;
import br.com.lumen.shared.security.CurrentUser;

@RestController
class GamificationController {

    record AchievementView(String code, String title, String description, String icon, int rewardXp,
            Instant unlockedAt) {}

    record ChallengeView(String key, String title, int target, int progress, boolean completed, int rewardXp) {}

    record ProgressResponse(long xp, int level, long levelStartXp, long nextLevelXp, int streak, int streakShields, long weekXp,
            int weeklyGoal, long quizzesThisWeek, ChallengeView challenge, List<AchievementView> achievements) {}

    private final GamificationService gamification;
    private final RankingService ranking;
    private final ClassService classes;
    private final LeagueService leagues;

    GamificationController(GamificationService gamification, RankingService ranking, ClassService classes,
            LeagueService leagues) {
        this.gamification = gamification;
        this.ranking = ranking;
        this.classes = classes;
        this.leagues = leagues;
    }

    @GetMapping("/api/me/progress")
    ProgressResponse progress() {
        var p = gamification.profile(CurrentUser.get().id());
        WeeklyChallenge c = p.challenge().challenge();
        return new ProgressResponse(p.xp(), p.level(), p.levelStartXp(), p.nextLevelXp(), p.streak(), p.streakShields(), p.weekXp(),
                p.weeklyGoal(), p.quizzesThisWeek(),
                new ChallengeView(c.key(), c.title(), c.target(), p.challenge().progress(), p.challenge().completed(),
                        WeeklyChallenge.REWARD_XP),
                Arrays.stream(Achievement.values()).map(a -> new AchievementView(a.name(), a.title(), a.description(),
                        a.icon(), a.rewardXp(), p.achievements().get(a))).toList());
    }

    /** Liga semanal do aluno (204 para quem não é aluno). */
    @GetMapping("/api/league")
    org.springframework.http.ResponseEntity<LeagueService.League> league() {
        var mine = leagues.mine();
        return mine == null ? org.springframework.http.ResponseEntity.noContent().build() : org.springframework.http.ResponseEntity.ok(mine);
    }

    @GetMapping("/api/ranking")
    Ranking ranking(@RequestParam(defaultValue = "week") String period, @RequestParam(required = false) UUID classId) {
        if (classId != null) {
            classes.requireVisible(classId);
        }
        return ranking.ranking("all".equals(period), classId);
    }
}
