package com.xx.studydoris.controller;

import com.xx.studydoris.entity.DemoOrder;
import com.xx.studydoris.service.OrderService;
import com.xx.studydoris.service.OrderService.ConnectionInfo;
import com.xx.studydoris.service.OrderService.Reader;
import com.xx.studydoris.service.OrderService.ScanResult;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 两种协议共用的查询接口，HttpLogFilter 统一记录入参和响应。
 */
@RestController
@RequestMapping("/doris")
public class OrderController {

    private final OrderService service;

    /**
     * 创建示例接口。
     *
     * @param service 订单查询服务
     */
    public OrderController(OrderService service) {
        this.service = service;
    }

    /**
     * 连接 Doris 并显示实际驱动信息。
     *
     * @return 驱动和数据库版本
     * @throws SQLException 数据源连接失败
     */
    @GetMapping("/info")
    public ConnectionInfo info() throws SQLException {
        return service.info();
    }

    /**
     * 检查 JDBC PreparedStatement 参数绑定。
     *
     * @param value 待绑定的整数
     * @return 数据库返回值
     */
    @GetMapping("/echo")
    public Long echo(@RequestParam(defaultValue = "42") long value) {
        return service.echo(value);
    }

    /**
     * 使用 BaseMapper 查询单条订单。
     *
     * @param id 订单主键
     * @return 命中的订单
     */
    @GetMapping("/orders/{id}")
    public DemoOrder find(@PathVariable long id) {
        return service.find(id);
    }

    /**
     * 使用条件构造器查询范围内前 100 条记录。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 订单列表
     */
    @GetMapping("/orders")
    public List<DemoOrder> list(@RequestParam(defaultValue = "1") long fromId,
                                @RequestParam(defaultValue = "4") long toId) {
        return service.list(fromId, toId);
    }

    /**
     * 使用参数化 SQL 聚合订单金额。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 范围内总金额
     */
    @GetMapping("/orders/amount")
    public BigDecimal sum(@RequestParam(defaultValue = "1") long fromId,
                           @RequestParam(defaultValue = "4") long toId) {
        return service.sum(fromId, toId);
    }

    /**
     * 完整消费结果并返回校验摘要，用于比较协议和映射开销。
     *
     * @param reader JDBC 或 MYBATIS
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 结果摘要和完整读取耗时
     * @throws SQLException 原生 JDBC 查询失败
     */
    @GetMapping("/benchmark")
    public ScanResult benchmark(@RequestParam(defaultValue = "MYBATIS") Reader reader,
                                @RequestParam(defaultValue = "10000") long fromId,
                                @RequestParam(defaultValue = "110000") long toId) throws SQLException {
        return service.benchmark(reader, fromId, toId);
    }
}
