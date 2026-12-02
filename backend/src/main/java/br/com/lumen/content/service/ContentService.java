package br.com.lumen.content.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.lumen.content.api.ContentDtos.LessonDetail;
import br.com.lumen.content.api.ContentDtos.LessonRequest;
import br.com.lumen.content.api.ContentDtos.LessonSummary;
import br.com.lumen.content.api.ContentDtos.ModuleRequest;
import br.com.lumen.content.api.ContentDtos.ModuleView;
import br.com.lumen.content.ai.QuestionGenerator;
import br.com.lumen.content.api.ContentDtos.OptionRequest;
import br.com.lumen.content.api.ContentDtos.OptionView;
import br.com.lumen.shared.RateLimiter;
import br.com.lumen.content.api.ContentDtos.QuestionRequest;
import br.com.lumen.content.api.ContentDtos.QuestionView;
import br.com.lumen.content.api.ContentDtos.SubjectDetail;
import br.com.lumen.content.api.ContentDtos.SubjectRequest;
import br.com.lumen.content.api.ContentDtos.SubjectSummary;
import br.com.lumen.content.domain.CourseModule;
import br.com.lumen.content.domain.Lesson;
import br.com.lumen.content.domain.Question;
import br.com.lumen.content.domain.Subject;
import br.com.lumen.content.repository.LessonRepository;
import br.com.lumen.content.repository.ModuleRepository;
import br.com.lumen.content.repository.QuestionRepository;
import br.com.lumen.content.repository.SubjectRepository;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;
import br.com.lumen.shared.security.Role;

/**
 * Disciplinas → módulos → aulas → questões. Leitura: publicadas, ou do próprio professor, ou tudo para admin.
 * Escrita: o professor dono ou um admin. Itens que o usuário não pode ler respondem 404 (não revelam existência).
 */
@Service
public class ContentService {

    private final SubjectRepository subjects;
    private final ModuleRepository modules;
    private final LessonRepository lessons;
    private final QuestionRepository questions;
    private final QuestionGenerator generator;
    private final RateLimiter rateLimiter;

    ContentService(SubjectRepository subjects, ModuleRepository modules, LessonRepository lessons,
            QuestionRepository questions, QuestionGenerator generator, RateLimiter rateLimiter) {
        this.subjects = subjects;
        this.modules = modules;
        this.lessons = lessons;
        this.questions = questions;
        this.generator = generator;
        this.rateLimiter = rateLimiter;
    }

    // ---------- acesso ----------

    static boolean canEdit(Subject s, CurrentUser u) {
        return u.isAdmin() || (u.role() == Role.TEACHER && s.getOwnerId().equals(u.id()));
    }

    static boolean canRead(Subject s, CurrentUser u) {
        return s.isPublished() || canEdit(s, u);
    }

    /** Disciplina legível pelo usuário atual, ou 404. */
    public Subject readable(UUID subjectId) {
        Subject s = subjects.findById(subjectId).orElse(null);
        if (s == null || !canRead(s, CurrentUser.get())) {
            throw BusinessException.notFound("Disciplina não encontrada.");
        }
        return s;
    }

    private Subject editable(UUID subjectId) {
        Subject s = readable(subjectId);
        if (!canEdit(s, CurrentUser.get())) {
            throw BusinessException.forbidden("Só o professor da disciplina ou um administrador pode editar.");
        }
        return s;
    }

    public Lesson readableLesson(UUID lessonId) {
        Lesson l = lessons.findById(lessonId).orElseThrow(() -> BusinessException.notFound("Aula não encontrada."));
        readable(lessons.subjectIdOfLesson(lessonId));
        return l;
    }

    private Lesson editableLesson(UUID lessonId) {
        Lesson l = readableLesson(lessonId);
        editable(lessons.subjectIdOfLesson(lessonId));
        return l;
    }

    private CourseModule editableModule(UUID moduleId) {
        CourseModule m = modules.findById(moduleId).orElseThrow(() -> BusinessException.notFound("Módulo não encontrado."));
        editable(m.getSubjectId());
        return m;
    }

    // ---------- disciplinas ----------

    @Transactional(readOnly = true)
    public List<SubjectSummary> listSubjects() {
        CurrentUser u = CurrentUser.get();
        List<Subject> visible = subjects.findVisible(u.id(), u.isAdmin());
        Map<UUID, List<UUID>> lessonsBySubject = lessonIdsBySubject(visible.stream().map(Subject::getId).toList());
        List<UUID> allLessons = lessonsBySubject.values().stream().flatMap(List::stream).toList();
        Map<UUID, Integer> best = best(u.id(), allLessons);
        return visible.stream().map(s -> {
            List<UUID> ids = lessonsBySubject.getOrDefault(s.getId(), List.of());
            int done = (int) ids.stream().filter(id -> best.getOrDefault(id, 0) >= Lesson.PASS_PERCENT).count();
            return new SubjectSummary(s.getId(), s.getName(), s.getDescription(), s.getColor(), s.isPublished(),
                    canEdit(s, u), ids.size(), done);
        }).toList();
    }

