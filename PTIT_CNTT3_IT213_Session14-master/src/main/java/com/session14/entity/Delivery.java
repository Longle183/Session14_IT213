package com.session14.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity đại diện cho bảng {@code deliveries}.
 * Lưu trữ thông tin thực tế của các đơn hàng trong mạng lưới bưu cục.
 * Được sử dụng bởi Module 2 (Agent) để cập nhật trạng thái đơn hàng.
 */
@Entity
@Table(name = "deliveries")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã vận đơn định danh duy nhất — VD: RK-2026-001 */
    @Column(name = "tracking_code", nullable = false, unique = true, length = 50)
    private String trackingCode;

    /** Họ tên khách hàng gửi hoặc nhận */
    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName;

    /** Mã bưu cục/kho xử lý — VD: HN-01, SG-02, DN-03 */
    @Column(name = "hub_code", nullable = false, length = 20)
    private String hubCode;

    /**
     * Trạng thái giao hàng.
     * Các giá trị hợp lệ: IN_TRANSIT, DELIVERED, DELAYED, DAMAGED
     */
    @Column(name = "status", nullable = false, length = 30)
    private String status;

    /** Số tiền thu hộ COD (VNĐ) */
    @Column(name = "cod_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal codAmount = BigDecimal.ZERO;

    /** Thời điểm đơn hàng được tạo trên hệ thống */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
