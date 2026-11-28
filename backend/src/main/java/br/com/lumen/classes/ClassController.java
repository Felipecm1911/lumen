package br.com.lumen.classes;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.lumen.classes.AssignmentService.ClassAssignment;
import br.com.lumen.classes.AssignmentService.MyAssignment;
import br.com.lumen.classes.ClassService.ClassView;
import br.com.lumen.classes.ClassService.Member;

@RestController
@RequestMapping("/api/classes")
class ClassController {

    record CreateRequest(@NotBlank @Size(max = 120) String name) {}

    record JoinRequest(@NotBlank @Size(max = 20) String code) {}

    record AssignRequest(@NotNull UUID lessonId, @NotNull LocalDate dueOn) {}

    private final ClassService classes;
    private final AssignmentService assignments;

    ClassController(ClassService classes, AssignmentService assignments) {
        this.classes = classes;
        this.assignments = assignments;
    }

    @PostMapping("/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    ClassAssignment assign(@PathVariable UUID id, @Valid @RequestBody AssignRequest req) {
        return assignments.create(id, req.lessonId(), req.dueOn());
    }

    @GetMapping("/{id}/assignments")
    List<ClassAssignment> assignments(@PathVariable UUID id) {
        return assignments.forClass(id);
    }

    @DeleteMapping("/assignments/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unassign(@PathVariable UUID assignmentId) {
        assignments.delete(assignmentId);
    }

    @GetMapping("/assignments/mine")
    List<MyAssignment> myAssignments() {
        return assignments.mine();
    }

    @GetMapping
    List<ClassView> list() {
        return classes.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClassView create(@Valid @RequestBody CreateRequest req) {
        return classes.create(req.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        classes.delete(id);
    }

    @GetMapping("/{id}/members")
    List<Member> members(@PathVariable UUID id) {
        return classes.members(id);
    }

    @DeleteMapping("/{id}/members/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(@PathVariable UUID id, @PathVariable UUID studentId) {
        classes.removeMember(id, studentId);
    }

    @PostMapping("/join")
    ClassView join(@Valid @RequestBody JoinRequest req) {
        return classes.join(req.code());
    }
}
