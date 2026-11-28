package br.com.lumen.content.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.lumen.content.domain.CourseModule;

public interface ModuleRepository extends JpaRepository<CourseModule, UUID> {
    List<CourseModule> findBySubjectIdOrderByPositionAscTitleAsc(UUID subjectId);

    List<CourseModule> findBySubjectIdIn(Collection<UUID> subjectIds);
}
