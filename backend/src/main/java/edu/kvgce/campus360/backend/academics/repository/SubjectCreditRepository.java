package edu.kvgce.campus360.backend.academics.repository;

import edu.kvgce.campus360.backend.academics.entity.SubjectCredit;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubjectCreditRepository extends JpaRepository<SubjectCredit, Long> {
    Optional<SubjectCredit> findBySubjectIdAndSchemeVersionId(Long subjectId, Long schemeVersionId);
    List<SubjectCredit> findBySchemeVersionId(Long schemeVersionId);
}
