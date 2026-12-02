package br.com.lumen.quiz.service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.content.domain.Lesson;
import br.com.lumen.content.domain.Question;
import br.com.lumen.content.domain.QuestionKind;
import br.com.lumen.content.domain.QuestionOption;
import br.com.lumen.content.repository.LessonRepository;
import br.com.lumen.content.repository.QuestionRepository;
import br.com.lumen.content.service.ContentService;
import br.com.lumen.duel.DuelService;
import br.com.lumen.gamification.domain.GamificationRules;
import br.com.lumen.gamification.service.GamificationService;
import br.com.lumen.gamification.service.GamificationService.Source;
import br.com.lumen.gamification.service.GamificationService.Unlocked;
import br.com.lumen.quiz.api.QuizDtos.AchievementGain;
import br.com.lumen.quiz.api.QuizDtos.AttemptView;
import br.com.lumen.quiz.api.QuizDtos.Feedback;
import br.com.lumen.quiz.api.QuizDtos.Hint;
import br.com.lumen.quiz.api.QuizDtos.HistoryItem;
import br.com.lumen.quiz.api.QuizDtos.PublicOption;
import br.com.lumen.quiz.api.QuizDtos.PublicQuestion;
import br.com.lumen.quiz.api.QuizDtos.Result;
import br.com.lumen.quiz.api.QuizDtos.Review;
import br.com.lumen.quiz.domain.AttemptAnswer;
import br.com.lumen.quiz.domain.QuizAttempt;
import br.com.lumen.quiz.repository.AttemptAnswerRepository;
import br.com.lumen.quiz.repository.QuizAttemptRepository;
import br.com.lumen.review.ReviewService;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

@Service
public class QuizService {

    static final Duration ABANDONED_AFTER = Duration.ofDays(1);
    public static final String REVIEW_TITLE = "Revisão do dia";
    public static final int HISTORY_PAGE = 20;

    private final ContentService content;
    private final LessonRepository lessons;
    private final QuestionRepository questions;
    private final QuizAttemptRepository attempts;
    private final AttemptAnswerRepository answers;
    private final GamificationService gamification;
    private final ReviewService review;
    private final DuelService duels;

    QuizService(ContentService content, LessonRepository lessons,
            QuestionRepository questions, QuizAttemptRepository attempts, AttemptAnswerRepository answers,
            GamificationService gamification, ReviewService review, DuelService duels) {
        this.review = review;
        this.duels = duels;
        this.content = content;
        this.lessons = lessons;
        this.questions = questions;
        this.attempts = attempts;
        this.answers = answers;
        this.gamification = gamification;
    }

    /** Abre a tentativa e guarda quais questões foram servidas (em ordem embaralhada). practice = modo treino. */
    @Transactional
    public AttemptView start(UUID lessonId, boolean practice) {
        CurrentUser u = requireStudent();
        Lesson lesson = content.readableLesson(lessonId);
        List<Question> qs = questions.findByLessonIdAndArchivedFalseOrderByCreatedAt(lessonId);
        if (qs.isEmpty()) {
            throw BusinessException.badRequest("Esta aula ainda não tem questões.");
        }
        return open(u, lessonId, lesson.getTitle(), qs, practice);
    }

    /** Quiz com as questões vencidas da revisão espaçada (de várias aulas: a tentativa fica sem aula). */
    @Transactional
    public AttemptView startReview() {
        CurrentUser u = requireStudent();
        List<UUID> due = review.dueQuestions(u.id());
        if (due.isEmpty()) {
            throw BusinessException.badRequest("Nada para revisar hoje. Volte amanhã!");
        }
        return open(u, null, REVIEW_TITLE, questions.findAllById(due), false);
    }

    private static CurrentUser requireStudent() {
        CurrentUser u = CurrentUser.get();
        if (u.role() != Role.STUDENT) {
            throw BusinessException.forbidden("Quizzes valem pontos só para alunos. Use o banco de questões para revisar.");
        }
        return u;
    }

    private AttemptView open(CurrentUser u, UUID lessonId, String title, List<Question> served, boolean practice) {
        List<Question> qs = new ArrayList<>(served);
        Collections.shuffle(qs);
        QuizAttempt attempt = attempts.save(new QuizAttempt(u.id(), lessonId, qs.size(), practice));
        for (int i = 0; i < qs.size(); i++) {
            answers.save(new AttemptAnswer(attempt.getId(), qs.get(i).getId(), i));
        }
        return new AttemptView(attempt.getId(), lessonId, title, qs.stream().map(QuizService::publicView).toList(), practice);
    }

    private String titleOf(QuizAttempt a) {
        return a.getLessonId() == null ? REVIEW_TITLE : lessons.findById(a.getLessonId()).orElseThrow().getTitle();
    }

