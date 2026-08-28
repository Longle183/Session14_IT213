package com.session14.entity.repository;

import com.session14.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho bảng {@code deliveries}.
 * Cung cấp các phương thức truy vấn phục vụ Module 2 (Agent) và Module 3 (MCP).
 */
@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    /**
     * Tìm đơn hàng theo mã vận đơn.
     * Được gọi bởi {@code UpdateDeliveryStatusTool} trước khi cập nhật trạng thái.
     */
    Optional<Delivery> findByTrackingCode(String trackingCode);

    /**
     * Lấy danh sách đơn hàng theo mã bưu cục.
     * Phục vụ truy vấn báo cáo trong Module 3 (MCP Analytics).
     */
    List<Delivery> findByHubCode(String hubCode);

    /**
     * Lấy danh sách đơn hàng theo trạng thái.
     */
    List<Delivery> findByStatus(String status);

    /**
     * Lấy danh sách đơn hàng theo bưu cục và trạng thái.
     * Hỗ trợ báo cáo "số đơn giao trễ tại bưu cục X".
     */
    List<Delivery> findByHubCodeAndStatus(String hubCode, String status);

    /**
     * Cập nhật trạng thái đơn hàng theo mã vận đơn.
     * Được gọi bởi {@code UpdateDeliveryStatusTool} — Module 2 (Agent).
     *
     * @return số bản ghi đã cập nhật (0 = không tìm thấy)
     */
    @Modifying
    @Query("UPDATE Delivery d SET d.status = :status WHERE d.trackingCode = :trackingCode")
    int updateStatusByTrackingCode(@Param("trackingCode") String trackingCode,
                                   @Param("status") String status);

    /**
     * Đếm số đơn hàng theo bưu cục và trạng thái.
     * Phục vụ tổng hợp báo cáo hiệu suất bưu cục.
     */
    long countByHubCodeAndStatus(String hubCode, String status);
}
