package com.xx.studydoris.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.xx.studydoris.entity.DemoOrder;
import com.xx.studydoris.mapper.OrderMapper;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * 演示 MyBatis-Plus 查询与逐行读取；入参和完整响应由 HTTP 日志覆盖。
 */
@Slf4j
@Service
public class OrderService {

    private static final String SCAN_SQL = "SELECT id, customer_name, amount, status "
            + "FROM doris_demo.demo_order WHERE id >= ? AND id < ?";

    private final OrderMapper mapper;
    private final DataSource dataSource;
    private final Environment environment;

    /**
     * 创建订单查询服务。
     *
     * @param mapper 两种协议共用的 Mapper
     * @param dataSource 当前 profile 的数据源
     * @param environment 当前运行配置
     */
    public OrderService(OrderMapper mapper, DataSource dataSource, Environment environment) {
        this.mapper = mapper;
        this.dataSource = dataSource;
        this.environment = environment;
    }

    /**
     * 获取实际建立连接后的驱动和数据库版本，不返回凭据。
     *
     * @return 当前协议及驱动、数据库版本
     * @throws SQLException 连接或读取元数据失败
     */
    public ConnectionInfo info() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            var metadata = connection.getMetaData();
            try (var statement = connection.createStatement();
                 ResultSet results = statement.executeQuery("SELECT VERSION()")) {
                results.next();
                return new ConnectionInfo(environment.getProperty("spring.profiles.active"),
                        metadata.getDriverName(), metadata.getDriverVersion(), results.getString(1));
            }
        }
    }

    /**
     * 执行带参数的标量查询，快速检查 Flight 参数绑定能力。
     *
     * @param value 待绑定的整数
     * @return Doris 返回的整数
     */
    public Long echo(long value) {
        return mapper.echo(value);
    }

    /**
     * 使用 BaseMapper 按主键查询订单。
     *
     * @param id 订单主键
     * @return 命中的订单
     * @throws ResponseStatusException 订单不存在时返回 404
     */
    public DemoOrder find(long id) {
        DemoOrder order = mapper.selectById(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        }
        return order;
    }

    /**
     * 使用 MyBatis-Plus 条件构造器查询范围内前 100 条订单。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 按主键排序的订单列表
     */
    public List<DemoOrder> list(long fromId, long toId) {
        return mapper.selectList(range(fromId, toId).orderByAsc("id").last("LIMIT 100"));
    }

    /**
     * 使用自定义 Mapper SQL 聚合订单金额。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 范围内总金额
     */
    public BigDecimal sum(long fromId, long toId) {
        range(fromId, toId);
        return mapper.sumAmount(fromId, toId);
    }

    /**
     * 完整消费相同 SQL 的全部结果，只返回校验摘要，避免大 List 和 HTTP 传输干扰。
     *
     * @param reader JDBC 为原生 ResultSet，MYBATIS 为 BaseMapper ResultHandler
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 行数、校验值和端到端读取耗时
     * @throws SQLException 原生 JDBC 查询失败
     */
    public ScanResult benchmark(Reader reader, long fromId, long toId) throws SQLException {
        QueryWrapper<DemoOrder> query = range(fromId, toId)
                .select("id", "customer_name", "amount", "status");
        ScanStats stats = new ScanStats();
        log.info("Scan started reader={} fromId={} toId={}", reader, fromId, toId);
        long start = System.nanoTime();
        if (reader == Reader.JDBC) {
            scanJdbc(fromId, toId, stats);
        } else {
            mapper.selectList(query, context -> stats.add(context.getResultObject()));
        }
        double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;
        ScanResult result = new ScanResult(environment.getProperty("spring.profiles.active"), reader,
                fromId, toId, stats.rows, stats.idSum, stats.amountSum, stats.textChecksum, elapsedMs);
        log.info("Scan completed protocol={} reader={} rows={} elapsedMs={}",
                result.protocol(), reader, result.rows(), elapsedMs);
        return result;
    }

    /**
     * 通过 JDBC 参数绑定读取相同四列，并构造与 MyBatis 路径相同的实体。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @param stats 增量统计器
     * @throws SQLException 查询或结果读取失败
     */
    private void scanJdbc(long fromId, long toId, ScanStats stats) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SCAN_SQL)) {
            statement.setLong(1, fromId);
            statement.setLong(2, toId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    DemoOrder order = new DemoOrder();
                    order.setId(results.getLong("id"));
                    order.setCustomerName(results.getString("customer_name"));
                    order.setAmount(results.getBigDecimal("amount"));
                    order.setStatus(results.getString("status"));
                    stats.add(order);
                }
            }
        }
    }

    /**
     * 校验范围并构造共用查询条件。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 使用绑定参数的范围条件
     * @throws ResponseStatusException 起始主键不小于结束主键时返回 400
     */
    private QueryWrapper<DemoOrder> range(long fromId, long toId) {
        if (fromId >= toId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromId 必须小于 toId");
        }
        return new QueryWrapper<DemoOrder>().ge("id", fromId).lt("id", toId);
    }

    /**
     * 读取方式；与选择通信协议的 Maven profile 相互独立。
     */
    public enum Reader {
        JDBC, MYBATIS
    }

    /**
     * 实际连接元数据。
     *
     * @param protocol 当前通信协议
     * @param driverName 驱动名称
     * @param driverVersion 驱动版本
     * @param databaseVersion 数据库报告的版本
     */
    public record ConnectionInfo(String protocol, String driverName, String driverVersion,
                                 String databaseVersion) {
    }

    /**
     * 全量消费结果后的摘要，耗时包括连接获取、SQL、传输、映射与汇总。
     *
     * @param protocol 当前通信协议
     * @param reader 当前读取方式
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @param rows 实际消费行数
     * @param idSum 主键之和
     * @param amountSum 金额之和
     * @param textChecksum 两个文本列的无序校验和，仅用于检查结果一致性
     * @param elapsedMs 完整读取耗时，单位毫秒
     */
    public record ScanResult(String protocol, Reader reader, long fromId, long toId, long rows,
                             long idSum, BigDecimal amountSum, long textChecksum, double elapsedMs) {
    }

    /**
     * 固定内存增量消费每个字段；示例表所有列均为 NOT NULL。
     */
    private static class ScanStats {
        private long rows;
        private long idSum;
        private BigDecimal amountSum = BigDecimal.ZERO;
        private long textChecksum;

        /**
         * 累加一条订单的全部字段。
         *
         * @param order 已读取并映射的订单
         */
        private void add(DemoOrder order) {
            rows++;
            idSum += order.getId();
            amountSum = amountSum.add(order.getAmount());
            textChecksum += order.getCustomerName().hashCode();
            textChecksum += order.getStatus().hashCode();
        }
    }
}
