package com.session14;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * SmartHub — AI-Powered Smart Logistics Operations Center
 * ═══════════════════════════════════════════════════════════════════════════════
 * Hệ thống trung tâm vận hành logistics thông minh tích hợp AI, triển khai theo
 * SRS-AI-SMARTHUB-V1.0 cho môn AI Integrated in Action (AI_PTIT_K24).
 *
 * <p><b>4 Phân hệ nghiên cứu:</b>
 * <ul>
 *   <li><b>Module 1 — RAG:</b> Tra cứu quy chế vận chuyển
 *       {@code GET /api/v1/rag/ask?question=...}</li>
 *   <li><b>Module 2 — Agent:</b> Điều phối sự cố tự động (Function Calling)
 *       {@code POST /api/v1/operations/chat}</li>
 *   <li><b>Module 3 — MCP:</b> Phân tích dữ liệu qua Model Context Protocol
 *       {@code POST /api/v1/mcp/query}</li>
 *   <li><b>Module 4 — LLMOps:</b> Giám sát Observability qua Langfuse (OpenTelemetry)</li>
 * </ul>
 *
 * <p><b>Tech Stack:</b> Java 21 • Spring Boot 4.1.1 • Spring AI 2.0.1
 *   • PostgreSQL + Pgvector • OpenAI gpt-4o-mini • Langfuse
 */
@SpringBootApplication
public class Session14Application {

    public static void main(String[] args) {
        SpringApplication.run(Session14Application.class, args);
    }
}
