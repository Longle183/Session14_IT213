package com.session14.module2_agent.tools;

import com.session14.entity.Incident;
import com.session14.entity.repository.DeliveryRepository;
import com.session14.entity.repository.IncidentRepository;
import com.session14.module2_agent.dto.CreateIncidentInput;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * Java Tool: Tạo phiếu sự cố mới trong bảng {@code incidents}.
 *
 * <p>Tool này được đăng ký vào {@code ChatClient} thông qua
 * {@code .defaultTools(createIncidentTool)} trong {@code AgentService}.
 * LLM sẽ quyết định gọi tool này sau khi bóc tách đủ 4 thực thể từ tin nhắn khách hàng.
 *
 * <p><b>Nghiên cứu RQ-02 — Lập trình phòng thủ (Zero Crash Policy):</b>
 * Mọi ngoại lệ đều được bắt và trả về chuỗi lỗi thân thiện để Agent
 * thông báo lại cho người dùng thay vì làm sập ứng dụng.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class CreateIncidentTool {

    private final IncidentRepository incidentRepository;
    private final DeliveryRepository deliveryRepository;

    /**
     * Tạo phiếu sự cố mới trong CSDL.
     *
     * <p><b>Mô tả cho LLM (Spring AI sẽ đưa vào Tool Schema):</b>
     * Tạo một phiếu sự cố mới trong hệ thống khi khách hàng phản ánh vấn đề với đơn hàng.
     * Bắt buộc cung cấp đầy đủ: mã vận đơn, loại sự cố, mã bưu cục, mức độ nghiêm trọng và mô tả.
     *
     * @param input DTO chứa thông tin sự cố do LLM bóc tách từ tin nhắn
     * @return thông báo kết quả xử lý (thành công hoặc lỗi chi tiết)
     */
    @Tool(description = """
            Tạo một phiếu sự cố mới trong hệ thống khi khách hàng phản ánh vấn đề với đơn hàng.
            Các tham số bắt buộc:
            - trackingCode: mã vận đơn (định dạng RK-YYYY-NNN, ví dụ: RK-2026-001)
            - incidentType: loại sự cố (một trong: HỎNG_HÓC, GIAO_TRỄ, THẤT_LẠC)
            - hubCode: mã bưu cục (ví dụ: HN-01, SG-02, DN-03)
            - severity: mức độ nghiêm trọng (một trong: LOW, MEDIUM, CRITICAL)
            - description: mô tả chi tiết sự cố tóm tắt từ lời phản ánh của khách hàng
            """)
    public String createIncident(CreateIncidentInput input) {
        log.info("[Agent Tool] createIncident được gọi với input: {}", input);

        try {
            // ── Kiểm tra đầu vào null/rỗng ────────────────────────────────────
            if (input == null) {
                return "Lỗi: Không nhận được thông tin sự cố. Vui lòng cung cấp đầy đủ các trường bắt buộc.";
            }
            if (input.trackingCode() == null || input.trackingCode().isBlank()) {
                return "Lỗi: Mã vận đơn (trackingCode) không được để trống.";
            }
            if (input.incidentType() == null || input.incidentType().isBlank()) {
                return "Lỗi: Loại sự cố (incidentType) không được để trống. Giá trị hợp lệ: HỎNG_HÓC, GIAO_TRỄ, THẤT_LẠC.";
            }
            if (input.severity() == null || input.severity().isBlank()) {
                return "Lỗi: Mức độ nghiêm trọng (severity) không được để trống. Giá trị hợp lệ: LOW, MEDIUM, CRITICAL.";
            }

            // ── Kiểm tra mã vận đơn tồn tại trong CSDL (Defensive Programming) ──
            boolean deliveryExists = deliveryRepository.findByTrackingCode(input.trackingCode()).isPresent();
            if (!deliveryExists) {
                log.warn("[Agent Tool] Mã vận đơn không tồn tại: {}", input.trackingCode());
                return String.format(
                        "Không tìm thấy đơn hàng với mã vận đơn '%s' trong hệ thống. " +
                        "Vui lòng kiểm tra lại mã vận đơn và thử lại.",
                        input.trackingCode()
                );
            }

            // ── Tạo và lưu phiếu sự cố ────────────────────────────────────────
            Incident incident = Incident.builder()
                    .trackingCode(input.trackingCode())
                    .incidentType(input.incidentType())
                    .hubCode(input.hubCode() != null ? input.hubCode() : "UNKNOWN")
                    .severity(input.severity())
                    .description(input.description() != null ? input.description() : "Không có mô tả chi tiết")
                    .status("OPEN")
                    .build();

            Incident saved = incidentRepository.save(incident);
            log.info("[Agent Tool] Đã tạo phiếu sự cố ID={} cho đơn {}", saved.getId(), input.trackingCode());

            return String.format(
                    "✅ Đã tạo phiếu sự cố thành công! " +
                    "Mã phiếu: #%d | Đơn hàng: %s | Loại: %s | Mức độ: %s | Trạng thái: OPEN",
                    saved.getId(), saved.getTrackingCode(),
                    saved.getIncidentType(), saved.getSeverity()
            );

        } catch (Exception e) {
            // ── Zero Crash Policy: bắt mọi ngoại lệ, trả lời thân thiện ────────
            log.error("[Agent Tool] Lỗi khi tạo phiếu sự cố: {}", e.getMessage(), e);
            return "Lỗi hệ thống khi tạo phiếu sự cố: " + e.getMessage() +
                   ". Vui lòng liên hệ bộ phận kỹ thuật để được hỗ trợ.";
        }
    }
}
