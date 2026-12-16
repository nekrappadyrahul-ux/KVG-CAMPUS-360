package edu.kvgce.campus360.backend.dashboard.service;

import edu.kvgce.campus360.backend.security.service.AuthenticatedUser;
import edu.kvgce.campus360.backend.security.service.ScopeSecurityService;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final JdbcTemplate jdbcTemplate;
    private final ScopeSecurityService scopeSecurityService;

    public DashboardService(JdbcTemplate jdbcTemplate, ScopeSecurityService scopeSecurityService) {
        this.jdbcTemplate = jdbcTemplate;
        this.scopeSecurityService = scopeSecurityService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardSummary() {
        AuthenticatedUser user = scopeSecurityService.requireCurrentUser();
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("username", user.getUsername());
        summary.put("roles", user.getRoleCodes());

        if (scopeSecurityService.canReadCollegeStructure() || scopeSecurityService.has("AUDIT_READ")) {
            summary.put("scope", "COLLEGE");
            summary.put("totalStudents", queryCount("SELECT COUNT(*) FROM students"));
            summary.put("activeStaff", queryCount("SELECT COUNT(*) FROM employees WHERE employment_status = 'ACTIVE'"));
            summary.put("departments", queryCount("SELECT COUNT(*) FROM departments WHERE active = TRUE"));
            summary.put("programmes", queryCount("SELECT COUNT(*) FROM programmes WHERE active = TRUE"));
            summary.put("activeAnnouncements", queryCount("SELECT COUNT(*) FROM announcements WHERE status = 'PUBLISHED'"));
            summary.put("activeBacklogs", queryCount("SELECT COUNT(*) FROM backlog_records WHERE cleared = FALSE"));
            summary.put("openServiceRequests", queryCount("SELECT COUNT(*) FROM service_requests WHERE status NOT IN ('RESOLVED','CLOSED')"));
            summary.put("occupiedHostelBeds", queryCount("SELECT COUNT(*) FROM hostel_beds WHERE occupied = TRUE"));
            summary.put("totalHostelBeds", queryCount("SELECT COUNT(*) FROM hostel_beds"));
            summary.put("totalFeeCollected", queryDecimal("SELECT COALESCE(SUM(amount), 0) FROM payments WHERE payment_status = 'COMPLETED'"));
            summary.put("upcomingPlacements", queryCount("SELECT COUNT(*) FROM placements"));
            summary.put("activeProjects", queryCount("SELECT COUNT(*) FROM projects"));
            return summary;
        }

        if (scopeSecurityService.has("DEPARTMENT_MANAGE_OWN")) {
            Long deptId = user.getAssignments().stream()
                    .map(a -> a.departmentId())
                    .filter(id -> id != null)
                    .findFirst().orElse(null);
            if (deptId != null) {
                summary.put("scope", "DEPARTMENT");
                summary.put("departmentId", deptId);
                summary.put("departmentStudents", queryCount("SELECT COUNT(*) FROM students WHERE department_id = ?", deptId));
                summary.put("departmentStaff", queryCount("SELECT COUNT(*) FROM employees WHERE current_department_id = ? AND employment_status = 'ACTIVE'", deptId));
                summary.put("departmentBacklogs", queryCount("SELECT COUNT(*) FROM backlog_records br JOIN students s ON br.student_id = s.id WHERE s.department_id = ? AND br.cleared = FALSE", deptId));
                summary.put("unreadNotifications", queryCount("SELECT COUNT(*) FROM notifications WHERE recipient_user_id = ? AND is_read = FALSE", user.getUserId()));
                return summary;
            }
        }

        if (scopeSecurityService.hasRole("STUDENT")) {
            summary.put("scope", "STUDENT");
            Long studentId = jdbcTemplate.query(
                    "SELECT id FROM students WHERE user_id = ? LIMIT 1",
                    rs -> rs.next() ? rs.getLong(1) : null, user.getUserId());
            summary.put("studentId", studentId);
            if (studentId != null) {
                summary.put("activeBacklogs", queryCount("SELECT COUNT(*) FROM backlog_records WHERE student_id = ? AND cleared = FALSE", studentId));
                summary.put("pendingFeeBalance", queryDecimal("SELECT COALESCE(SUM(total_amount - paid_amount), 0) FROM invoices WHERE student_id = ? AND status IN ('PENDING','PARTIALLY_PAID')", studentId));
                summary.put("unreadNotifications", queryCount("SELECT COUNT(*) FROM notifications WHERE recipient_user_id = ? AND is_read = FALSE", user.getUserId()));
            }
            return summary;
        }

        summary.put("scope", "PERSONAL");
        summary.put("unreadNotifications", queryCount("SELECT COUNT(*) FROM notifications WHERE recipient_user_id = ? AND is_read = FALSE", user.getUserId()));
        summary.put("myServiceRequests", queryCount("SELECT COUNT(*) FROM service_requests WHERE requester_user_id = ?", user.getUserId()));
        return summary;
    }

    private long queryCount(String sql, Object... args) {
        Long val = jdbcTemplate.queryForObject(sql, Long.class, args);
        return val != null ? val : 0L;
    }

    private BigDecimal queryDecimal(String sql, Object... args) {
        BigDecimal val = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return val != null ? val : BigDecimal.ZERO;
    }
}
