package edu.kvgce.campus360.backend.communication.service;

import edu.kvgce.campus360.backend.common.exception.ApiException;
import edu.kvgce.campus360.backend.communication.dto.AudienceTargetRequest;
import edu.kvgce.campus360.backend.communication.entity.AudienceType;
import edu.kvgce.campus360.backend.institution.entity.Section;
import edu.kvgce.campus360.backend.institution.repository.SectionRepository;
import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import edu.kvgce.campus360.backend.student.repository.MentorAssignmentRepository;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class AudienceResolverService {

    private static final Set<AudienceType> COLLEGE_WIDE_TYPES = EnumSet.of(
            AudienceType.ENTIRE_COLLEGE,
            AudienceType.PRINCIPAL_ADMIN,
            AudienceType.ALL_STAFF,
            AudienceType.ALL_FACULTY,
            AudienceType.ALL_PARENTS,
            AudienceType.HOSTEL_RESIDENTS,
            AudienceType.BOYS_HOSTEL,
            AudienceType.GIRLS_HOSTEL,
            AudienceType.EXAMINATION_USERS,
            AudienceType.PLACEMENT_USERS,
            AudienceType.SPORTS_PARTICIPANTS
    );

    private static final Set<AudienceType> DEPARTMENT_WIDE_TYPES = EnumSet.of(
            AudienceType.DEPARTMENT,
            AudienceType.DEPARTMENT_YEAR,
            AudienceType.DEPARTMENT_SEMESTER,
            AudienceType.DEPARTMENT_CLASS
    );

    private final ScopeSecurityService scopeSecurityService;
    private final SectionRepository sectionRepository;
    private final MentorAssignmentRepository mentorAssignmentRepository;
    private final JdbcTemplate jdbcTemplate;

    public AudienceResolverService(
            ScopeSecurityService scopeSecurityService,
            SectionRepository sectionRepository,
            MentorAssignmentRepository mentorAssignmentRepository,
            JdbcTemplate jdbcTemplate
    ) {
        this.scopeSecurityService = scopeSecurityService;
        this.sectionRepository = sectionRepository;
        this.mentorAssignmentRepository = mentorAssignmentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void validateTargetAuthorization(List<AudienceTargetRequest> targets) {
        AuthenticatedUser actor = scopeSecurityService.requireCurrentUser();
        boolean canCollege = scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_COLLEGE");
        if (canCollege) {
            return;
        }
        if (!scopeSecurityService.has("ANNOUNCEMENT_PUBLISH_SCOPED")) {
            throw new AccessDeniedException("Not authorized to publish announcements");
        }

        for (AudienceTargetRequest target : targets) {
            AudienceType type = target.audienceType();
            if (COLLEGE_WIDE_TYPES.contains(type)) {
                throw new AccessDeniedException("College-wide announcement audience requires ANNOUNCEMENT_PUBLISH_COLLEGE: " + type);
            }
            if (DEPARTMENT_WIDE_TYPES.contains(type)) {
                if (target.departmentId() == null || !scopeSecurityService.canAccessDepartment(target.departmentId())) {
                    throw new AccessDeniedException("Not authorized to announce to department " + target.departmentId());
                }
                if (!scopeSecurityService.hasRole("HOD") && !scopeSecurityService.hasRole("DEAN_ACADEMICS")) {
                    throw new AccessDeniedException("Only HOD/Dean/College admin can publish department-wide announcements");
                }
                continue;
            }
            if (type == AudienceType.SECTION) {
                if (target.sectionId() == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "SECTION_ID_REQUIRED", "sectionId is required for SECTION audience");
                }
                Section sec = sectionRepository.findById(target.sectionId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SECTION_NOT_FOUND", "Section not found"));
                if (scopeSecurityService.hasRole("HOD") && scopeSecurityService.canAccessDepartment(sec.getDepartment().getId())) {
                    continue;
                }
                boolean mentorOwnsSection = mentorAssignmentRepository.findByMentorUserIdAndActiveTrue(actor.getUserId())
                        .stream().anyMatch(ma -> ma.getSection() != null && ma.getSection().getId().equals(sec.getId()));
                if (!mentorOwnsSection) {
                    throw new AccessDeniedException("Mentor cannot publish announcement to unrelated section " + sec.getId());
                }
                continue;
            }
            if (type == AudienceType.INDIVIDUAL_STUDENT || type == AudienceType.STUDENT_GROUP) {
                if (target.targetUserId() == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "TARGET_USER_REQUIRED", "targetUserId is required");
                }
                if (scopeSecurityService.hasRole("HOD")) {
                    continue;
                }
                boolean isMentee = mentorAssignmentRepository.findByMentorUserIdAndActiveTrue(actor.getUserId())
                        .stream().anyMatch(ma -> ma.getStudent().getUser() != null
                                && ma.getStudent().getUser().getId().equals(target.targetUserId()));
                if (!isMentee) {
                    throw new AccessDeniedException("Not authorized to announce to non-mentee user " + target.targetUserId());
                }
            }
        }
    }

    public Set<Long> resolveRecipientUserIds(Long collegeId, List<AudienceTargetRequest> targets) {
        Set<Long> userIds = new LinkedHashSet<>();
        for (AudienceTargetRequest t : targets) {
            switch (t.audienceType()) {
                case ENTIRE_COLLEGE -> userIds.addAll(jdbcTemplate.queryForList(
                        "SELECT DISTINCT ur.user_id FROM user_roles ur JOIN users u ON u.id = ur.user_id "
                                + "WHERE ur.active = TRUE AND u.account_status = 'ACTIVE' AND (ur.college_id = ? OR ur.college_id IS NULL)",
                        Long.class, collegeId));
                case PRINCIPAL_ADMIN -> userIds.addAll(queryByRoleCodes(collegeId, List.of("PRINCIPAL", "VICE_PRINCIPAL", "REGISTRAR", "ADMIN_OFFICER", "SUPER_ADMIN")));
                case ALL_STAFF -> userIds.addAll(jdbcTemplate.queryForList(
                        "SELECT e.user_id FROM employees e WHERE e.college_id = ? AND e.user_id IS NOT NULL AND e.employment_status IN ('NEW','ACTIVE','ON_LEAVE')",
                        Long.class, collegeId));
                case ALL_FACULTY -> userIds.addAll(jdbcTemplate.queryForList(
                        "SELECT e.user_id FROM employees e WHERE e.college_id = ? AND e.user_id IS NOT NULL AND e.staff_category = 'TEACHING' AND e.employment_status IN ('NEW','ACTIVE','ON_LEAVE')",
                        Long.class, collegeId));
                case DEPARTMENT -> {
                    if (t.departmentId() != null) {
                        userIds.addAll(jdbcTemplate.queryForList(
                                "SELECT e.user_id FROM employees e WHERE e.current_department_id = ? AND e.user_id IS NOT NULL AND e.employment_status IN ('NEW','ACTIVE')",
                                Long.class, t.departmentId()));
                        List<Long> stuIds = jdbcTemplate.queryForList(
                                "SELECT s.id FROM students s WHERE s.department_id = ? AND s.student_status = 'ACTIVE'",
                                Long.class, t.departmentId());
                        addStudentsAndOptionalParents(stuIds, t.includeParents(), userIds);
                    }
                }
                case DEPARTMENT_YEAR, DEPARTMENT_SEMESTER, DEPARTMENT_CLASS -> {
                    if (t.departmentId() != null && t.semesterNumber() != null) {
                        List<Long> stuIds = jdbcTemplate.queryForList(
                                "SELECT s.id FROM students s WHERE s.department_id = ? AND s.current_semester = ? AND s.student_status = 'ACTIVE'",
                                Long.class, t.departmentId(), t.semesterNumber());
                        addStudentsAndOptionalParents(stuIds, t.includeParents(), userIds);
                    }
                }
                case SECTION -> {
                    if (t.sectionId() != null) {
                        List<Long> stuIds = jdbcTemplate.queryForList(
                                "SELECT s.id FROM students s WHERE s.current_section_id = ? AND s.student_status = 'ACTIVE'",
                                Long.class, t.sectionId());
                        addStudentsAndOptionalParents(stuIds, t.includeParents(), userIds);
                        userIds.addAll(jdbcTemplate.queryForList(
                                "SELECT DISTINCT e.user_id FROM mentor_assignments ma JOIN employees e ON e.id = ma.mentor_employee_id "
                                        + "WHERE ma.section_id = ? AND ma.active = TRUE AND e.user_id IS NOT NULL",
                                Long.class, t.sectionId()));
                    }
                }
                case INDIVIDUAL_STUDENT, STUDENT_GROUP, CUSTOM_USERS, SELECTED_PARENTS -> {
                    if (t.targetUserId() != null) {
                        userIds.add(t.targetUserId());
                        if (t.includeParents()) {
                            userIds.addAll(jdbcTemplate.queryForList(
                                    "SELECT DISTINCT g.user_id FROM student_guardians sg "
                                            + "JOIN students s ON s.id = sg.student_id "
                                            + "JOIN guardians g ON g.id = sg.guardian_id "
                                            + "WHERE s.user_id = ? AND g.user_id IS NOT NULL AND g.verified = TRUE AND g.communication_consent = TRUE AND sg.can_receive_reports = TRUE",
                                    Long.class, t.targetUserId()));
                        }
                    }
                }
                case ALL_PARENTS -> userIds.addAll(queryByRoleCodes(collegeId, List.of("PARENT")));
                case HOSTEL_RESIDENTS -> userIds.addAll(jdbcTemplate.queryForList(
                        "SELECT s.user_id FROM students s WHERE s.college_id = ? AND s.hostel_resident = TRUE AND s.user_id IS NOT NULL AND s.student_status = 'ACTIVE'",
                        Long.class, collegeId));
                case BOYS_HOSTEL, GIRLS_HOSTEL -> {
                    String hostelType = t.audienceType() == AudienceType.BOYS_HOSTEL ? "BOYS" : "GIRLS";
                    userIds.addAll(jdbcTemplate.queryForList(
                            "SELECT DISTINCT s.user_id FROM hostel_allocations ha "
                                    + "JOIN hostel_beds hb ON hb.id = ha.hostel_bed_id "
                                    + "JOIN hostel_rooms hr ON hr.id = hb.hostel_room_id "
                                    + "JOIN hostel_blocks hbl ON hbl.id = hr.hostel_block_id "
                                    + "JOIN hostels h ON h.id = hbl.hostel_id "
                                    + "JOIN students s ON s.id = ha.student_id "
                                    + "WHERE h.college_id = ? AND h.hostel_type = ? AND ha.active = TRUE AND s.user_id IS NOT NULL",
                            Long.class, collegeId, hostelType));
                }
                case EXAMINATION_USERS -> userIds.addAll(queryByRoleCodes(collegeId, List.of("EXAM_CONTROLLER", "EXAM_STAFF")));
                case PLACEMENT_USERS -> userIds.addAll(queryByRoleCodes(collegeId, List.of("PLACEMENT_OFFICER")));
                case SPORTS_PARTICIPANTS -> userIds.addAll(queryByRoleCodes(collegeId, List.of("SPORTS_COORDINATOR")));
            }
        }
        return userIds;
    }

    private void addStudentsAndOptionalParents(List<Long> studentIds, boolean includeParents, Set<Long> outUserIds) {
        if (studentIds.isEmpty()) {
            return;
        }
        for (Long sid : studentIds) {
            outUserIds.addAll(jdbcTemplate.queryForList(
                    "SELECT user_id FROM students WHERE id = ? AND user_id IS NOT NULL", Long.class, sid));
            if (includeParents) {
                outUserIds.addAll(jdbcTemplate.queryForList(
                        "SELECT DISTINCT g.user_id FROM student_guardians sg "
                                + "JOIN guardians g ON g.id = sg.guardian_id "
                                + "WHERE sg.student_id = ? AND g.user_id IS NOT NULL AND g.verified = TRUE AND g.communication_consent = TRUE AND sg.can_receive_reports = TRUE",
                        Long.class, sid));
            }
        }
    }

    private List<Long> queryByRoleCodes(Long collegeId, List<String> roleCodes) {
        String placeholders = String.join(",", roleCodes.stream().map(r -> "?").toList());
        Object[] args = new Object[roleCodes.size() + 1];
        args[0] = collegeId;
        for (int i = 0; i < roleCodes.size(); i++) {
            args[i + 1] = roleCodes.get(i);
        }
        return jdbcTemplate.queryForList(
                "SELECT DISTINCT ur.user_id FROM user_roles ur JOIN roles r ON r.id = ur.role_id "
                        + "WHERE ur.active = TRUE AND (ur.college_id = ? OR ur.college_id IS NULL) AND r.code IN (" + placeholders + ")",
                Long.class, args);
    }
}
