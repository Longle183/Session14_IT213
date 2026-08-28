package com.session14.module3_mcp.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller cho Module 3 — MCP Analytics.
 *
 * <p>Endpoint này nhận câu hỏi ngôn ngữ tự nhiên về dữ liệu vận hành,
 * sử dụng ChatClient tích hợp MCP Tools để trả lời tự động.
 *
 * <p><b>Lưu ý kiến trúc:</b>
 * Trong môi trường học thuật, MCP Server và Client chạy trong cùng một ứng dụng.
 * ChatClient sẽ tự động khám phá các MCP Tools được đăng ký và gọi chúng khi cần.
 */
@RestController
@RequestMapping("/api/v1/mcp")
@RequiredArgsConstructor
@Slf4j
public class McpAnalyticsController {

    private final ChatModel chatModel;

    private static final String MCP_SYSTEM_PROMPT = """
            Bạn là trợ lý phân tích dữ liệu logistics thông minh của RikkeiExpress.
            Sử dụng các công cụ có sẵn để truy vấn dữ liệu vận hành và tạo báo cáo.
            
            Khi người dùng yêu cầu:
            - Thống kê đơn hàng → dùng queryDeliveriesByHub
            - Báo cáo bưu cục → dùng generateHubReport
            - Truy vấn SQL tùy chỉnh → dùng executeSafeSql
            
            Trả lời bằng tiếng Việt, trình bày rõ ràng với định dạng Markdown.
            """;

    /**
     * Phân tích dữ liệu vận hành qua ngôn ngữ tự nhiên.
     *
     * <p><b>Ví dụ requests:</b>
     * <pre>
     * POST /api/v1/mcp/query
     * { "question": "Tổng hợp số lượng đơn giao trễ của bưu cục HN-01" }
     *
     * { "question": "Tạo báo cáo hiệu suất bưu cục SG-02" }
     *
     * { "question": "Liệt kê 5 đơn hàng đang IN_TRANSIT tại HN-01" }
     * </pre>
     *
     * @param body JSON body chứa field {@code question}
     * @return kết quả phân tích dạng Markdown
     */
    @PostMapping("/query")
    public ResponseEntity<Map<String, Object>> query(@RequestBody Map<String, String> body) {
        String question = body.get("question");
        log.info("[MCP Controller] POST /api/v1/mcp/query: {}", question);

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Trường 'question' không được để trống.")
            );
        }

        try {
            // ── ChatClient tự động chọn và gọi MCP Tools phù hợp ─────────────
            ChatClient chatClient = ChatClient.builder(chatModel)
                    .defaultSystem(MCP_SYSTEM_PROMPT)
                    .build();

            String answer = chatClient.prompt()
                    .user(question)
                    .call()
                    .content();

            return ResponseEntity.ok(Map.of(
                    "question", question,
                    "answer", answer
            ));

        } catch (Exception e) {
            log.error("[MCP Controller] Lỗi khi phân tích: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(
                    Map.of("error", "Lỗi phân tích: " + e.getMessage())
            );
        }
    }
}
