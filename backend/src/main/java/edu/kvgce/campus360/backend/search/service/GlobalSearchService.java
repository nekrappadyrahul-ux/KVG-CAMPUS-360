package edu.kvgce.campus360.backend.search.service;

import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GlobalSearchService {

    private final JdbcTemplate jdbcTemplate;
    private final ScopeSecurityService scopeSecurityService;

    public GlobalSearchService(JdbcTemplate jdbcTemplate, ScopeSecurityService scopeSecurityService) {
        this.jdbcTemplate = jdbcTemplate;
        this.scopeSecurityService = scopeSecurityService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> search(String rawQuery) {
        String q = rawQuery == null ? "" : rawQuery.trim();
        if (q.isEmpty()) {
            return Map.of("students", List.of(), "staff", List.of(), "departments", List.of(), "subjects", List.of());
        }
        String like = "%" + q + "%";
        AuthenticatedUser user = scopeSecurityService.requireCurrentUser();
        Map<String, Object> results = new LinkedHashMap<>();

        if (scopeSecurityService.canReadCollegeStructure()) {
            results.put("students", jdbcTemplate.queryForList(
                    "SELECT id, usn, full_name, department_id FROM students WHERE full_name LIKE ? OR usn LIKE ? LIMIT 15",
                    like, like));
            results.put("staff", jdbcTemplate.queryForList(
                    "SELECT id, employee_code, full_name, current_department_id FROM employees WHERE full_name LIKE ? OR employee_code LIKE ? LIMIT 15",
                    like, like));
        } else if (scopeSecurityService.hasRole("STUDENT")) {
            results.put("students", jdbcTemplate.queryForList(
                    "SELECT id, usn, full_name, department_id FROM students WHERE user_id = ? AND (full_name LIKE ? OR usn LIKE ?) LIMIT 5",
                    user.getUserId(), like, like));
            results.put("staff", Collections.emptyList());
        } else {
            results.put("students", Collections.emptyList());
            results.put("staff", Collections.emptyList());
        }

        results.put("departments", jdbcTemplate.queryForList(
                "SELECT id, code, name FROM departments WHERE active = TRUE AND (name LIKE ? OR code LIKE ?) LIMIT 15",
                like, like));
        results.put("subjects", jdbcTemplate.queryForList(
                "SELECT id, subject_code, subject_name, semester_number FROM subjects WHERE active = TRUE AND (subject_name LIKE ? OR subject_code LIKE ?) LIMIT 15",
                like, like));
        return results;
    }
}
