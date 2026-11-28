package br.com.lumen.content.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.lumen.content.domain.Subject;

public interface SubjectRepository extends JpaRepository<Subject, UUID> {
    @Query("select s from Subject s where s.published = true or s.ownerId = ?1 or ?2 = true order by s.name")
    List<Subject> findVisible(UUID userId, boolean all);
}
