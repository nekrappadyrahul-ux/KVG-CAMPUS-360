package edu.kvgce.campus360.backend.campus;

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
class CampusServicesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRoleRepository userRoleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final List<Long> createdHostelIds = new ArrayList<>();
    private final List<Long> createdBookIds = new ArrayList<>();
    private final List<Long> createdLabIds = new ArrayList<>();
    private final List<Long> createdPlacementIds = new ArrayList<>();
    private final List<Long> createdCompanyIds = new ArrayList<>();
    private final List<Long> createdStudentIds = new ArrayList<>();
    private final List<Long> createdAyIds = new ArrayList<>();
    private final List<Long> createdProgIds = new ArrayList<>();
    private final List<Long> createdDeptIds = new ArrayList<>();
    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (Long sid : createdStudentIds) {
            jdbcTemplate.update("DELETE FROM hostel_allocations WHERE student_id = ?", sid);
            jdbcTemplate.update("DELETE FROM students WHERE id = ?", sid);
        }
        for (Long hid : createdHostelIds) {
            jdbcTemplate.update("DELETE FROM hostel_beds WHERE hostel_room_id IN (SELECT id FROM hostel_rooms WHERE hostel_block_id IN (SELECT id FROM hostel_blocks WHERE hostel_id = ?))", hid);
            jdbcTemplate.update("DELETE FROM hostel_rooms WHERE hostel_block_id IN (SELECT id FROM hostel_blocks WHERE hostel_id = ?)", hid);
            jdbcTemplate.update("DELETE FROM hostel_blocks WHERE hostel_id = ?", hid);
            jdbcTemplate.update("DELETE FROM hostels WHERE id = ?", hid);
        }
        for (Long bid : createdBookIds) {
            jdbcTemplate.update("DELETE FROM library_fines WHERE book_issue_id IN (SELECT id FROM book_issues WHERE book_copy_id IN (SELECT id FROM book_copies WHERE book_id = ?))", bid);
            jdbcTemplate.update("DELETE FROM book_returns WHERE book_issue_id IN (SELECT id FROM book_issues WHERE book_copy_id IN (SELECT id FROM book_copies WHERE book_id = ?))", bid);
            jdbcTemplate.update("DELETE FROM book_issues WHERE book_copy_id IN (SELECT id FROM book_copies WHERE book_id = ?)", bid);
            jdbcTemplate.update("DELETE FROM book_copies WHERE book_id = ?", bid);
            jdbcTemplate.update("DELETE FROM books WHERE id = ?", bid);
        }
        for (Long lid : createdLabIds) {
            jdbcTemplate.update("DELETE FROM equipment_maintenance WHERE equipment_id IN (SELECT id FROM laboratory_equipment WHERE laboratory_id = ?)", lid);
            jdbcTemplate.update("DELETE FROM laboratory_equipment WHERE laboratory_id = ?", lid);
            jdbcTemplate.update("DELETE FROM laboratories WHERE id = ?", lid);
        }
        for (Long pid : createdPlacementIds) jdbcTemplate.update("DELETE FROM placements WHERE id = ?", pid);
        for (Long cid : createdCompanyIds) jdbcTemplate.update("DELETE FROM companies WHERE id = ?", cid);
        for (Long id : createdUserIds) {
            jdbcTemplate.update("DELETE FROM login_sessions WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM refresh_tokens WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", id);
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", id);
        }
        for (Long id : createdAyIds) jdbcTemplate.update("DELETE FROM academic_years WHERE id = ?", id);
        for (Long id : createdProgIds) jdbcTemplate.update("DELETE FROM programmes WHERE id = ?", id);
        for (Long id : createdDeptIds) jdbcTemplate.update("DELETE FROM departments WHERE id = ?", id);
    }

    @Test
    void shouldManageHostelBedAllocationLibraryIssueReturnWithFineLabAndPlacement() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Long collegeId = jdbcTemplate.queryForObject("SELECT id FROM colleges LIMIT 1", Long.class);
        Long schemeId = jdbcTemplate.queryForObject("SELECT id FROM schemes WHERE code = 'VTU-2022' LIMIT 1", Long.class);

        jdbcTemplate.update("INSERT INTO departments (college_id, code, name) VALUES (?, ?, ?)",
                collegeId, "CP" + tag, "Campus Dept " + tag);
        Long deptId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdDeptIds.add(deptId);

        jdbcTemplate.update("INSERT INTO programmes (college_id, department_id, code, name, level, duration_years, total_semesters) VALUES (?, ?, ?, ?, 'UG', 4, 8)",
                collegeId, deptId, "PC" + tag, "B.E. " + tag);
        Long progId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdProgIds.add(progId);

        jdbcTemplate.update("INSERT INTO academic_years (college_id, year_label, start_date, end_date, is_current) VALUES (?, ?, ?, ?, FALSE)",
                collegeId, "AYC-" + tag, LocalDate.of(2025, 8, 1), LocalDate.of(2026, 6, 30));
        Long ayId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdAyIds.add(ayId);

        User stuUser = createUser("cstu_" + tag, "cstu_" + tag + "@kvgce.edu.in", "STUDENT", deptId, collegeId);
        jdbcTemplate.update("""
                INSERT INTO students (user_id, college_id, department_id, programme_id, scheme_id, admission_number, usn, full_name,
                  admission_year, current_semester)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 2024, 3)
                """, stuUser.getId(), collegeId, deptId, progId, schemeId, "ADMC-" + tag, "4KV24CP" + tag, "Campus Stu " + tag);
        Long stuId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        createdStudentIds.add(stuId);

        String wardenToken = loginWithUser("ward_" + tag, "HOSTEL_WARDEN", null, collegeId);
        String libToken = loginWithUser("lib_" + tag, "LIBRARIAN", null, collegeId);
        String placeToken = loginWithUser("plc_" + tag, "PLACEMENT_OFFICER", null, collegeId);

        // Hostel allocation + vacate
        Long hostelId = postAndGetId("/api/v1/hostels", wardenToken, Map.of(
                "collegeId", collegeId, "code", "BH-" + tag, "name", "Boys Hostel", "hostelType", "BOYS"));
        createdHostelIds.add(hostelId);
        Long blockId = postAndGetId("/api/v1/hostels/blocks", wardenToken, Map.of(
                "hostelId", hostelId, "blockName", "Block A", "floorsCount", 2));
        Long roomId = postAndGetId("/api/v1/hostels/rooms", wardenToken, Map.of(
                "hostelBlockId", blockId, "floorNumber", 1, "roomNumber", "101",
                "sharingType", "TWO_SHARING", "bathroomType", "ATTACHED", "capacity", 2));
        Long bedId = postAndGetId("/api/v1/hostels/beds", wardenToken, Map.of("hostelRoomId", roomId, "bedCode", "B1"));
        Long allocId = postAndGetId("/api/v1/hostels/allocations", wardenToken, Map.of(
                "studentId", stuId, "hostelBedId", bedId, "academicYearId", ayId, "checkInDate", "2025-08-05"));
        mockMvc.perform(post("/api/v1/hostels/allocations/" + allocId + "/vacate")
                        .header("Authorization", "Bearer " + wardenToken))
                .andExpect(status().isOk());

        // Library issue + overdue return calculating fine
        Long bookId = postAndGetId("/api/v1/library/books", libToken, Map.of(
                "collegeId", collegeId, "title", "Clean Architecture", "author", "Robert Martin", "digital", false));
        createdBookIds.add(bookId);
        Long copyId = postAndGetId("/api/v1/library/copies", libToken, Map.of("bookId", bookId, "accessionNumber", "ACC-" + tag));
        LocalDate due = LocalDate.now().minusDays(3);
        Long issueId = postAndGetId("/api/v1/library/issues", libToken, Map.of(
                "bookCopyId", copyId, "borrowerUserId", stuUser.getId(), "dueDate", due.toString()));
        mockMvc.perform(post("/api/v1/library/issues/" + issueId + "/return")
                        .header("Authorization", "Bearer " + libToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("returnDate", LocalDate.now().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fineAmount").value(15.0));

        // Placement drive
        Long compId = postAndGetId("/api/v1/campus/placements/companies", placeToken, Map.of(
                "name", "Tech Corp " + tag, "industry", "Software"));
        createdCompanyIds.add(compId);
        Long driveId = postAndGetId("/api/v1/campus/placements/drives", placeToken, Map.of(
                "companyId", compId, "academicYearId", ayId, "driveTitle", "SDE Hiring", "packageLpa", 8.5));
        createdPlacementIds.add(driveId);

        mockMvc.perform(get("/api/v1/campus/placements/drives?academicYearId=" + ayId)
                        .header("Authorization", "Bearer " + placeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].driveTitle").value("SDE Hiring"));
    }

    private Long postAndGetId(String url, String token, Map<String, Object> body) throws Exception {
        MvcResult res = mockMvc.perform(post(url)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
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
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", username, "password", "TestPass@123!", "clientType", "API_CLIENT"))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
