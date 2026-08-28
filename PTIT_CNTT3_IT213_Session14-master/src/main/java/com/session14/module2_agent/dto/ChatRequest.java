package com.session14.module2_agent.dto;

/**
 * DTO nhận tin nhắn từ Client gửi đến Agent.
 *
 * @param message Tin nhắn ngôn ngữ tự nhiên của người dùng.
 *                Ví dụ: "Đơn RK-2026-001 giao trễ 3 ngày, bưu cục HN-01, mức độ CRITICAL"
 */
public record ChatRequest(String message) {
}
