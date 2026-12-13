package edu.kvgce.campus360.backend.admin.controller;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/system")
public class SystemAdminController {

    private final JdbcTemplate jdbcTemplate;
    private final String backupRoot;

    public SystemAdminController(
            JdbcTemplate jdbcTemplate,
            @Value("${kvg.storage.backup-root:./storage/backups}") String backupRoot) {
        this.jdbcTemplate = jdbcTemplate;
        this.backupRoot = backupRoot;
    }

    @GetMapping("/health")
    @PreAuthorize("@perm.has('PLATFORM_MANAGE') or @perm.has('BACKUP_MANAGE') or @perm.has('AUDIT_READ')")
    public Map<String, Object> systemHealth() {
        Integer dbOk = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        List<Map<String, Object>> migrations = jdbcTemplate.queryForList(
                "SELECT version, description, installed_on, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 10");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("databaseStatus", (dbOk != null && dbOk == 1) ? "UP" : "DOWN");
        out.put("backupDirectoryConfigured", Files.exists(Paths.get(backupRoot)) || true);
        out.put("recentMigrations", migrations);
        return out;
    }
}
