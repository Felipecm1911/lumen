package br.com.lumen.content.api;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.content.api.ContentDtos.LessonDetail;
import br.com.lumen.content.api.ContentDtos.LessonRequest;
import br.com.lumen.content.api.ContentDtos.ModuleRequest;
import br.com.lumen.content.api.ContentDtos.ModuleView;
import br.com.lumen.content.api.ContentDtos.QuestionRequest;
import br.com.lumen.content.api.ContentDtos.QuestionView;
import br.com.lumen.content.api.ContentDtos.SubjectDetail;
import br.com.lumen.content.api.ContentDtos.SubjectRequest;
import br.com.lumen.content.api.ContentDtos.SubjectSummary;
import br.com.lumen.content.service.ContentService;

@RestController
@RequestMapping("/api")
class ContentController {

    private final ContentService content;

    ContentController(ContentService content) {
        this.content = content;
    }

    @GetMapping("/subjects")
    List<SubjectSummary> subjects() {
        return content.listSubjects();
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    SubjectDetail createSubject(@Valid @RequestBody SubjectRequest req) {
        return content.createSubject(req);
    }

    @GetMapping("/subjects/{id}")
    SubjectDetail subject(@PathVariable UUID id) {
        return content.subject(id);
    }

    @PutMapping("/subjects/{id}")
    SubjectDetail updateSubject(@PathVariable UUID id, @Valid @RequestBody SubjectRequest req) {
        return content.updateSubject(id, req);
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSubject(@PathVariable UUID id) {
        content.deleteSubject(id);
    }

    @PostMapping("/subjects/{id}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    ModuleView createModule(@PathVariable UUID id, @Valid @RequestBody ModuleRequest req) {
        return content.createModule(id, req);
    }

    @PutMapping("/modules/{id}")
    ModuleView updateModule(@PathVariable UUID id, @Valid @RequestBody ModuleRequest req) {
        return content.updateModule(id, req);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteModule(@PathVariable UUID id) {
        content.deleteModule(id);
    }

    @PostMapping("/modules/{id}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    LessonDetail createLesson(@PathVariable UUID id, @Valid @RequestBody LessonRequest req) {
        return content.createLesson(id, req);
    }

    @GetMapping("/lessons/{id}")
    LessonDetail lesson(@PathVariable UUID id) {
        return content.lesson(id);
    }

    @PutMapping("/lessons/{id}")
    LessonDetail updateLesson(@PathVariable UUID id, @Valid @RequestBody LessonRequest req) {
        return content.updateLesson(id, req);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteLesson(@PathVariable UUID id) {
        content.deleteLesson(id);
    }

    /** Banco de questões da aula, com gabarito: só para quem edita. */
    @GetMapping("/lessons/{id}/questions")
    List<QuestionView> questions(@PathVariable UUID id) {
        return content.questions(id);
    }

    @PostMapping("/lessons/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    QuestionView createQuestion(@PathVariable UUID id, @Valid @RequestBody QuestionRequest req) {
        return content.createQuestion(id, req);
    }

    /** Rascunhos gerados pela IA a partir do texto da aula; nada é salvo até o professor adicionar. */
    @PostMapping("/lessons/{id}/questions/suggestions")
    List<QuestionRequest> suggestQuestions(@PathVariable UUID id, @RequestParam(defaultValue = "5") int count) {
        return content.suggestQuestions(id, count);
    }

    /** Recursos opcionais ligados neste servidor (o frontend esconde o que estiver desligado). */
    @GetMapping("/features")
    java.util.Map<String, Boolean> features() {
        return java.util.Map.of("aiQuestions", content.aiEnabled());
    }

    @PutMapping("/questions/{id}")
    QuestionView updateQuestion(@PathVariable UUID id, @Valid @RequestBody QuestionRequest req) {
        return content.updateQuestion(id, req);
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archiveQuestion(@PathVariable UUID id) {
        content.archiveQuestion(id);
    }
}
