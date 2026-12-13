package edu.kvgce.campus360.backend.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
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
class TimetableAttendanceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdSessionIds = new ArrayList<>();
    private final List<Long> createdSlotIds = new ArrayList<>();
    private final List<Long> createdAllocIds = new ArrayList<>();
    private final List<Long> createdSubjectIds = new ArrayList<>();
    private final List<Long> createdCourseIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdEmployeeIds = new ArrayList<>();
    private final List<Long> createdRoomIds = new ArrayList<>();
    private final List<Long> createdSectionIds = new ArrayList<>();
    private final List<Long> createdSemesterIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long sid : createdSessionIds) {
            jdbcTemplate.update("DELETE FROM attendance_approvals WHERE correction_id IN (SELECT id FROM attendance_corrections WHERE attendance_record_id IN (SELECT id FROM attendance_records WHERE class_session_id = ?))", sid);
            jdbcTemplate.update("DELETE FROM attendance_corrections WHERE attendance_record_id IN (SELECT id FROM attendance_records WHERE class_session_id = ?)", sid);
            jdbcTemplate.update("DELETE FROM attendance_records WHERE class_session_id = ?", sid);
            jdbcTemplate.update("DELETE FROM class_sessions WHERE id = ?", sid);
        }
        for (Long id : createdSlotIds) jdbcTemplate.update("DELETE FROM timetable_slots WHERE id = ?", id);
        for (Long id : createdAllocIds) jdbcTemplate.update("DELETE FROM subject_allocations WHERE id = ?", id);
        for (Long id : createdSubjectIds) jdbcTemplate.update("DELETE FROM subjects WHERE id = ?", id);
        for (Long id : createdCourseIds) jdbcTemplate.update("DELETE FROM courses WHERE id = ?", id);
        for (Long id : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM student_status_history WHERE student_id = ?", id);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", id);
        }
        for (Long id : createdEmployeeIds) {
            jdbcTemplate.update("DELETE FROM department_assignments WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM employment_records WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM staff_profiles WHERE employee_id = ?", id);
            jdbcTemplate.update("DELETE FROM employees WHERE id = ?", id);
        }
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM audit_logs WHERE actor_user_id = ?", id);
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
        for (Long id : createdRoomIds) jdbcTemplate.update("DELETE FROM classrooms WHERE id = ?", id);
        for (Long id : createdSectionIds) jdbcTemplate.update("DELETE FROM sections WHERE id = ?", id);
        for (Long id : createdSemesterIds) jdbcTemplate.update("DELETE FROM semesters WHERE id = ?", id);
        for (Long id : createdAyIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", id);
        for (Long id : createdProgIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", id);
        for (Long id : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", id);
    }

    @Test
    void timetableClashDetectionAttendanceMarkingAndCorrectionWorkflowWorkEndToEnd() throws Exception {
        String s = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long kvgId = jdbcTemplate.queryForObject("SELECT id FROM colleges WHERE code = 'KVGCE'", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022'", Long.class);

        String regToken = createAndLogin("att_reg_" + s, "REGISTRAR", kvgId, null);
        String prinToken = createAndLogin("att_prin_" + s, "PRINCIPAL", kvgId, null);

        Long deptId = createDept(regToken, kvgId, "CS" + s);
        Long progId = createProg(regToken, kvgId, deptId, "BECS" + s);
        Long ayId = createAy(regToken, kvgId, "2026-" + s);
        Long semId = createSem(regToken, ayId, progId, 3);
        Long secAId = createSec(regToken, deptId, progId, ayId, 3, "A");
        Long secBId = createSec(regToken, deptId, progId, ayId, 3, "B");
        Long roomId = createRoom(regToken, kvgId, "LH-" + s);

        JsonNode fac1 = onboardFaculty(regToken, kvgId, "ATT-F1-" + s, deptId, "att_f1_" + s);
        long fac1Id = fac1.get("id").asLong();
        createdEmployeeIds.add(fac1Id);
        createdUserIds.add(fac1.get("userId").asLong());

        JsonNode fac2 = onboardFaculty(regToken, kvgId, "ATT-F2-" + s, deptId, "att_f2_" + s);
        long fac2Id = fac2.get("id").asLong();
        createdEmployeeIds.add(fac2Id);
        createdUserIds.add(fac2.get("userId").asLong());

        JsonNode stu1 = registerStu(regToken, kvgId, deptId, progId, schemeId, secAId, "ATT-S1-" + s, "att_s1_" + s);
        long stu1Id = stu1.get("id").asLong();
        createdStudentIds.add(stu1Id);
        createdUserIds.add(stu1.get("userId").asLong());

        JsonNode stu2 = registerStu(regToken, kvgId, deptId, progId, schemeId, secAId, "ATT-S2-" + s, "att_s2_" + s);
        long stu2Id = stu2.get("id").asLong();
        createdStudentIds.add(stu2Id);
        createdUserIds.add(stu2.get("userId").asLong());

        // Create course, subject & allocate fac1 ONLY to secA
        long courseId = postForId(regToken, "/api/v1/academics/courses", Map.of(
                "schemeId", schemeId, "departmentId", deptId, "courseCode", "BCS" + s,
                "title", "Data Structures", "courseType", "THEORY"));
        createdCourseIds.add(courseId);

        long subjId = postForId(regToken, "/api/v1/academics/subjects", Map.of(
                "courseId", courseId, "programmeId", progId, "semesterNumber", 3,
                "subjectCode", "BCS304-" + s, "subjectName", "DSA", "cieMax", 50, "seeMax", 50, "zeroCredit", false));
        createdSubjectIds.add(subjId);

        long allocId = postForId(regToken, "/api/v1/academics/subject-allocations", Map.of(
                "subjectId", subjId, "sectionId", secAId, "employeeId", fac1Id,
                "academicYearId", ayId, "allocationRole", "PRIMARY_FACULTY"));
        createdAllocIds.add(allocId);

        // 1. Timetable slot creation + clash detection (faculty clash & room clash)
        long slot1Id = postForId(regToken, "/api/v1/timetable/slots", Map.ofEntries(
                Map.entry("academicYearId", ayId), Map.entry("semesterId", semId), Map.entry("sectionId", secAId),
                Map.entry("subjectId", subjId), Map.entry("facultyEmployeeId", fac1Id), Map.entry("classroomId", roomId),
                Map.entry("dayOfWeek", "MONDAY"), Map.entry("startTime", "09:00"), Map.entry("endTime", "10:00"),
                Map.entry("slotType", "THEORY")));
        createdSlotIds.add(slot1Id);

        // Overlapping slot for SAME faculty -> 409 FACULTY_TIMETABLE_CLASH
        mockMvc.perform(post("/api/v1/timetable/slots")
                        .header("Authorization", "Bearer " + regToken).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("academicYearId", ayId), Map.entry("semesterId", semId), Map.entry("sectionId", secBId),
                                Map.entry("subjectId", subjId), Map.entry("facultyEmployeeId", fac1Id),
                                Map.entry("dayOfWeek", "MONDAY"), Map.entry("startTime", "09:30"), Map.entry("endTime", "10:30"),
                                Map.entry("slotType", "THEORY")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("FACULTY_TIMETABLE_CLASH"));

        // Overlapping slot for SAME classroom -> 409 ROOM_TIMETABLE_CLASH
        mockMvc.perform(post("/api/v1/timetable/slots")
                        .header("Authorization", "Bearer " + regToken).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("academicYearId", ayId), Map.entry("semesterId", semId), Map.entry("sectionId", secBId),
                                Map.entry("subjectId", subjId), Map.entry("facultyEmployeeId", fac2Id), Map.entry("classroomId", roomId),
                                Map.entry("dayOfWeek", "MONDAY"), Map.entry("startTime", "09:30"), Map.entry("endTime", "10:30"),
                                Map.entry("slotType", "THEORY")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("ROOM_TIMETABLE_CLASH"));

        // 2. Unallocated faculty (fac2) cannot mark attendance (403); allocated fac1 succeeds
        String fac1Token = login("att_f1_" + s, "StaffInit#2026!");
        String fac2Token = login("att_f2_" + s, "StaffInit#2026!");

        String attPayload = objectMapper.writeValueAsString(Map.ofEntries(
                Map.entry("academicYearId", ayId), Map.entry("semesterId", semId), Map.entry("sectionId", secAId),
                Map.entry("subjectId", subjId), Map.entry("classroomId", roomId),
                Map.entry("sessionDate", "2026-08-10"), Map.entry("startTime", "09:00"), Map.entry("endTime", "10:00"),
                Map.entry("hoursCount", 1.0), Map.entry("topicCovered", "Linked Lists"),
                Map.entry("entries", List.of(
                        Map.of("studentId", stu1Id, "status", "PRESENT"),
                        Map.of("studentId", stu2Id, "status", "ABSENT")))
        ));

        mockMvc.perform(post("/api/v1/attendance/sessions")
                        .header("Authorization", "Bearer " + fac2Token).contentType(MediaType.APPLICATION_JSON)
                        .content(attPayload))
                .andExpect(status().isForbidden());

        MvcResult sessRes = mockMvc.perform(post("/api/v1/attendance/sessions")
                        .header("Authorization", "Bearer " + fac1Token).contentType(MediaType.APPLICATION_JSON)
                        .content(attPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.markedStudentsCount").value(2))
                .andReturn();
        long sessionId = objectMapper.readTree(sessRes.getResponse().getContentAsString()).get("id").asLong();
        createdSessionIds.add(sessionId);

        // 3. Student 2 checks summary (0% -> lowAttendanceAlert=true); Student 2 cannot read Student 1's summary (403)
        String stu2Token = login("att_s2_" + s, "StudentPass#2026!");
        mockMvc.perform(get("/api/v1/attendance/students/" + stu2Id + "/summary")
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallPercentage").value(0.0))
                .andExpect(jsonPath("$.lowAttendanceAlert").value(true));

        mockMvc.perform(get("/api/v1/attendance/students/" + stu1Id + "/summary")
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isForbidden());

        // 4. Correction request -> Principal approves -> Student 2 becomes 100% present!
        Long stu2RecordId = jdbcTemplate.queryForObject(
                "SELECT id FROM attendance_records WHERE class_session_id = ? AND student_id = ?",
                Long.class, sessionId, stu2Id);

        long corrId = postForId(fac1Token, "/api/v1/attendance/corrections", Map.of(
                "attendanceRecordId", stu2RecordId, "newStatus", "ON_DUTY", "reason", "Approved hackathon representation"));

        mockMvc.perform(post("/api/v1/attendance/corrections/" + corrId + "/decide")
                        .param("decision", "APPROVED")
                        .param("remarks", "Verified certificate")
                        .header("Authorization", "Bearer " + prinToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/attendance/students/" + stu2Id + "/summary")
                        .header("Authorization", "Bearer " + stu2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallPercentage").value(100.0))
                .andExpect(jsonPath("$.lowAttendanceAlert").value(false));
    }

    private long postForId(String token, String uri, Object body) throws Exception {
        MvcResult res = mockMvc.perform(post(uri)
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createDept(String token, Long collegeId, String code) throws Exception {
        Long id = postForId(token, "/api/v1/institution/departments", Map.of(
                "collegeId", collegeId, "code", code, "name", "Dept " + code, "departmentType", "ACADEMIC"));
        createdDeptIds.add(id);
        return id;
    }

    private Long createProg(String token, Long collegeId, Long deptId, String code) throws Exception {
        Long id = postForId(token, "/api/v1/institution/programmes", Map.of(
                "collegeId", collegeId, "departmentId", deptId, "code", code, "name", "B.E. CSE",
                "level", "UG", "durationYears", 4, "totalSemesters", 8));
        createdProgIds.add(id);
        return id;
    }

    private Long createAy(String token, Long collegeId, String label) throws Exception {
        Long id = postForId(token, "/api/v1/institution/academic-years", Map.of(
                "collegeId", collegeId, "yearLabel", label, "startDate", "2026-08-01", "endDate", "2027-06-30", "current", false));
        createdAyIds.add(id);
        return id;
    }

    private Long createSem(String token, Long ayId, Long progId, int num) throws Exception {
        Long id = postForId(token, "/api/v1/institution/semesters", Map.of(
                "academicYearId", ayId, "programmeId", progId, "semesterNumber", num, "termType", "ODD"));
        createdSemesterIds.add(id);
        return id;
    }

    private Long createSec(String token, Long deptId, Long progId, Long ayId, int sem, String code) throws Exception {
        Long id = postForId(token, "/api/v1/institution/sections", Map.of(
                "departmentId", deptId, "programmeId", progId, "academicYearId", ayId, "semesterNumber", sem, "sectionCode", code));
        createdSectionIds.add(id);
        return id;
    }

    private Long createRoom(String token, Long collegeId, String code) throws Exception {
        Long id = postForId(token, "/api/v1/institution/classrooms", Map.of(
                "collegeId", collegeId, "roomCode", code, "capacity", 60, "roomType", "LECTURE"));
        createdRoomIds.add(id);
        return id;
    }

    private JsonNode onboardFaculty(String token, Long collegeId, String code, Long deptId, String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/staff")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId), Map.entry("employeeCode", code),
                                Map.entry("fullName", "Faculty " + code), Map.entry("officialEmail", username + "@kvgce.local"),
                                Map.entry("joiningDate", "2026-07-01"), Map.entry("employmentType", "PERMANENT"),
                                Map.entry("staffCategory", "TEACHING"), Map.entry("departmentId", deptId),
                                Map.entry("createLoginAccount", true), Map.entry("username", username),
                                Map.entry("initialPassword", "StaffInit#2026!"), Map.entry("initialRoleCode", "FACULTY")))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private JsonNode registerStu(String token, Long collegeId, Long deptId, Long progId, Long schemeId, Long secId, String admNo, String username) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/students")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.ofEntries(
                                Map.entry("collegeId", collegeId), Map.entry("departmentId", deptId),
                                Map.entry("programmeId", progId), Map.entry("schemeId", schemeId),
                                Map.entry("admissionNumber", admNo), Map.entry("fullName", "Student " + admNo),
                                Map.entry("admissionYear", 2025), Map.entry("entryType", "REGULAR"),
                                Map.entry("currentSemester", 3), Map.entry("currentSectionId", secId),
                                Map.entry("hostelResident", false), Map.entry("createLoginAccount", true),
                                Map.entry("username", username), Map.entry("initialPassword", "StudentPass#2026!")))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private String createAndLogin(String username, String roleCode, Long collegeId, Long deptId) throws Exception {
        Role role = roleRepository.findByCode(roleCode).orElseThrow();
        User u = new User();
        u.setUsername(username); u.setEmail(username.toLowerCase() + "@kvgce.local");
        u.setPasswordHash(passwordEncoder.encode("Phase6Strong#2026!"));
        u.setAccountStatus(AccountStatus.ACTIVE); u.setMustChangePassword(false);
        User saved = userRepository.save(u);
        createdUserIds.add(saved.getId());
        UserRole ur = new UserRole();
        ur.setUser(saved); ur.setRole(role); ur.setCollegeId(collegeId); ur.setDepartmentId(deptId);
        ur.setEffectiveFrom(LocalDate.now()); ur.setActive(true);
        userRoleRepository.save(ur);
        return login(username, "Phase6Strong#2026!");
    }

    private String login(String username, String password) throws Exception {
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", password, "clientType", "API_CLIENT"))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
