package edu.kvgce.campus360.backend.finance;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.kvgce.campus360.backend.security.entity.AccountStatus;
import edu.kvgce.campus360.backend.security.entity.Role;
import edu.kvgce.campus360.backend.security.entity.User;
import edu.kvgce.campus360.backend.security.entity.UserRole;
import edu.kvgce.campus360.backend.security.repository.RoleRepository;
import edu.kvgce.campus360.backend.security.repository.UserRepository;
import edu.kvgce.campus360.backend.security.repository.UserRoleRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class ExamAndFinanceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdSessionIds = new ArrayList<>();
    private final List<Long> createdCentreIds = new ArrayList<>();
    private final List<Long> createdRoomIds = new ArrayList<>();
    private final List<Long> createdSubjectIds = new ArrayList<>();
    private final List<Long> createdCourseIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long sid : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM receipts WHERE payment_id IN (SELECT id FROM payments WHERE student_id = ?)", sid);
            jdbcTemplate.update("DELETE FROM refunds WHERE payment_id IN (SELECT id FROM payments WHERE student_id = ?)", sid);
            jdbcTemplate.update("DELETE FROM payments WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM invoices WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM scholarships WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM hall_tickets WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM seating_allocations WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM exam_registrations WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", sid);
        }
        for (Long id : createdSessionIds) {
            jdbcTemplate.update("DELETE FROM examination_attendance WHERE examination_session_id = ?", id);
            jdbcTemplate.update("DELETE FROM invigilators WHERE examination_session_id = ?", id);
            jdbcTemplate.update("DELETE FROM exam_rooms WHERE exam_centre_id IN (SELECT id FROM exam_centres WHERE id IN (?))", id);
            jdbcTemplate.update("DELETE FROM examination_sessions WHERE id = ?", id);
        }
        for (Long id : createdCentreIds) {
            jdbcTemplate.update("DELETE FROM exam_rooms WHERE exam_centre_id = ?", id);
            jdbcTemplate.update("DELETE FROM exam_centres WHERE id = ?", id);
        }
        for (Long id : createdRoomIds) jdbcTemplate.update("DELETE FROM classrooms WHERE id = ?", id);
        for (Long id : createdSubjectIds) jdbcTemplate.update("DELETE FROM subjects WHERE id = ?", id);
        for (Long id : createdCourseIds) jdbcTemplate.update("DELETE FROM courses WHERE id = ?", id);
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", id);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
        for (Long id : createdSectionIds) jdbcTemplate.update("DELETE FROM sections WHERE id = ?", id);
        for (Long id : createdSemesterIds) jdbcTemplate.update("DELETE FROM semesters WHERE id = ?", id);
        for (Long id : createdAyIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", id);
        for (Long id : createdProgIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", id);
        for (Long id : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", id);
    }

    @Test
    void shouldManageExamRegistrationsSeatingHallTicketsAndInvoicesPayments() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022' LIMIT 1", Long.class);

        jdbcTemplate.update("INSERT INTO departments (college_id, code, name) VALUES (?, ?, ?)",
                collegeId, "EF" + tag, "ExamFin Dept " + tag);
        Long deptId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdDeptIds.add(deptId);

        jdbcTemplate.update("INSERT INTO programmes (college_id, department_id, code, name, level, duration_years, total_semesters) VALUES (?, ?, ?, ?, 'UG', 4, 8)",
                collegeId, deptId, "PE" + tag, "B.E. " + tag);
        Long progId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdProgIds.add(progId);

        jdbcTemplate.update("INSERT INTO academic_years (college_id, year_label, start_date, end_date, is_current) VALUES (?, ?, ?, ?, FALSE)",
                collegeId, "AYE-" + tag, LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30));
        Long ayId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdAyIds.add(ayId);

        jdbcTemplate.update("INSERT INTO semesters (academic_year_id, programme_id, semester_number, term_type) VALUES (?, ?, 5, 'ODD')",
                ayId, progId);
        Long semId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSemesterIds.add(semId);

        jdbcTemplate.update("INSERT INTO sections (department_id, programme_id, academic_year_id, semester_number, section_code) VALUES (?, ?, ?, 5, 'A')",
                deptId, progId, ayId);
        Long secId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSectionIds.add(secId);

        jdbcTemplate.update("INSERT INTO classrooms (college_id, room_code, capacity, room_type) VALUES (?, ?, 40, 'EXAM_HALL')",
                collegeId, "EH-" + tag);
        Long roomId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdRoomIds.add(roomId);

        jdbcTemplate.update("INSERT INTO courses (scheme_id, department_id, course_code, title, course_type) VALUES (?, ?, ?, ?, 'THEORY')",
                schemeId, deptId, "CE-" + tag, "Exam Course " + tag);
        Long courseId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdCourseIds.add(courseId);

        jdbcTemplate.update("INSERT INTO subjects (course_id, programme_id, semester_number, subject_code, subject_name) VALUES (?, ?, 5, ?, 'Software Engineering')",
                courseId, progId, "SE-" + tag);
        Long subjId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdSubjectIds.add(subjId);

        User stu1User = createUser("efstu1_" + tag, "efstu1_" + tag + "@kvgce.edu.in", "STUDENT", deptId, collegeId);
        Long stu1Id = insertStudent(stu1User.getId(), collegeId, deptId, progId, schemeId, secId, "ADME1-" + tag, "4KV23EF1" + tag);
        String stu1Token = login("efstu1_" + tag);

        User stu2User = createUser("efstu2_" + tag, "efstu2_" + tag + "@kvgce.edu.in", "STUDENT", deptId, collegeId);
        Long stu2Id = insertStudent(stu2User.getId(), collegeId, deptId, progId, schemeId, secId, "ADME2-" + tag, "4KV23EF2" + tag);
        String stu2Token = login("efstu2_" + tag);

        String examToken = loginWithUser("examc_" + tag, "EXAM_CONTROLLER", null, collegeId);
        String accToken = loginWithUser("acc_" + tag, "ACCOUNTS_OFFICER", null, collegeId);

        // Exam workflow
        MvcResult sessRes = mockMvc.perform(post("/api/v1/examinations/sessions")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "academicYearId", ayId,
                                "title", "VTU Dec 2025", "examType", "VTU_REGULAR",
                                "startDate", "2025-12-01", "endDate", "2025-12-20"))))
                .andExpect(status().isCreated()).andReturn();
        Long sessId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("id").asLong();
        createdSessionIds.add(sessId);

        MvcResult centreRes = mockMvc.perform(post("/api/v1/examinations/centres")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "collegeId", collegeId, "centreCode", "4KV-" + tag, "name", "KVG Centre"))))
                .andExpect(status().isCreated()).andReturn();
        Long centreId = objectMapper.readTree(centreRes.getResponse().getContentAsString()).get("id").asLong();
        createdCentreIds.add(centreId);

        MvcResult erRes = mockMvc.perform(post("/api/v1/examinations/rooms")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examCentreId", centreId, "classroomId", roomId, "seatingCapacity", 1))))
                .andExpect(status().isCreated()).andReturn();
        Long examRoomId = objectMapper.readTree(erRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult regRes = mockMvc.perform(post("/api/v1/examinations/registrations")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examinationSessionId", sessId, "studentId", stu1Id,
                                "subjectId", subjId, "registrationType", "REGULAR", "feePaid", true))))
                .andExpect(status().isCreated()).andReturn();
        Long regId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/examinations/registrations/" + regId + "/approve")
                        .header("Authorization", "Bearer " + examToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // Seating capacity = 1 -> first succeeds, second returns 409
        mockMvc.perform(post("/api/v1/examinations/seating")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examinationSessionId", sessId, "examRoomId", examRoomId,
                                "studentId", stu1Id, "seatNumber", "S1",
                                "examDate", "2025-12-05", "sessionSlot", "MORNING"))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/examinations/seating")
                        .header("Authorization", "Bearer " + examToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "examinationSessionId", sessId, "examRoomId", examRoomId,
                                "studentId", stu2Id, "seatNumber", "S2",
                                "examDate", "2025-12-05", "sessionSlot", "MORNING"))))
                .andExpect(status().isConflict());

        // Issue hall ticket
        mockMvc.perform(post("/api/v1/examinations/sessions/" + sessId + "/students/" + stu1Id + "/hall-ticket")
                        .header("Authorization", "Bearer " + examToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketNumber").isNotEmpty());

        mockMvc.perform(get("/api/v1/examinations/students/" + stu1Id + "/hall-tickets")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(stu1Id));

        // Finance workflow
        MvcResult invRes = mockMvc.perform(post("/api/v1/finance/invoices")
                        .header("Authorization", "Bearer " + accToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "studentId", stu1Id, "academicYearId", ayId, "totalAmount", 50000))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        Long invId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/finance/payments")
                        .header("Authorization", "Bearer " + accToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invId, "amount", 20000, "paymentMethod", "UPI"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptNumber").isNotEmpty());

        // Overpayment -> 400
        mockMvc.perform(post("/api/v1/finance/payments")
                        .header("Authorization", "Bearer " + accToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invId, "amount", 40000, "paymentMethod", "UPI"))))
                .andExpect(status().isBadRequest());

        // Remaining 30000 -> PAID
        mockMvc.perform(post("/api/v1/finance/payments")
                        .header("Authorization", "Bearer " + accToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invId, "amount", 30000, "paymentMethod", "NET_BANKING"))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/finance/students/" + stu1Id + "/invoices")
                        .header("Authorization", "Bearer " + stu1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PAID"))
                .andExpect(jsonPath("$[0].balanceDue").value(0));

        // Unrelated student2 cannot read student1 invoices -> 403
        mockMvc.perform(get("/api/v1/finance/students/" + stu1Id + "/invoices")
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isForbidden());
    }

    private Long insertStudent(Long userId, Long collegeId, Long deptId, Long progId, Long schemeId, Long secId, String admNo, String usn) {
        jdbcTemplate.update("""
                INSERT INTO students (user_id, college_id, department_id, programme_id, scheme_id, admission_number, usn, full_name,
                  admission_year, current_semester, current_section_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 2023, 5, ?)
                """, userId, collegeId, deptId, progId, schemeId, admNo, usn, "Student " + usn, secId);
        Long sid = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdStudentIds.add(sid);
        return sid;
    }

    private User createUser(String username, String email, String roleCode, Long deptId, Long collegeId) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("TestPass@123!"));
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setMustChangePassword(false);
        User saved = userRepository.save(u);
        createdUserIds.add(saved.getId());

        Role r = roleRepository.findByCode(roleCode).orElseThrow();
        UserRole ur = new UserRole();
        ur.setUser(saved);
        ur.setRole(r);
        ur.setCollegeId(collegeId);
        ur.setDepartmentId(deptId);
        ur.setEffectiveFrom(LocalDate.now());
        ur.setActive(true);
        userRoleRepository.save(ur);
        return saved;
    }

    private String loginWithUser(String username, String roleCode, Long deptId, Long collegeId) throws Exception {
        createUser(username, username + "@kvgce.edu.in", roleCode, deptId, collegeId);
        return login(username);
    }

    private String login(String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", "TestPass@123!", "clientType", "API_CLIENT"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
