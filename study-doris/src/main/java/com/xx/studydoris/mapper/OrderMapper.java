package com.xx.studydoris.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xx.studydoris.entity.DemoOrder;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 使用同一套 MyBatis 参数绑定和结果映射访问两种 JDBC 驱动。
 */
public interface OrderMapper extends BaseMapper<DemoOrder> {

    /**
     * 验证服务端支持 PreparedStatement 标量参数绑定。
     *
     * @param value 待传入并返回的整数
     * @return Doris 返回的整数
     */
    @Select("SELECT CAST(#{value} AS BIGINT)")
    Long echo(@Param("value") Long value);

    /**
     * 汇总指定主键范围内的订单金额。
     *
     * @param fromId 包含的起始主键
     * @param toId 不包含的结束主键
     * @return 总金额，无匹配记录时为零
     */
    @Select("SELECT COALESCE(SUM(amount), 0) FROM doris_demo.demo_order "
            + "WHERE id >= #{fromId} AND id < #{toId}")
    BigDecimal sumAmount(@Param("fromId") long fromId, @Param("toId") long toId);
}
