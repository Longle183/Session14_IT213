package com.session14.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity đại diện cho bảng {@code incidents}.
 * Ghi nhận tự động các sự cố phát sinh khi AI Agent bóc tách từ
 * tin nhắn phản ánh của khách hàng (Module 2 — Agent & Function Calling).
 */
@Entity
@Table(name = "incidents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã vận đơn phát sinh sự cố */
    @Column(name = "tracking_code", nullable = false, length = 50)
    private String trackingCode;

    /**
     * Phân loại lỗi sự cố.
     * Các giá trị hợp lệ: HỎNG_HÓC, GIAO_TRỄ, THẤT_LẠC
     */
    @Column(name = "incident_type", nullable = false, length = 50)
    private String incidentType;

    /** Mã bưu cục xảy ra sự cố hoặc quản lý đơn */
    @Column(name = "hub_code", nullable = false, length = 20)
    private String hubCode;

    /**
     * Mức độ nghiêm trọng của sự cố.
     * Các giá trị hợp lệ: LOW, MEDIUM, CRITICAL
     */
    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    /** Nội dung mô tả chi tiết sự cố do AI Agent bóc tách */
    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    /**
     * Trạng thái xử lý phiếu sự cố.
     * Giá trị mặc định: OPEN. Các giá trị: OPEN, IN_PROGRESS, RESOLVED
     */
    @Column(name = "status", length = 30)
    @Builder.Default
    private String status = "OPEN";

    /** Thời điểm hệ thống ghi nhận sự cố */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = "OPEN";
        }
    }
}
