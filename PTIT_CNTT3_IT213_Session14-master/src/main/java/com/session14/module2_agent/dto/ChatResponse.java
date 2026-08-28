package com.session14.module2_agent.dto;

/**
 * DTO phản hồi từ Agent về Client.
 *
 * @param reply   Câu trả lời do Agent tổng hợp sau khi xử lý sự cố.
 * @param success Trạng thái xử lý — {@code true} nếu Agent thực thi thành công.
 */
public record ChatResponse(String reply, boolean success) {
}
