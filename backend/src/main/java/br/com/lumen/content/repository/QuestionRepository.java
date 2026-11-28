package br.com.lumen.content.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.lumen.content.domain.Question;

public interface QuestionRepository extends JpaRepository<Question, UUID> {
    List<Question> findByLessonIdAndArchivedFalseOrderByCreatedAt(UUID lessonId);

    @Query("select q.lessonId, count(q) from Question q where q.archived = false and q.lessonId in ?1 group by q.lessonId")
    List<Object[]> countByLesson(Collection<UUID> lessonIds);
}
