package com.session14.module2_agent.dto;

/**
 * DTO đầu vào cho {@code CreateIncidentTool}.
 * LLM sẽ điền các trường này sau khi bóc tách từ tin nhắn khách hàng.
 *
 * <p><b>Mô tả các trường để LLM sinh đúng JSON Schema:</b>
 * <ul>
 *   <li>{@code trackingCode}  — Mã vận đơn, định dạng RK-YYYY-NNN (ví dụ: RK-2026-001)</li>
 *   <li>{@code incidentType}  — Loại sự cố: HỎNG_HÓC | GIAO_TRỄ | THẤT_LẠC</li>
 *   <li>{@code hubCode}       — Mã bưu cục: HN-01 | SG-02 | DN-03 | ...</li>
 *   <li>{@code severity}      — Mức độ nghiêm trọng: LOW | MEDIUM | CRITICAL</li>
 *   <li>{@code description}   — Mô tả chi tiết sự cố, tóm tắt từ lời phản ánh của khách hàng</li>
 * </ul>
 */
public record CreateIncidentInput(
        String trackingCode,
        String incidentType,
        String hubCode,
        String severity,
        String description
) {
}
