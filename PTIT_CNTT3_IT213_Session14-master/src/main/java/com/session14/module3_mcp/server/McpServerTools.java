package com.session14.module3_mcp.server;

import com.session14.entity.Delivery;
import com.session14.entity.Incident;
import com.session14.entity.repository.DeliveryRepository;
import com.session14.entity.repository.IncidentRepository;
import com.session14.module3_mcp.validator.SafeSqlValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Tập hợp các Tool được công khai qua MCP Server (Stdio Transport).
 *
 * <p><b>Nghiên cứu RQ-03 — Model Context Protocol:</b>
 * Các phương thức {@code @Tool} ở đây được Spring AI MCP Server tự động
 * chuyển đổi thành MCP Tool Definitions theo JSON Schema chuẩn.
 * AI Client (ở module khác hoặc bên ngoài) có thể khám phá và gọi các tool này
 * qua giao thức MCP mà không cần biết chi tiết cài đặt.
 *
 * <p><b>Bảo mật:</b>
 * Mọi câu lệnh SQL do AI tạo ra đều phải qua {@link SafeSqlValidator}
 * trước khi thực thi. Chỉ SELECT được phép.
 *
 * <p><b>Lưu ý Stdio Pollution:</b>
 * TUYỆT ĐỐI không dùng {@code System.out.println} trong class này.
 * Dùng SLF4J Logger (ghi ra stderr theo cấu hình logback-spring.xml).
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class McpServerTools {

    private final DeliveryRepository deliveryRepository;
    private final IncidentRepository incidentRepository;
    private final SafeSqlValidator safeSqlValidator;
    private final JdbcTemplate jdbcTemplate;

    // ══════════════════════════════════════════════════════════════════════════
    // Tool 1: Truy vấn đơn hàng theo bưu cục
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Lấy danh sách đơn hàng của một bưu cục cụ thể.
     *
     * @param hubCode mã bưu cục cần truy vấn (ví dụ: HN-01, SG-02)
     * @param status  lọc theo trạng thái (tùy chọn; null = lấy tất cả)
     * @return thông tin đơn hàng dạng Markdown table
     */
    @Tool(description = """
            Truy vấn danh sách đơn hàng của một bưu cục. Có thể lọc theo trạng thái.
            Tham số:
            - hubCode: mã bưu cục (ví dụ: HN-01, SG-02, DN-03)
            - status: lọc theo trạng thái đơn hàng (IN_TRANSIT | DELIVERED | DELAYED | DAMAGED | null để lấy tất cả)
            """)
    public String queryDeliveriesByHub(String hubCode, String status) {
        log.info("[MCP Tool] queryDeliveriesByHub: hubCode={}, status={}", hubCode, status);

        try {
            List<Delivery> deliveries;

            if (status == null || status.isBlank()) {
                deliveries = deliveryRepository.findByHubCode(hubCode);
            } else {
                deliveries = deliveryRepository.findByHubCodeAndStatus(hubCode, status.toUpperCase());
            }

            if (deliveries.isEmpty()) {
                return String.format("Không tìm thấy đơn hàng nào tại bưu cục **%s**" +
                        (status != null ? " với trạng thái " + status : "") + ".", hubCode);
            }

            return buildDeliveryMarkdownTable(hubCode, deliveries);

        } catch (Exception e) {
            log.error("[MCP Tool] Lỗi queryDeliveriesByHub: {}", e.getMessage(), e);
            return "Lỗi khi truy vấn đơn hàng: " + e.getMessage();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Tool 2: Báo cáo tổng hợp hiệu suất bưu cục
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Tổng hợp báo cáo hiệu suất vận hành của một bưu cục dạng Markdown.
     *
     * @param hubCode mã bưu cục cần báo cáo
     * @return báo cáo tổng hợp dạng Markdown
     */
    @Tool(description = """
            Tạo báo cáo tổng hợp hiệu suất vận hành của một bưu cục, bao gồm:
            - Tổng số đơn hàng theo từng trạng thái
            - Số sự cố đang mở (OPEN)
            - Danh sách sự cố nghiêm trọng (CRITICAL)
            Tham số:
            - hubCode: mã bưu cục (ví dụ: HN-01, SG-02)
            """)
    public String generateHubReport(String hubCode) {
        log.info("[MCP Tool] generateHubReport: hubCode={}", hubCode);

        try {
            // Thống kê đơn hàng
            long totalDeliveries = deliveryRepository.findByHubCode(hubCode).size();
            long inTransit      = deliveryRepository.countByHubCodeAndStatus(hubCode, "IN_TRANSIT");
            long delivered      = deliveryRepository.countByHubCodeAndStatus(hubCode, "DELIVERED");
            long delayed        = deliveryRepository.countByHubCodeAndStatus(hubCode, "DELAYED");
            long damaged        = deliveryRepository.countByHubCodeAndStatus(hubCode, "DAMAGED");

            // Thống kê sự cố
            long openIncidents     = incidentRepository.countByHubCodeAndStatus(hubCode, "OPEN");
            List<Incident> criticals = incidentRepository.findByHubCodeAndSeverity(hubCode, "CRITICAL");

            StringBuilder report = new StringBuilder();
            report.append("# 📊 Báo Cáo Hiệu Suất Bưu Cục ").append(hubCode).append("\n\n");
            report.append("## Tổng Quan Đơn Hàng\n\n");
            report.append("| Trạng thái | Số lượng |\n");
            report.append("|---|---|\n");
            report.append("| 🚚 Đang vận chuyển (IN_TRANSIT) | ").append(inTransit).append(" |\n");
            report.append("| ✅ Đã giao (DELIVERED)           | ").append(delivered).append(" |\n");
            report.append("| ⏰ Giao trễ (DELAYED)            | ").append(delayed).append(" |\n");
            report.append("| 💔 Hỏng hóc (DAMAGED)           | ").append(damaged).append(" |\n");
            report.append("| **Tổng cộng**                   | **").append(totalDeliveries).append("** |\n\n");

            report.append("## Tình Trạng Sự Cố\n\n");
            report.append("- **Sự cố đang xử lý (OPEN):** ").append(openIncidents).append("\n");
            report.append("- **Sự cố CRITICAL:** ").append(criticals.size()).append("\n\n");

            if (!criticals.isEmpty()) {
                report.append("### ⚠️ Danh Sách Sự Cố Nghiêm Trọng (CRITICAL)\n\n");
                report.append("| Mã vận đơn | Loại sự cố | Mô tả |\n");
                report.append("|---|---|---|\n");
                for (Incident inc : criticals) {
                    report.append("| ").append(inc.getTrackingCode())
                          .append(" | ").append(inc.getIncidentType())
                          .append(" | ").append(inc.getDescription()).append(" |\n");
                }
            }

            report.append("\n---\n*Báo cáo tự động bởi SmartHub MCP Analytics*");
            return report.toString();

        } catch (Exception e) {
            log.error("[MCP Tool] Lỗi generateHubReport: {}", e.getMessage(), e);
            return "Lỗi khi tạo báo cáo: " + e.getMessage();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Tool 3: Thực thi câu truy vấn SQL an toàn (Safe SQL Execution)
    // ══════════════════════════════════════════════════════════════════════════

    /**
     * Thực thi câu lệnh SQL SELECT do AI tạo ra, thông qua bộ lọc an toàn.
     *
     * @param sql câu lệnh SQL (chỉ SELECT được chấp nhận)
     * @return kết quả truy vấn dạng Markdown table hoặc thông báo lỗi
     */
    @Tool(description = """
            Thực thi câu lệnh SQL SELECT để truy vấn dữ liệu vận chuyển.
            CHỈ cho phép câu lệnh SELECT. Mọi câu lệnh thay đổi dữ liệu sẽ bị từ chối.
            Câu lệnh sẽ tự động bị giới hạn tối đa 100 kết quả.
            Tham số:
            - sql: câu lệnh SQL SELECT cần thực thi
            """)
    public String executeSafeSql(String sql) {
        log.info("[MCP Tool] executeSafeSql: {}", sql);

        // ── Kiểm duyệt câu lệnh SQL qua SafeSqlValidator ──────────────────────
        SafeSqlValidator.ValidationResult validation = safeSqlValidator.validate(sql);

        if (!validation.valid()) {
            log.warn("[MCP Tool] SQL bị từ chối: {}", validation.reason());
            return "❌ Câu lệnh SQL bị từ chối vì lý do bảo mật: " + validation.reason();
        }

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(validation.safeSql());

            if (rows.isEmpty()) {
                return "Truy vấn thành công nhưng không có dữ liệu.";
            }

            return buildQueryResultMarkdown(validation.safeSql(), rows);

        } catch (Exception e) {
            log.error("[MCP Tool] Lỗi thực thi SQL: {}", e.getMessage(), e);
            return "Lỗi khi thực thi SQL: " + e.getMessage();
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    // Utility: Xây dựng Markdown table
    // ══════════════════════════════════════════════════════════════════════════

    private String buildDeliveryMarkdownTable(String hubCode, List<Delivery> deliveries) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Danh Sách Đơn Hàng — Bưu Cục ").append(hubCode).append("\n\n");
        sb.append("| Mã vận đơn | Khách hàng | Trạng thái | COD (VNĐ) |\n");
        sb.append("|---|---|---|---|\n");
        for (Delivery d : deliveries) {
            sb.append("| ").append(d.getTrackingCode())
              .append(" | ").append(d.getCustomerName())
              .append(" | ").append(d.getStatus())
              .append(" | ").append(d.getCodAmount()).append(" |\n");
        }
        sb.append("\n**Tổng:** ").append(deliveries.size()).append(" đơn hàng");
        return sb.toString();
    }

    private String buildQueryResultMarkdown(String sql, List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Kết Quả Truy Vấn\n\n");
        sb.append("```sql\n").append(sql).append("\n```\n\n");

        // Header
        List<String> columns = rows.get(0).keySet().stream().toList();
        sb.append("| ").append(String.join(" | ", columns)).append(" |\n");
        sb.append("|").append("---|".repeat(columns.size())).append("\n");

        // Rows
        for (Map<String, Object> row : rows) {
            sb.append("| ");
            sb.append(columns.stream()
                    .map(col -> String.valueOf(row.getOrDefault(col, "")))
                    .reduce((a, b) -> a + " | " + b).orElse(""));
            sb.append(" |\n");
        }

        sb.append("\n**Tổng:** ").append(rows.size()).append(" kết quả");
        return sb.toString();
    }
}
