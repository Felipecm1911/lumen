package br.com.lumen.content.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.lumen.content.domain.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {
    List<Lesson> findByModuleIdInOrderByPositionAscTitleAsc(Collection<UUID> moduleIds);

    @Query("select m.subjectId from Lesson l, CourseModule m where l.moduleId = m.id and l.id = ?1")
    UUID subjectIdOfLesson(UUID lessonId);

    /** [id da aula, título da aula, nome da disciplina], tudo numa consulta. */
    @Query("""
            select l.id, l.title, s.name from Lesson l, CourseModule m, Subject s
            where l.moduleId = m.id and m.subjectId = s.id and l.id in ?1
            """)
    List<Object[]> titlesWithSubject(Collection<UUID> lessonIds);

    /** [lessonId, melhor % de acerto] do aluno. SQL direto na tabela de tentativas: conteúdo não depende do pacote quiz. */
    @Query(value = """
            select a.lesson_id, max(a.correct_count * 100 / a.total) from quiz_attempt a
            where a.student_id = ?1 and a.submitted_at is not null and a.total > 0 and a.lesson_id in ?2
            group by a.lesson_id
            """, nativeQuery = true)
    List<Object[]> bestPercentByLesson(UUID studentId, Collection<UUID> lessonIds);
}
