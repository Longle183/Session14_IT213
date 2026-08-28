package com.session14.module2_agent.tools;

import com.session14.entity.repository.DeliveryRepository;
import com.session14.module2_agent.dto.UpdateDeliveryInput;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Java Tool: Cập nhật trạng thái đơn hàng trong bảng {@code deliveries}.
 *
 * <p>Tool này được Agent gọi sau khi {@link CreateIncidentTool} đã tạo phiếu sự cố thành công.
 * Cập nhật trạng thái phản ánh thực tế: đơn hỏng → DAMAGED, đơn trễ → DELAYED.
 *
 * <p><b>Nghiên cứu RQ-02 — Zero Crash Policy:</b>
 * Kiểm tra tồn tại trước khi cập nhật, bắt toàn bộ ngoại lệ.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class UpdateDeliveryStatusTool {

    private final DeliveryRepository deliveryRepository;

    /** Danh sách trạng thái hợp lệ */
    private static final Set<String> VALID_STATUSES =
            Set.of("IN_TRANSIT", "DELIVERED", "DELAYED", "DAMAGED");

    /**
     * Cập nhật trạng thái giao hàng của một đơn hàng.
     *
     * <p><b>Mô tả cho LLM:</b>
     * Cập nhật trạng thái của đơn hàng trong hệ thống. Dùng sau khi đã tạo phiếu sự cố.
     * Trạng thái hợp lệ: IN_TRANSIT, DELIVERED, DELAYED, DAMAGED.
     *
     * @param input DTO chứa mã vận đơn và trạng thái mới
     * @return thông báo kết quả cập nhật
     */
    @Tool(description = """
            Cập nhật trạng thái giao hàng của đơn hàng trong hệ thống.
            Thường được gọi sau khi tạo phiếu sự cố để đồng bộ trạng thái.
            Tham số:
            - trackingCode: mã vận đơn cần cập nhật (ví dụ: RK-2026-001)
            - newStatus: trạng thái mới (một trong: IN_TRANSIT, DELIVERED, DELAYED, DAMAGED)
            """)
    @Transactional
    public String updateDeliveryStatus(UpdateDeliveryInput input) {
        log.info("[Agent Tool] updateDeliveryStatus được gọi: trackingCode={}, newStatus={}",
                input.trackingCode(), input.newStatus());

        try {
            // ── Kiểm tra đầu vào ──────────────────────────────────────────────
            if (input.trackingCode() == null || input.trackingCode().isBlank()) {
                return "Lỗi: Mã vận đơn (trackingCode) không được để trống.";
            }

            String newStatus = input.newStatus();
            if (newStatus == null || !VALID_STATUSES.contains(newStatus.toUpperCase())) {
                return String.format(
                        "Lỗi: Trạng thái '%s' không hợp lệ. Các trạng thái được chấp nhận: %s",
                        newStatus, VALID_STATUSES
                );
            }

            // ── Kiểm tra đơn hàng tồn tại ─────────────────────────────────────
            boolean exists = deliveryRepository.findByTrackingCode(input.trackingCode()).isPresent();
            if (!exists) {
                log.warn("[Agent Tool] Không tìm thấy đơn hàng: {}", input.trackingCode());
                return String.format(
                        "Không tìm thấy đơn hàng '%s'. Không thể cập nhật trạng thái.",
                        input.trackingCode()
                );
            }

            // ── Thực hiện cập nhật ─────────────────────────────────────────────
            int updated = deliveryRepository.updateStatusByTrackingCode(
                    input.trackingCode(),
                    newStatus.toUpperCase()
            );

            if (updated > 0) {
                log.info("[Agent Tool] Đã cập nhật trạng thái đơn {} → {}", input.trackingCode(), newStatus);
                return String.format(
                        "✅ Đã cập nhật trạng thái đơn hàng '%s' thành '%s' thành công.",
                        input.trackingCode(), newStatus.toUpperCase()
                );
            } else {
                return String.format("Không có bản ghi nào được cập nhật cho đơn '%s'.", input.trackingCode());
            }

        } catch (Exception e) {
            // ── Zero Crash Policy ──────────────────────────────────────────────
            log.error("[Agent Tool] Lỗi khi cập nhật trạng thái đơn hàng: {}", e.getMessage(), e);
            return "Lỗi hệ thống khi cập nhật trạng thái: " + e.getMessage();
        }
    }
}
