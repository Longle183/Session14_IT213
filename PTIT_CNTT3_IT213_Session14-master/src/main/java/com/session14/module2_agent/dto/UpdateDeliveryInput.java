package com.session14.module2_agent.dto;

/**
 * DTO đầu vào cho {@code UpdateDeliveryStatusTool}.
 * LLM điền vào để cập nhật trạng thái đơn hàng trong bảng {@code deliveries}.
 *
 * <p><b>Mô tả các trường:</b>
 * <ul>
 *   <li>{@code trackingCode} — Mã vận đơn cần cập nhật (ví dụ: RK-2026-001)</li>
 *   <li>{@code newStatus}    — Trạng thái mới: DAMAGED | DELAYED | IN_TRANSIT | DELIVERED</li>
 * </ul>
 */
public record UpdateDeliveryInput(
        String trackingCode,
        String newStatus
) {
}
