package com.session14.module1_rag.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Dịch vụ nạp tài liệu vào Vector Store (Pgvector).
 *
 * <p>
 * <b>Pipeline ETL (Extract → Transform → Load):</b>
 * <ol>
 * <li>Extract: Đọc tài liệu Markdown từ {@code resources/docs/}</li>
 * <li>Transform: Phân mảnh (Chunking) bằng {@link TokenTextSplitter}
 * với chunkSize={@code smarthub.rag.chunk-size} và
 * overlap={@code smarthub.rag.chunk-overlap}</li>
 * <li>Load: Tạo embedding và lưu vào {@link VectorStore} (PostgreSQL +
 * Pgvector)</li>
 * </ol>
 *
 * <p>
 * <b>Nghiên cứu RQ-01 — Chiến lược Chunking:</b>
 * Thay đổi giá trị {@code smarthub.rag.chunk-size} và
 * {@code smarthub.rag.chunk-overlap}
 * trong {@code application.yaml} để so sánh độ chính xác RAG.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class DocumentIngestionService implements ApplicationRunner {

    private final VectorStore vectorStore;

    @Value("${smarthub.rag.chunk-size:500}")
    private int chunkSize;

    @Value("${smarthub.rag.chunk-overlap:50}")
    private int chunkOverlap;

    /**
     * Tự động chạy khi ứng dụng khởi động.
     * Nạp toàn bộ tài liệu trong thư mục {@code resources/docs/} vào Vector Store.
     */
    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("═══ [RAG Pipeline] Bắt đầu nạp tài liệu vào Vector Store ═══");
        log.info("Cấu hình Chunking: chunkSize={}, chunkOverlap={}", chunkSize, chunkOverlap);

        ingestDocuments();

        log.info("═══ [RAG Pipeline] Hoàn thành nạp tài liệu ═══");
    }

    /**
     * Nạp tài liệu từ thư mục {@code resources/docs/} vào Vector Store.
     * Phương thức này cũng có thể được gọi thủ công qua API.
     *
     * @return số lượng chunk đã nạp thành công
     */
    public int ingestDocuments() {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            Resource[] resources = resolver.getResources("classpath:docs/*.md");

            if (resources.length == 0) {
                log.warn("[RAG Pipeline] Không tìm thấy tài liệu nào trong docs/");
                return 0;
            }

            List<Document> allChunks = new ArrayList<>();

            for (Resource resource : resources) {
                log.info("[RAG Pipeline] Đang xử lý tài liệu: {}", resource.getFilename());

                // ── Đọc tài liệu Markdown ──────────────────────────────────────
                MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
                        .withHorizontalRuleCreateDocument(true)
                        .withIncludeCodeBlock(false)
                        .withIncludeBlockquote(false)
                        .build();

                MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, config);
                List<Document> rawDocuments = reader.get();

                TokenTextSplitter splitter = TokenTextSplitter.builder()
                        .withChunkSize(chunkSize)
                        .withMaxNumChunks(chunkSize)
                        .build();

                List<Document> chunks = splitter.apply(rawDocuments);

                // ── Gắn metadata nguồn tài liệu ────────────────────────────────
                String fileName = resource.getFilename() != null
                        ? resource.getFilename()
                        : "unknown";
                chunks.forEach(chunk -> {
                    chunk.getMetadata().put("source", fileName);
                    chunk.getMetadata().put("document_type", "logistics_regulation");
                });

                log.info("[RAG Pipeline] Tài liệu '{}' → {} chunk(s)", fileName, chunks.size());
                allChunks.addAll(chunks);
            }

            // ── Lưu vào Vector Store (tạo embedding + insert vào Pgvector) ─────
            vectorStore.add(allChunks);
            log.info("[RAG Pipeline] Đã lưu tổng cộng {} chunk(s) vào Vector Store", allChunks.size());

            return allChunks.size();

        } catch (Exception e) {
            log.error("[RAG Pipeline] Lỗi khi nạp tài liệu: {}", e.getMessage(), e);
            return 0;
        }
    }
}