    @Transactional(readOnly = true)
    public SubjectDetail subject(UUID id) {
        CurrentUser u = CurrentUser.get();
        Subject s = readable(id);
        List<CourseModule> mods = modules.findBySubjectIdOrderByPositionAscTitleAsc(id);
        List<Lesson> ls = mods.isEmpty() ? List.of()
                : lessons.findByModuleIdInOrderByPositionAscTitleAsc(mods.stream().map(CourseModule::getId).toList());
        List<UUID> lessonIds = ls.stream().map(Lesson::getId).toList();
        Map<UUID, Integer> best = best(u.id(), lessonIds);
        Map<UUID, Integer> counts = questionCounts(lessonIds);
        Map<UUID, List<LessonSummary>> byModule = ls.stream().collect(Collectors.groupingBy(Lesson::getModuleId,
                Collectors.mapping(l -> new LessonSummary(l.getId(), l.getTitle(), l.getPosition(),
                        counts.getOrDefault(l.getId(), 0), best.get(l.getId())), Collectors.toList())));
        List<ModuleView> views = mods.stream().map(m -> new ModuleView(m.getId(), m.getTitle(), m.getPosition(),
                byModule.getOrDefault(m.getId(), List.of()))).toList();
        return new SubjectDetail(s.getId(), s.getName(), s.getDescription(), s.getColor(), s.isPublished(),
                canEdit(s, u), views);
    }

    @Transactional
    public SubjectDetail createSubject(SubjectRequest req) {
        CurrentUser u = CurrentUser.get();
        if (!u.isStaff()) {
            throw BusinessException.forbidden("Só professores e administradores criam disciplinas.");
        }
        Subject s = new Subject(u.id());
        s.update(req.name(), req.description(), req.color(), req.published());
        subjects.saveAndFlush(s);
        return subject(s.getId());
    }

    @Transactional
    public SubjectDetail updateSubject(UUID id, SubjectRequest req) {
        editable(id).update(req.name(), req.description(), req.color(), req.published());
        subjects.flush();
        return subject(id);
    }

    @Transactional
    public void deleteSubject(UUID id) {
        subjects.delete(editable(id));
        subjects.flush(); // tentativas de alunos barram a exclusão (FK) → 409
    }

    // ---------- módulos ----------

    @Transactional
    public ModuleView createModule(UUID subjectId, ModuleRequest req) {
        editable(subjectId);
        CourseModule m = new CourseModule(subjectId);
        m.update(req.title(), req.position());
        modules.save(m);
        return new ModuleView(m.getId(), m.getTitle(), m.getPosition(), List.of());
    }

    @Transactional
    public ModuleView updateModule(UUID id, ModuleRequest req) {
        CourseModule m = editableModule(id);
        m.update(req.title(), req.position());
        return new ModuleView(m.getId(), m.getTitle(), m.getPosition(), List.of());
    }

    @Transactional
    public void deleteModule(UUID id) {
        modules.delete(editableModule(id));
        modules.flush();
    }

    // ---------- aulas ----------

    @Transactional(readOnly = true)
    public LessonDetail lesson(UUID id) {
        CurrentUser u = CurrentUser.get();
        Lesson l = readableLesson(id);
        Subject s = readable(lessons.subjectIdOfLesson(id));
        return new LessonDetail(l.getId(), l.getModuleId(), s.getId(), s.getName(), s.getColor(), l.getTitle(),
                l.getContent(), l.getPosition(), questionCounts(List.of(id)).getOrDefault(id, 0),
                best(u.id(), List.of(id)).get(id), canEdit(s, u));
    }

    @Transactional
    public LessonDetail createLesson(UUID moduleId, LessonRequest req) {
        editableModule(moduleId);
        Lesson l = new Lesson(moduleId);
        l.update(req.title(), req.content(), req.position());
        lessons.saveAndFlush(l);
        return lesson(l.getId());
    }

    @Transactional
    public LessonDetail updateLesson(UUID id, LessonRequest req) {
        editableLesson(id).update(req.title(), req.content(), req.position());
        lessons.flush();
        return lesson(id);
    }

    @Transactional
    public void deleteLesson(UUID id) {
        lessons.delete(editableLesson(id));
        lessons.flush();
    }

    // ---------- questões ----------

    @Transactional(readOnly = true)
    public List<QuestionView> questions(UUID lessonId) {
        editableLesson(lessonId);
        return questions.findByLessonIdAndArchivedFalseOrderByCreatedAt(lessonId).stream().map(ContentService::view).toList();
    }

    @Transactional
    public QuestionView createQuestion(UUID lessonId, QuestionRequest req) {
        editableLesson(lessonId);
        Question q = new Question(lessonId);
        apply(q, req);
        return view(questions.save(q));
    }

