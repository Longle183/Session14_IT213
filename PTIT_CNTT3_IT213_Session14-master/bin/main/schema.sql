-- ═══════════════════════════════════════════════════════════════════════════════
-- schema.sql — SmartHub Database Schema
-- Khởi tạo cơ sở dữ liệu cho hệ thống SmartHub Logistics Operations Center
-- ═══════════════════════════════════════════════════════════════════════════════

-- ── 1. Kích hoạt Extension pgvector (cần thiết cho Module 1 - RAG) ────────────
CREATE EXTENSION IF NOT EXISTS vector;

-- ── 2. Bảng deliveries — Quản lý Đơn hàng & Vận chuyển ──────────────────────
CREATE TABLE IF NOT EXISTS deliveries (
    id            BIGSERIAL       PRIMARY KEY,
    tracking_code VARCHAR(50)     UNIQUE NOT NULL,      -- Mã vận đơn duy nhất (VD: RK-2026-001)
    customer_name VARCHAR(100)    NOT NULL,              -- Họ tên khách hàng
    hub_code      VARCHAR(20)     NOT NULL,              -- Mã bưu cục (VD: HN-01, SG-02, DN-03)
    status        VARCHAR(30)     NOT NULL               -- IN_TRANSIT | DELIVERED | DELAYED | DAMAGED
                  DEFAULT 'IN_TRANSIT',
    cod_amount    DECIMAL(12, 2)  DEFAULT 0,             -- Số tiền thu hộ COD (VNĐ)
    created_at    TIMESTAMP       DEFAULT CURRENT_TIMESTAMP
);

-- ── 3. Bảng incidents — Quản lý Phiếu Sự cố do Agent Khởi tạo ───────────────
CREATE TABLE IF NOT EXISTS incidents (
    id             BIGSERIAL      PRIMARY KEY,
    tracking_code  VARCHAR(50)    NOT NULL,              -- Mã vận đơn phát sinh sự cố
    incident_type  VARCHAR(50)    NOT NULL,              -- HỎNG_HÓC | GIAO_TRỄ | THẤT_LẠC
    hub_code       VARCHAR(20)    NOT NULL,              -- Mã bưu cục xảy ra sự cố
    severity       VARCHAR(20)    NOT NULL,              -- LOW | MEDIUM | CRITICAL
    description    TEXT           NOT NULL,              -- Mô tả sự cố do AI Agent bóc tách
    status         VARCHAR(30)    DEFAULT 'OPEN',        -- OPEN | IN_PROGRESS | RESOLVED
    created_at     TIMESTAMP      DEFAULT CURRENT_TIMESTAMP
);

-- ── 4. Bảng vector_store — Lưu trữ Vector RAG ────────────────────────────────
-- Spring AI tự động tạo bảng này qua initialize-schema: true trong application.yaml
-- Tuy nhiên, định nghĩa tường minh để tham khảo và debug:
CREATE TABLE IF NOT EXISTS vector_store (
    id        UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    content   TEXT            NOT NULL,                  -- Nội dung chunk văn bản quy chế
    metadata  JSONB           DEFAULT '{}',              -- Tên tài liệu, số trang, điều khoản
    embedding vector(1536)                               -- Vector 1536 chiều (text-embedding-3-small)
);

-- ── 5. Index tìm kiếm vector HNSW (tối ưu tốc độ Similarity Search) ──────────
CREATE INDEX IF NOT EXISTS idx_vector_store_embedding
    ON vector_store USING hnsw (embedding vector_cosine_ops);

-- ── 6. Index tra cứu nhanh theo tracking_code ────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_deliveries_tracking_code
    ON deliveries (tracking_code);

CREATE INDEX IF NOT EXISTS idx_incidents_tracking_code
    ON incidents (tracking_code);

CREATE INDEX IF NOT EXISTS idx_incidents_hub_code
    ON incidents (hub_code);

CREATE INDEX IF NOT EXISTS idx_deliveries_hub_code
    ON deliveries (hub_code);

-- ── 7. Dữ liệu mẫu — Đơn hàng ban đầu cho testing ───────────────────────────
INSERT INTO deliveries (tracking_code, customer_name, hub_code, status, cod_amount)
VALUES
    ('RK-2026-001', 'Nguyễn Văn An',    'HN-01', 'IN_TRANSIT', 500000),
    ('RK-2026-002', 'Trần Thị Bích',    'HN-01', 'IN_TRANSIT', 350000),
    ('RK-2026-003', 'Lê Minh Cường',    'SG-02', 'DELIVERED',  0),
    ('RK-2026-004', 'Phạm Thu Dung',    'SG-02', 'IN_TRANSIT', 1200000),
    ('RK-2026-005', 'Hoàng Văn Em',     'DN-03', 'IN_TRANSIT', 750000),
    ('RK-2026-006', 'Ngô Thị Phượng',   'HN-01', 'DELIVERED',  0),
    ('RK-2026-007', 'Đinh Quốc Giang',  'SG-02', 'IN_TRANSIT', 230000),
    ('RK-2026-008', 'Vũ Thanh Hương',   'DN-03', 'DELAYED',    450000),
    ('RK-2026-009', 'Đặng Văn Inh',     'HN-01', 'IN_TRANSIT', 890000),
    ('RK-2026-010', 'Lý Thị Kim',       'SG-02', 'IN_TRANSIT', 620000)
ON CONFLICT (tracking_code) DO NOTHING;
