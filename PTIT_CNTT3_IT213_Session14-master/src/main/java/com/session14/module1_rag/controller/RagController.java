package com.session14.module1_rag.controller;

import com.session14.module1_rag.service.DocumentIngestionService;
import com.session14.module1_rag.service.RagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller cho Module 1 — RAG Tra cứu Quy chế.
 *
 * <p><b>Endpoints:</b>
 * <ul>
 *   <li>{@code GET  /api/v1/rag/ask?question=...} — Tra cứu chính sách bằng câu hỏi tự nhiên</li>
 *   <li>{@code POST /api/v1/rag/ingest}           — Nạp lại tài liệu vào Vector Store</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/rag")
@RequiredArgsConstructor
@Slf4j
public class RagController {

    private final RagService ragService;
    private final DocumentIngestionService documentIngestionService;

    /**
     * Tra cứu tri thức quy chế vận chuyển bằng câu hỏi ngôn ngữ tự nhiên.
     *
     * <p><b>Ví dụ request:</b>
     * {@code GET /api/v1/rag/ask?question=Mức bồi thường khi hàng bị mất là bao nhiêu?}
     *
     * <p><b>Ví dụ response:</b>
     * <pre>
     * {
     *   "question": "Mức bồi thường khi hàng bị mất là bao nhiêu?",
     *   "answer": "Theo Điều 6, Khoản 6.2 của Quy chế vận chuyển RikkeiExpress...",
     *   "model": "gpt-4o-mini"
     * }
     * </pre>
     *
     * @param question câu hỏi tra cứu (bắt buộc)
     * @return câu trả lời kèm trích dẫn nguồn tài liệu
     */
    @GetMapping("/ask")
    public ResponseEntity<Map<String, Object>> ask(
            @RequestParam String question) {

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Tham số 'question' không được để trống.")
            );
        }

        log.info("[RAG Controller] GET /api/v1/rag/ask?question={}", question);
        Map<String, Object> result = ragService.askQuestion(question);
        return ResponseEntity.ok(result);
    }

    /**
     * Nạp lại toàn bộ tài liệu từ {@code resources/docs/} vào Vector Store.
     * Dùng khi cập nhật tài liệu quy chế mới.
     *
     * @return số lượng chunk đã nạp
     */
    @PostMapping("/ingest")
    public ResponseEntity<Map<String, Object>> ingest() {
        log.info("[RAG Controller] POST /api/v1/rag/ingest — Bắt đầu nạp tài liệu");

        try {
            int count = documentIngestionService.ingestDocuments();
            return ResponseEntity.ok(Map.of(
                    "message", "Nạp tài liệu thành công",
                    "chunksIngested", count
            ));
        } catch (Exception e) {
            log.error("[RAG Controller] Lỗi khi nạp tài liệu: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().body(
                    Map.of("error", "Lỗi khi nạp tài liệu: " + e.getMessage())
            );
        }
    }
}
