package br.com.lumen.quiz.api;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.quiz.api.QuizDtos.AttemptView;
import br.com.lumen.quiz.api.QuizDtos.HistoryItem;
import br.com.lumen.quiz.api.QuizDtos.Result;
import br.com.lumen.quiz.api.QuizDtos.Review;
import br.com.lumen.quiz.api.QuizDtos.SubmitRequest;
import br.com.lumen.quiz.service.QuizService;

@RestController
@RequestMapping("/api")
class QuizController {

    private final QuizService quiz;

    QuizController(QuizService quiz) {
        this.quiz = quiz;
    }

    @PostMapping("/lessons/{lessonId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    AttemptView start(@PathVariable UUID lessonId, @RequestParam(defaultValue = "false") boolean practice) {
        return quiz.start(lessonId, practice);
    }

    @PostMapping("/attempts/{id}/questions/{questionId}/hint")
    QuizDtos.Hint hint(@PathVariable UUID id, @PathVariable UUID questionId) {
        return quiz.hint(id, questionId);
    }

    @PostMapping("/review/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    AttemptView startReview() {
        return quiz.startReview();
    }

    @PostMapping("/attempts/{id}/submit")
    Result submit(@PathVariable UUID id, @Valid @RequestBody SubmitRequest req) {
        return quiz.submit(id, req.answers(), req.textsOrEmpty());
    }

    @GetMapping("/attempts/{id}")
    Review review(@PathVariable UUID id) {
        return quiz.review(id);
    }

    @GetMapping("/attempts")
    /** Mais recentes primeiro, 20 por página (page começa em 0). */
    List<HistoryItem> history(@RequestParam(required = false) UUID lessonId, @RequestParam(defaultValue = "0") int page) {
        return quiz.history(lessonId, page);
    }
}
