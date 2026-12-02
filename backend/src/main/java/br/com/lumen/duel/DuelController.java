package br.com.lumen.duel;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.duel.DuelService.DuelView;
import br.com.lumen.duel.DuelService.Opponent;

@RestController
@RequestMapping("/api/duels")
class DuelController {

    record ChallengeRequest(@NotNull UUID opponentId, @NotNull UUID lessonId) {}

    private final DuelService duels;

    DuelController(DuelService duels) {
        this.duels = duels;
    }

    @GetMapping
    List<DuelView> mine() {
        return duels.mine();
    }

    @GetMapping("/opponents")
    List<Opponent> opponents() {
        return duels.opponents();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    DuelView challenge(@Valid @RequestBody ChallengeRequest req) {
        return duels.challenge(req.opponentId(), req.lessonId());
    }
}
