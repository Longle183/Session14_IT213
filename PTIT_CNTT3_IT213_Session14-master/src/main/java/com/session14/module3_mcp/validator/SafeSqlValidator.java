package com.session14.module3_mcp.validator;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Bộ kiểm duyệt câu lệnh SQL an toàn cho MCP Server.
 *
 * <p><b>Nghiên cứu RQ-03 — Phòng vệ an toàn dữ liệu:</b>
 * Ngăn chặn triệt để các câu lệnh SQL nguy hiểm khi AI tạo câu truy vấn:
 * <ul>
 *   <li>Chỉ cho phép lệnh {@code SELECT}</li>
 *   <li>Tự động thêm {@code LIMIT} nếu thiếu (tránh trả về quá nhiều dữ liệu)</li>
 *   <li>Từ chối mọi lệnh phá hoại: {@code DROP, DELETE, UPDATE, ALTER, TRUNCATE, INSERT}</li>
 *   <li>Phòng chặn SQL Injection qua kiểm tra comment và ký tự đặc biệt</li>
 * </ul>
 */
@Component
@Slf4j
public class SafeSqlValidator {

    @Value("${smarthub.mcp.sql.max-limit:100}")
    private int maxLimit;

    /** Danh sách từ khóa SQL nguy hiểm bị cấm tuyệt đối */
    private static final List<String> FORBIDDEN_KEYWORDS = List.of(
            "DROP", "DELETE", "UPDATE", "ALTER", "TRUNCATE",
            "INSERT", "MERGE", "CREATE", "GRANT", "REVOKE",
            "EXEC", "EXECUTE", "CALL", "SP_", "XP_"
    );

    /** Pattern phát hiện SQL Injection qua comment */
    private static final Pattern SQL_COMMENT_PATTERN =
            Pattern.compile("(--|/\\*|\\*/|;\\s*--)", Pattern.CASE_INSENSITIVE);

    /** Pattern phát hiện multiple statements */
    private static final Pattern MULTIPLE_STATEMENT_PATTERN =
            Pattern.compile(";\\s*\\w", Pattern.CASE_INSENSITIVE);

    /**
     * Kết quả kiểm duyệt SQL.
     *
     * @param valid     {@code true} nếu câu lệnh an toàn và được phép thực thi
     * @param safeSql   câu lệnh SQL đã được xử lý an toàn (thêm LIMIT nếu cần)
     * @param reason    lý do từ chối (nếu {@code valid = false})
     */
    public record ValidationResult(boolean valid, String safeSql, String reason) {
        public static ValidationResult ok(String sql) {
            return new ValidationResult(true, sql, null);
        }
        public static ValidationResult reject(String reason) {
            return new ValidationResult(false, null, reason);
        }
    }

    /**
     * Kiểm duyệt và làm sạch câu lệnh SQL.
     *
     * @param sql câu lệnh SQL do AI tạo ra
     * @return {@link ValidationResult} chứa kết quả kiểm duyệt
     */
    public ValidationResult validate(String sql) {
        if (sql == null || sql.isBlank()) {
            return ValidationResult.reject("Câu lệnh SQL không được để trống.");
        }

        String trimmed = sql.trim();
        String upperSql = trimmed.toUpperCase();

        // ── 1. Kiểm tra SQL Injection qua comment ─────────────────────────────
        if (SQL_COMMENT_PATTERN.matcher(trimmed).find()) {
            log.warn("[SafeSQL] Phát hiện SQL comment nguy hiểm: {}", trimmed);
            return ValidationResult.reject("Phát hiện SQL comment nguy hiểm. Câu lệnh bị từ chối.");
        }

        // ── 2. Kiểm tra multiple statements (ngăn chain attacks) ─────────────
        if (MULTIPLE_STATEMENT_PATTERN.matcher(trimmed).find()) {
            log.warn("[SafeSQL] Phát hiện multiple statements: {}", trimmed);
            return ValidationResult.reject("Không cho phép nhiều câu lệnh SQL trong một request.");
        }

        // ── 3. Kiểm tra từ khóa nguy hiểm ─────────────────────────────────────
        for (String forbidden : FORBIDDEN_KEYWORDS) {
            // Kiểm tra từ khóa đứng riêng (không phải substring của từ khác)
            Pattern pattern = Pattern.compile(
                    "\\b" + Pattern.quote(forbidden) + "\\b",
                    Pattern.CASE_INSENSITIVE
            );
            if (pattern.matcher(trimmed).find()) {
                log.warn("[SafeSQL] Phát hiện từ khóa bị cấm '{}' trong: {}", forbidden, trimmed);
                return ValidationResult.reject(
                        String.format("Từ khóa SQL bị cấm: '%s'. Chỉ cho phép câu lệnh SELECT.", forbidden)
                );
            }
        }

        // ── 4. Bắt buộc phải bắt đầu bằng SELECT ──────────────────────────────
        if (!upperSql.startsWith("SELECT") && !upperSql.startsWith("WITH")) {
            log.warn("[SafeSQL] Câu lệnh không phải SELECT: {}", trimmed);
            return ValidationResult.reject(
                    "Chỉ cho phép câu lệnh SELECT hoặc WITH (CTE). Câu lệnh bị từ chối."
            );
        }

        // ── 5. Tự động thêm LIMIT nếu không có ────────────────────────────────
        String safeSql = ensureLimit(trimmed, upperSql);

        log.info("[SafeSQL] Câu lệnh được chấp nhận: {}", safeSql);
        return ValidationResult.ok(safeSql);
    }

    /**
     * Tự động thêm {@code LIMIT maxLimit} nếu câu lệnh không có LIMIT.
     * Đảm bảo không trả về quá nhiều dữ liệu một lúc.
     */
    private String ensureLimit(String sql, String upperSql) {
        if (!upperSql.contains("LIMIT")) {
            // Xóa dấu chấm phẩy cuối nếu có, rồi thêm LIMIT
            String withoutSemicolon = sql.endsWith(";")
                    ? sql.substring(0, sql.length() - 1).trim()
                    : sql;
            return withoutSemicolon + " LIMIT " + maxLimit;
        }
        return sql;
    }
}