    @Transactional
    public QuestionView updateQuestion(UUID id, QuestionRequest req) {
        Question q = editableQuestion(id);
        apply(q, req);
        return view(q);
    }

    /** Arquiva: some dos quizzes, mas as respostas antigas continuam apontando para ela. */
    @Transactional
    public void archiveQuestion(UUID id) {
        editableQuestion(id).archive();
    }

    /**
     * Rascunhos de questões gerados pela IA a partir do texto da aula. Nada é salvo: o professor revisa e
     * adiciona as que quiser pelo fluxo normal. Sugestões fora das regras (uma correta, 2 a 6 alternativas,
     * tamanhos) são descartadas aqui, não confiadas ao modelo.
     */
    @Transactional(readOnly = true)
    public List<QuestionRequest> suggestQuestions(UUID lessonId, int count) {
        Lesson l = editableLesson(lessonId);
        if (l.getContent().isBlank()) {
            throw BusinessException.badRequest("Escreva o texto da aula antes de pedir sugestões.");
        }
        rateLimiter.hit("ai:" + CurrentUser.get().id(), 20, java.time.Duration.ofHours(1),
                "Limite de 20 pedidos de sugestão por hora atingido. Tente mais tarde.");
        List<String> existing = questions.findByLessonIdAndArchivedFalseOrderByCreatedAt(lessonId).stream()
                .map(Question::getStatement).toList();
        try {
            return generator.generate(l.getTitle(), l.getContent(), existing, Math.clamp(count, 1, 10)).stream()
                    .map(ContentService::toRequest).filter(java.util.Objects::nonNull).toList();
        } catch (QuestionGenerator.GenerationException e) {
            throw new BusinessException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        }
    }

    public boolean aiEnabled() {
        return generator.enabled();
    }

    static QuestionRequest toRequest(QuestionGenerator.SuggestedQuestion s) {
        if (s.statement() == null || s.statement().isBlank() || s.statement().length() > 1000 || s.difficulty() == null
                || s.options() == null || s.options().size() < 2 || s.options().size() > 6
                || s.options().stream().filter(QuestionGenerator.SuggestedOption::correct).count() != 1
                || s.options().stream().anyMatch(o -> o.text() == null || o.text().isBlank() || o.text().length() > 500)) {
            return null;
        }
        String explanation = s.explanation() == null ? "" : s.explanation().substring(0, Math.min(1000, s.explanation().length()));
        return new QuestionRequest(s.statement().trim(), s.difficulty(), explanation.trim(),
                s.options().stream().map(o -> new OptionRequest(o.text().trim(), o.correct())).toList());
    }

    private Question editableQuestion(UUID id) {
        Question q = questions.findById(id).filter(x -> !x.isArchived())
                .orElseThrow(() -> BusinessException.notFound("Questão não encontrada."));
        editableLesson(q.getLessonId());
        return q;
    }

    private static void apply(Question q, QuestionRequest req) {
        try {
            q.update(req.statement(), req.difficulty(), req.explanation(), req.hint(), req.kindOrDefault(),
                    req.options().stream().map(o -> new Question.OptionInput(o.text(), o.correct())).toList());
        } catch (IllegalArgumentException e) {
            throw BusinessException.badRequest(e.getMessage());
        }
    }

    private static QuestionView view(Question q) {
        return new QuestionView(q.getId(), q.getStatement(), q.getDifficulty(), q.getExplanation(),
                q.getOptions().stream().map(o -> new OptionView(o.getId(), o.getText(), o.isCorrect())).toList(),
                q.getKind(), q.getHint());
    }

    // ---------- auxiliares ----------

    private Map<UUID, List<UUID>> lessonIdsBySubject(List<UUID> subjectIds) {
        if (subjectIds.isEmpty()) return Map.of();
        Map<UUID, UUID> subjectOfModule = modules.findBySubjectIdIn(subjectIds).stream()
                .collect(Collectors.toMap(CourseModule::getId, CourseModule::getSubjectId));
        if (subjectOfModule.isEmpty()) return Map.of();
        Map<UUID, List<UUID>> result = new HashMap<>();
        for (Lesson l : lessons.findByModuleIdInOrderByPositionAscTitleAsc(subjectOfModule.keySet())) {
            result.computeIfAbsent(subjectOfModule.get(l.getModuleId()), k -> new ArrayList<>()).add(l.getId());
        }
        return result;
    }

    private Map<UUID, Integer> best(UUID studentId, List<UUID> lessonIds) {
        if (lessonIds.isEmpty()) return Map.of();
        return lessons.bestPercentByLesson(studentId, lessonIds).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> ((Number) r[1]).intValue()));
    }

    private Map<UUID, Integer> questionCounts(List<UUID> lessonIds) {
        if (lessonIds.isEmpty()) return Map.of();
        return questions.countByLesson(lessonIds).stream()
                .collect(Collectors.toMap(r -> (UUID) r[0], r -> ((Number) r[1]).intValue()));
    }
}
