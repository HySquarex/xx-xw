-- 可选：生成 100000 行，ID 范围 [10000, 110000)。先执行 01-init.sql。
-- 再次执行会更新同 ID 的示例记录；扩大 number 会增加 Doris 的存储和读取开销。
INSERT INTO doris_demo.demo_order
SELECT number + 10000,
       CONCAT('customer-', CAST(number AS STRING)),
       CAST(number % 10000 AS DECIMAL(18, 2)),
       IF(number % 2 = 0, 'PAID', 'NEW')
FROM numbers("number" = "100000");
