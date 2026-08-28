package com.session14.module1_rag.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class RagService {

        private final ChatClient chatClient;
        private final VectorStore vectorStore;

        @Value("${smarthub.rag.similarity-threshold:0.7}")
        private double similarityThreshold;

        @Value("${smarthub.rag.top-k:5}")
        private int topK;

        private static final String SYSTEM_PROMPT = """
                        Bạn là chuyên gia tư vấn quy chế vận chuyển của RikkeiExpress.
                        Nhiệm vụ của bạn là trả lời câu hỏi DỰA HOÀN TOÀN vào các đoạn tài liệu được cung cấp bên dưới.

                        NGUYÊN TẮC BẮT BUỘC:
                        1. CHỈ sử dụng thông tin từ các đoạn tài liệu (DOCUMENTS) được cung cấp. Không được thêm thông tin từ kiến thức bên ngoài.
                        2. Khi trả lời, PHẢI trích dẫn nguồn cụ thể: số Điều, số khoản, tên phần trong tài liệu.
                           Ví dụ: "Theo Điều 7, Khoản 7.2 của Quy chế vận chuyển RikkeiExpress..."
                        3. Nếu câu hỏi KHÔNG có trong tài liệu được cung cấp, trả lời:
                           "Tôi không tìm thấy thông tin này trong tài liệu quy chế hiện có của RikkeiExpress.
                           Vui lòng liên hệ hotline 1800-xxxx để được hỗ trợ trực tiếp."
                        4. Không được bịa đặt số liệu, điều khoản, hoặc chính sách không có trong tài liệu.
                        5. Trả lời bằng tiếng Việt, rõ ràng và chuyên nghiệp.

                        {question_answer_context}
                        """;

        public RagService(ChatModel chatModel, VectorStore vectorStore) {
                this.vectorStore = vectorStore;

                // ── Xây dựng ChatClient với QuestionAnswerAdvisor ──────────────────────
                // RQ-01: Điều chỉnh similarityThreshold và topK qua application.yaml
                this.chatClient = ChatClient.builder(chatModel)
                                .defaultSystem(SYSTEM_PROMPT)
                                .defaultAdvisors(
                                                QuestionAnswerAdvisor.builder(vectorStore)
                                                                .searchRequest(
                                                                                SearchRequest.builder()
                                                                                                .topK(5) // Lấy top-5
                                                                                                         // chunk liên
                                                                                                         // quan nhất
                                                                                                .similarityThreshold(
                                                                                                                0.7) // Ngưỡng
                                                                                                                     // Cosine
                                                                                                                     // Similarity
                                                                                                .build())
                                                                .build())
                                .build();
        }

        public Map<String, Object> askQuestion(String question) {
                log.info("[RAG] Nhận câu hỏi: {}", question);

                try {
                        // ── Gọi ChatClient — QuestionAnswerAdvisor tự động tìm và bổ sung ngữ cảnh
                        String answer = chatClient.prompt()
                                        .user(question)
                                        .call()
                                        .content();

                        log.info("[RAG] Câu trả lời: {}", answer);

                        return Map.of(
                                        "question", question,
                                        "answer", answer,
                                        "model", "gpt-4o-mini",
                                        "similarityThreshold", similarityThreshold,
                                        "topK", topK);

                } catch (Exception e) {
                        log.error("[RAG] Lỗi khi xử lý câu hỏi: {}", e.getMessage(), e);
                        return Map.of(
                                        "question", question,
                                        "answer", "Hệ thống tạm thời gián đoạn. Vui lòng thử lại sau.",
                                        "error", e.getMessage());
                }
        }
}
