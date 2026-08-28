package com.session14.entity.repository;

import com.session14.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho bảng {@code incidents}.
 * Cung cấp các phương thức truy vấn phục vụ Module 2 (Agent) và Module 3 (MCP).
 */
@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    /**
     * Tìm tất cả sự cố của một mã vận đơn.
     */
    List<Incident> findByTrackingCode(String trackingCode);

    /**
     * Tìm sự cố theo bưu cục.
     * Phục vụ báo cáo tổng hợp trong Module 3 (MCP Analytics).
     */
    List<Incident> findByHubCode(String hubCode);

    /**
     * Tìm sự cố theo bưu cục và mức độ nghiêm trọng.
     */
    List<Incident> findByHubCodeAndSeverity(String hubCode, String severity);

    /**
     * Tìm sự cố đang OPEN theo bưu cục.
     */
    List<Incident> findByHubCodeAndStatus(String hubCode, String status);

    /**
     * Đếm số sự cố chưa xử lý (OPEN) theo bưu cục.
     */
    long countByHubCodeAndStatus(String hubCode, String status);
}
