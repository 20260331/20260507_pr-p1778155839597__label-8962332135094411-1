package com.exam.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) throws Exception {
        log.info("Initializing database...");
        ClassPathResource resource = new ClassPathResource("schema.sql");
        String sql = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
        
        List<String> statements = parseSqlStatements(sql);
        
        for (String statement : statements) {
            try {
                jdbcTemplate.execute(statement);
                log.debug("Executed: {}", statement.substring(0, Math.min(50, statement.length())) + "...");
            } catch (Exception e) {
                log.warn("Statement failed: {} - Error: {}", 
                    statement.substring(0, Math.min(50, statement.length())), e.getMessage());
            }
        }

        migrateExamRecordTable();
        log.info("Database initialization completed");
    }

    private void migrateExamRecordTable() {
        try {
            List<Map<String, Object>> columns = jdbcTemplate.queryForList("PRAGMA table_info(exam_record)");
            boolean hasEndTime = columns.stream()
                    .anyMatch(col -> "end_time".equals(col.get("name")));
            boolean hasSubmitMode = columns.stream()
                    .anyMatch(col -> "submit_mode".equals(col.get("name")));

            if (!hasEndTime) {
                log.info("Migrating exam_record table: adding end_time column");
                jdbcTemplate.execute("ALTER TABLE exam_record ADD COLUMN end_time DATETIME");
                jdbcTemplate.execute("UPDATE exam_record SET end_time = DATETIME(start_time, '+120 minutes') WHERE end_time IS NULL");
            }

            if (!hasSubmitMode) {
                log.info("Migrating exam_record table: adding submit_mode column");
                jdbcTemplate.execute("ALTER TABLE exam_record ADD COLUMN submit_mode VARCHAR(20)");
            }

            if (!hasEndTime || !hasSubmitMode) {
                log.info("Migration completed");
            }
        } catch (Exception e) {
            log.warn("Migration check failed: {}", e.getMessage());
        }
    }
    
    private List<String> parseSqlStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        
        for (String line : sql.split("\n")) {
            String trimmedLine = line.trim();
            
            if (trimmedLine.isEmpty() || trimmedLine.startsWith("--")) {
                continue;
            }
            
            current.append(line).append("\n");
            
            if (trimmedLine.endsWith(";")) {
                String stmt = current.toString().trim();
                if (stmt.endsWith(";")) {
                    stmt = stmt.substring(0, stmt.length() - 1).trim();
                }
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current = new StringBuilder();
            }
        }
        
        return statements;
    }
}