    /** Revela a dica de uma questão da tentativa aberta. Fica marcado: se acertar, a questão vale metade do XP. */
    @Transactional
    public Hint hint(UUID attemptId, UUID questionId) {
        QuizAttempt attempt = ownOpenAttempt(attemptId);
        AttemptAnswer row = answers.findByAttemptIdOrderByPosition(attempt.getId()).stream()
                .filter(r -> r.getQuestionId().equals(questionId)).findFirst()
                .orElseThrow(() -> BusinessException.notFound("Questão não faz parte desta tentativa."));
        Question q = questions.findById(questionId).orElseThrow();
        if (q.getHint().isBlank()) {
            throw BusinessException.notFound("Esta questão não tem dica.");
        }
        row.useHint();
        return new Hint(q.getHint());
    }

    private QuizAttempt ownOpenAttempt(UUID attemptId) {
        CurrentUser u = CurrentUser.get();
        QuizAttempt attempt = attempts.findForUpdate(attemptId)
                .filter(a -> a.getStudentId().equals(u.id()))
                .orElseThrow(() -> BusinessException.notFound("Tentativa não encontrada."));
        if (attempt.isSubmitted()) {
            throw BusinessException.conflict("Esta tentativa já foi enviada.");
        }
        return attempt;
    }

    /**
     * Corrige no servidor. Valida dono, envio único (com trava), conjunto exato de questões e que cada
     * alternativa pertence à sua questão. XP sai do livro-razão, então refazer não paga a mesma questão de novo.
     * Treino corrige e agenda a revisão, mas não paga nada nem conta para conquistas, desafio ou sequência.
     */
    @Transactional
    public Result submit(UUID attemptId, Map<UUID, UUID> chosen, Map<UUID, String> typed) {
        CurrentUser u = CurrentUser.get();
        QuizAttempt attempt = ownOpenAttempt(attemptId);
        List<AttemptAnswer> rows = answers.findByAttemptIdOrderByPosition(attemptId);
        Map<UUID, Question> byId = questionsById(rows);
        java.util.Set<UUID> sent = new java.util.HashSet<>(chosen.keySet());
        sent.addAll(typed.keySet());
        if (sent.size() != chosen.size() + typed.size()
                || !sent.equals(rows.stream().map(AttemptAnswer::getQuestionId).collect(Collectors.toSet()))) {
            throw BusinessException.badRequest("Responda todas as questões desta tentativa (e só elas).");
        }
        long levelBefore = gamification.totalXp(u.id());
        boolean paid = !attempt.isPractice();

        int correct = 0;
        int xpQuestions = 0;
        List<Feedback> feedback = new ArrayList<>();
        for (AttemptAnswer row : rows) {
            Question q = byId.get(row.getQuestionId());
            UUID optionId;
            String text;
            boolean ok;
            if (q.getKind() == QuestionKind.TEXT) {
                text = typed.get(q.getId());
                if (text == null) {
                    throw BusinessException.conflict("O quiz foi alterado pelo professor. Recomece a tentativa.");
                }
                text = text.trim();
                optionId = null;
                ok = q.accepts(text);
            } else {
                optionId = chosen.get(q.getId());
                UUID wanted = optionId;
                QuestionOption option = q.getOptions().stream().filter(o -> o.getId().equals(wanted)).findFirst()
                        .orElseThrow(() -> BusinessException.conflict("O quiz foi alterado pelo professor. Recomece a tentativa."));
                text = option.getText();
                ok = q.correctOption().getId().equals(optionId);
            }
            row.answer(optionId, text, ok);
            int xp = 0;
            if (ok) {
                correct++;
                if (paid) {
                    xp = gamification.award(u.id(), Source.QUESTION, q.getId().toString(),
                            GamificationRules.xpFor(q.getDifficulty(), row.isHintUsed()));
                    xpQuestions += xp;
                }
            }
            feedback.add(feedback(q, optionId, text, ok, xp, row.isHintUsed()));
        }
        boolean isReview = attempt.getLessonId() == null;
        // bônus de gabarito é por aula; a revisão paga um bônus fixo uma vez por dia
        int perfect = paid && !isReview && correct == rows.size()
                ? gamification.award(u.id(), Source.PERFECT, attempt.getLessonId().toString(), GamificationRules.PERFECT_BONUS_XP)
                : 0;
        int reviewXp = isReview ? gamification.award(u.id(), Source.REVIEW, review.todayKey(), ReviewService.DAILY_XP) : 0;
        review.record(u.id(), rows.stream().collect(Collectors.toMap(AttemptAnswer::getQuestionId, AttemptAnswer::getCorrect)));
        attempt.submit(correct, xpQuestions + perfect + reviewXp);
        attempts.flush(); // a avaliação de conquistas lê esta tentativa via SQL

        if (paid && !isReview) {
            // duelos abertos nesta aula: se o outro já respondeu e venceu, a conquista dele é avaliada agora
            duels.recordAttempt(u.id(), attempt.getLessonId(), attemptId).stream()
                    .filter(winner -> !winner.equals(u.id())).forEach(gamification::evaluate);
        }
        List<Unlocked> unlocked = paid ? gamification.evaluate(u.id()) : List.of();
        int rewards = reviewXp + unlocked.stream().mapToInt(Unlocked::xp).sum();
        long total = gamification.totalXp(u.id());
        return new Result(attemptId, attempt.getLessonId(), titleOf(attempt), correct, rows.size(), attempt.percent(),
                attempt.percent() >= Lesson.PASS_PERCENT, xpQuestions, perfect, rewards,
                GamificationRules.levelFor(levelBefore), GamificationRules.levelFor(total), total,
                unlocked.stream().filter(x -> x.achievement() != null)
                        .map(x -> new AchievementGain(x.achievement().name(), x.achievement().title(),
                                x.achievement().icon(), x.xp()))
                        .toList(),
                unlocked.stream().anyMatch(x -> x.achievement() == null), feedback, attempt.isPractice());
    }

