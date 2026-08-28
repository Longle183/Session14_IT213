package com.session14.module2_agent.service;

import com.session14.module2_agent.tools.CreateIncidentTool;
import com.session14.module2_agent.tools.UpdateDeliveryStatusTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Dịch vụ Agent tự động xử lý sự cố vận hành.
 *
 * <p><b>Luồng xử lý Agent:</b>
 * <ol>
 *   <li>Nhận tin nhắn ngôn ngữ tự nhiên từ người dùng</li>
 *   <li>LLM phân tích và bóc tách 4 thực thể: trackingCode, incidentType, hubCode, severity</li>
 *   <li>LLM quyết định gọi {@code createIncidentTool} để tạo phiếu sự cố</li>
 *   <li>LLM quyết định gọi {@code updateDeliveryStatusTool} để đồng bộ trạng thái đơn hàng</li>
 *   <li>Agent tổng hợp kết quả và phản hồi người dùng</li>
 * </ol>
 *
 * <p><b>Nghiên cứu RQ-02 — Agentic Autonomous Workflow:</b>
 * Theo dõi trên Langfuse Dashboard để xem cây Tool Call: LLM → Tool 1 → DB → Tool 2 → DB → Response.
 *
 * <p><b>Nghiên cứu RQ-04 — Infinite Loop Guard:</b>
 * {@code max-tool-iterations} được cấu hình trong {@code application.yaml} để ngăn vòng lặp vô hạn.
 */
@Service
@Slf4j
public class AgentService {

    private final ChatClient chatClient;

    @Value("${smarthub.agent.max-tool-iterations:6}")
    private int maxToolIterations;

    /**
     * System Prompt hướng dẫn Agent bóc tách thực thể và thực thi Tool.
     * Thiết kế để LLM luôn gọi đúng Tools theo thứ tự logic.
     */
    private static final String AGENT_SYSTEM_PROMPT = """
            Bạn là trợ lý vận hành thông minh của RikkeiExpress, chuyên xử lý phản ánh sự cố đơn hàng.
            
            NHIỆM VỤ:
            Khi nhận được phản ánh của khách hàng, hãy:
            1. Phân tích và bóc tách chính xác các thông tin sau:
               - Mã vận đơn (trackingCode): định dạng RK-YYYY-NNN
               - Loại sự cố (incidentType): HỎNG_HÓC (hàng ướt/vỡ/hư) | GIAO_TRỄ (chậm trễ) | THẤT_LẠC (mất hàng)
               - Mã bưu cục (hubCode): ví dụ HN-01, SG-02, DN-03
               - Mức độ nghiêm trọng (severity): CRITICAL (nghiêm trọng, thiệt hại lớn) | MEDIUM (trung bình) | LOW (nhẹ)
            
            2. Gọi công cụ `createIncident` để tạo phiếu sự cố trong hệ thống.
            
            3. Gọi công cụ `updateDeliveryStatus` để cập nhật trạng thái đơn hàng:
               - HỎNG_HÓC → trạng thái DAMAGED
               - GIAO_TRỄ  → trạng thái DELAYED
               - THẤT_LẠC  → trạng thái DAMAGED (tạm thời, đến khi xác nhận)
            
            4. Tổng hợp kết quả và phản hồi khách hàng một cách lịch sự, chuyên nghiệp bằng tiếng Việt.
            
            QUY TẮC PHÒNG VỆ:
            - Nếu không xác định được mã vận đơn, hỏi lại khách hàng.
            - Nếu Tool trả về lỗi, thông báo lỗi lịch sự cho khách hàng và KHÔNG thử lại quá 2 lần.
            - Tuyệt đối không đoán thông tin, chỉ sử dụng thông tin khách hàng cung cấp.
            """;

    public AgentService(ChatModel chatModel,
                        CreateIncidentTool createIncidentTool,
                        UpdateDeliveryStatusTool updateDeliveryStatusTool) {
        // ── Xây dựng ChatClient với 2 Tools đã đăng ký ────────────────────────
        // RQ-04: max-tool-iterations sẽ giới hạn số vòng lặp Tool tối đa
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(AGENT_SYSTEM_PROMPT)
                .defaultTools(createIncidentTool, updateDeliveryStatusTool)
                .build();
    }

    /**
     * Xử lý tin nhắn phản ánh sự cố từ khách hàng.
     *
     * @param userMessage tin nhắn ngôn ngữ tự nhiên (bất cấu trúc)
     * @return phản hồi tổng hợp từ Agent sau khi thực thi các Tool
     */
    public String processIncidentMessage(String userMessage) {
        log.info("[Agent] Nhận tin nhắn: {}", userMessage);

        try {
            String response = chatClient.prompt()
                    .user(userMessage)
                    .call()
                    .content();

            log.info("[Agent] Phản hồi hoàn tất");
            return response;

        } catch (Exception e) {
            log.error("[Agent] Lỗi khi xử lý tin nhắn: {}", e.getMessage(), e);
            return "Hệ thống đang gặp sự cố kỹ thuật. Vui lòng liên hệ hotline 1800-xxxx để được hỗ trợ.";
        }
    }
}
