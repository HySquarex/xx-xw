-- 使用 MySQL 客户端手动执行；应用启动时不会执行任何初始化 SQL。
CREATE DATABASE IF NOT EXISTS doris_demo;

CREATE TABLE IF NOT EXISTS doris_demo.demo_order (
    id BIGINT NOT NULL,
    customer_name VARCHAR(100) NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    status VARCHAR(20) NOT NULL
)
UNIQUE KEY(id)
DISTRIBUTED BY HASH(id) BUCKETS 4
PROPERTIES (
    "replication_num" = "1",
    "enable_unique_key_merge_on_write" = "true"
);

-- UNIQUE KEY：重复执行覆盖同 ID 的示例记录，不产生重复行。
INSERT INTO doris_demo.demo_order VALUES
    (1, 'Alice', 99.50, 'PAID'),
    (2, '张三', 200.00, 'NEW'),
    (3, 'Bob', 350.25, 'PAID');
