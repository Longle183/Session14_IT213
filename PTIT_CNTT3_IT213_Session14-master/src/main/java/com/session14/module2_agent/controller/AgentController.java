package com.session14.module2_agent.controller;

import com.session14.module2_agent.dto.ChatRequest;
import com.session14.module2_agent.dto.ChatResponse;
import com.session14.module2_agent.service.AgentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller cho Module 2 — Agent Điều phối Sự cố Tự động.
 *
 * <p><b>Endpoint chính:</b>
 * {@code POST /api/v1/operations/chat} — Nhận phản ánh ngôn ngữ tự nhiên từ khách hàng,
 * Agent tự động bóc tách thực thể, tạo phiếu sự cố và cập nhật trạng thái đơn hàng.
 */
@RestController
@RequestMapping("/api/v1/operations")
@RequiredArgsConstructor
@Slf4j
public class AgentController {

    private final AgentService agentService;

    /**
     * Tiếp nhận phản ánh sự cố từ khách hàng qua ngôn ngữ tự nhiên.
     *
     * <p><b>Ví dụ request body:</b>
     * <pre>
     * {
     *   "message": "Đơn RK-2026-001 của tôi gửi tuần trước bị ướt sũng hỏng đồ ở kho Hà Nội HN-01, đề nghị kiểm tra gấp"
     * }
     * </pre>
     *
     * <p><b>Luồng xử lý Agent:</b>
     * Tin nhắn → LLM phân tích → gọi createIncidentTool → gọi updateDeliveryStatusTool → phản hồi
     *
     * @param request body chứa tin nhắn phản ánh
     * @return phản hồi tổng hợp từ Agent
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        log.info("[Agent Controller] POST /api/v1/operations/chat — message length: {}",
                request.message() != null ? request.message().length() : 0);

        if (request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().body(
                    new ChatResponse("Tin nhắn không được để trống.", false)
            );
        }

        try {
            String reply = agentService.processIncidentMessage(request.message());
            return ResponseEntity.ok(new ChatResponse(reply, true));
        } catch (Exception e) {
            log.error("[Agent Controller] Lỗi không mong đợi: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(
                    new ChatResponse("Lỗi hệ thống. Vui lòng thử lại sau.", false)
            );
        }
    }
}