    @Transactional(readOnly = true)
    public Review review(UUID attemptId) {
        CurrentUser u = CurrentUser.get();
        QuizAttempt a = attempts.findById(attemptId)
                .filter(x -> x.getStudentId().equals(u.id()) && x.isSubmitted())
                .orElseThrow(() -> BusinessException.notFound("Tentativa não encontrada."));
        List<AttemptAnswer> rows = answers.findByAttemptIdOrderByPosition(attemptId);
        Map<UUID, Question> byId = questionsById(rows);
        List<Feedback> fb = rows.stream().map(r -> feedback(byId.get(r.getQuestionId()), r.getChosenOptionId(),
                r.getChosenText(), Boolean.TRUE.equals(r.getCorrect()), 0, r.isHintUsed())).toList();
        return new Review(a.getId(), a.getLessonId(), titleOf(a), a.getCorrectCount(), a.getTotal(), a.percent(),
                Objects.requireNonNullElse(a.getXpAwarded(), 0), a.getSubmittedAt(), fb, a.isPractice());
    }

    @Transactional(readOnly = true)
    public List<HistoryItem> history(UUID lessonId, int page) {
        CurrentUser u = CurrentUser.get();
        List<QuizAttempt> list = attempts.history(u.id(), lessonId, PageRequest.of(Math.max(0, page), HISTORY_PAGE));
        List<UUID> lessonIds = list.stream().map(QuizAttempt::getLessonId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, Object[]> titles = lessonIds.isEmpty() ? Map.of() : lessons.titlesWithSubject(lessonIds).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], Function.identity()));
        Object[] reviewRow = {null, REVIEW_TITLE, "Várias disciplinas"};
        return list.stream().map(a -> {
            Object[] t = a.getLessonId() == null ? reviewRow : titles.get(a.getLessonId());
            return new HistoryItem(a.getId(), a.getLessonId(), (String) t[1], (String) t[2], a.getCorrectCount(),
                    a.getTotal(), a.percent(), Objects.requireNonNullElse(a.getXpAwarded(), 0), a.getSubmittedAt(),
                    a.isPractice());
        }).toList();
    }

    /** Quizzes abertos e abandonados não se acumulam nem impedem o professor de apagar a aula. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    @Transactional
    public int purgeAbandoned() {
        return attempts.deleteOpenBefore(Instant.now().minus(ABANDONED_AFTER));
    }

    private Map<UUID, Question> questionsById(List<AttemptAnswer> rows) {
        return questions.findAllById(rows.stream().map(AttemptAnswer::getQuestionId).toList()).stream()
                .collect(Collectors.toMap(Question::getId, Function.identity()));
    }

    private static Feedback feedback(Question q, UUID chosen, String chosenText, boolean ok, int xp, boolean hintUsed) {
        return new Feedback(q.getId(), q.getStatement(), q.getDifficulty(), chosen, chosenText, q.correctOption().getId(), ok,
                q.getExplanation(), xp, options(q), q.getKind(), hintUsed);
    }

    /** Lacuna não mostra as respostas aceitas antes do envio, claro. */
    private static PublicQuestion publicView(Question q) {
        return new PublicQuestion(q.getId(), q.getStatement(), q.getDifficulty(),
                q.getKind() == QuestionKind.TEXT ? List.of() : options(q), q.getKind(), !q.getHint().isBlank());
    }

    private static List<PublicOption> options(Question q) {
        return q.getOptions().stream().map((QuestionOption o) -> new PublicOption(o.getId(), o.getText())).toList();
    }
}
