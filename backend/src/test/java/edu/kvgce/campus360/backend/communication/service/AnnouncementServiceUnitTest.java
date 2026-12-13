package edu.kvgce.campus360.backend.communication.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import edu.kvgce.campus360.backend.communication.dto.AudienceTargetRequest;
import edu.kvgce.campus360.backend.communication.entity.AudienceType;
import edu.kvgce.campus360.backend.institution.entity.Department;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.repository.MentorAssignmentRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

class AnnouncementServiceUnitTest {

    private ScopeSecurityService scopeSecurityService;
    private SectionRepository sectionRepository;
    private MentorAssignmentRepository mentorAssignmentRepository;
    private AudienceResolverService audienceResolverService;

    @BeforeEach
    void setUp() {
        scopeSecurityService = mock(ScopeSecurityService.class);
        sectionRepository = mock(SectionRepository.class);
        mentorAssignmentRepository = mock(MentorAssignmentRepository.class);
        audienceResolverService = new AudienceResolverService(
                scopeSecurityService, sectionRepository, mentorAssignmentRepository, mock(JdbcTemplate.class));

        AuthenticatedUser mentor = new AuthenticatedUser(
                55L, "mentor1", "m@kvgce.local", "h", AccountStatus.ACTIVE, false, true,
                Set.of("MENTOR"), Set.of("ANNOUNCEMENT_PUBLISH_SCOPED"), List.of(), List.of()
        );
        when(scopeSecurityService.requireCurrentUser()).thenReturn(mentor);
        when(scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_COLLEGE")).thenReturn(false);
        when(scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_SCOPED")).thenReturn(true);
    }

    @Test
    void mentorCannotPublishCollegeWideAnnouncement() {
        List<AudienceTargetRequest> targets = List.of(
                new AudienceTargetRequest(AudienceType.ENTIRE_COLLEGE, null, null, null, null, null, false));
        assertThatThrownBy(() -> audienceResolverService.validateTargetAuthorization(targets))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void mentorCannotPublishToUnrelatedSection() {
        Department d = mock(Department.class);
        when(d.getId()).thenReturn(2L);
        Section unrelatedSection = mock(Section.class);
        when(unrelatedSection.getId()).thenReturn(99L);
        when(unrelatedSection.getDepartment()).thenReturn(d);
        when(sectionRepository.findById(99L)).thenReturn(Optional.of(unrelatedSection));
        when(mentorAssignmentRepository.findByMentorUserIdAndActiveTrue(55L)).thenReturn(List.of());

        List<AudienceTargetRequest> targets = List.of(
                new AudienceTargetRequest(AudienceType.SECTION, null, null, null, 99L, null, false));
        assertThatThrownBy(() -> audienceResolverService.validateTargetAuthorization(targets))
                .isInstanceOf(AccessDeniedException.class);
    }
}
