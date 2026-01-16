package com.study.mybatisplus.intercepter.sql;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;

import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Properties;

/**
 *包内的sql拦截器多选一，但是需要在使用之前做好测试，mybatisplus环境下推荐使用 SqlPrintInterceptor
 *
 *
 * 最终 SQL 打印拦截器 —— 拦截 {@link StatementHandler#parameterize(Statement)}
 * <p>
 * 特点：
 * - 在参数绑定前拦截，此时 BoundSql 已被所有拦截器（分页、租户等）修改完毕
 * - 100% 打印最终执行的 SQL（与 JDBC 实际执行一致）
 * - 安全解析 MyBatis-Plus 的 ew.xxx 参数（如 ew.paramNameValuePairs.MPGENVAL1）
 * - 不修改任何对象，仅用于日志
 *
 * 也可以选择对Executor进行拦截或者StatementHandler的prepare方法进行拦截，但是会有问题，比如在executor中拦截可能获取的不是最终的sql,因为有其他拦截器在statement阶段修改sql
 * 如果是对StatementHandler的prepare方法进行拦截，在mybatisplus 中可能会因为获取参数的问题而报错
 * </p>
 */
@Intercepts({
        @Signature(
                type = StatementHandler.class,
                method = "parameterize",
                args = {Statement.class}
        )
})
public class SqlPrintInterceptorStatementHandlerParameterize implements Interceptor {

    private static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        try {
            StatementHandler statementHandler = (StatementHandler) invocation.getTarget();
            BoundSql boundSql = statementHandler.getBoundSql();
            Object parameterObject = boundSql.getParameterObject();

            // 构建带实际值的完整 SQL
            String fullSql = buildFullSql(boundSql, parameterObject);
            System.out.println("【最终SQL】" + fullSql);
        } catch (Exception e) {
            System.err.println("【SQL 打印失败】" + e.getMessage());
            // 不抛出异常，避免中断 SQL 执行
        }

        return invocation.proceed();
    }

    /**
     * 构建带参数值的完整 SQL（只读，不修改原对象）
     */
    private String buildFullSql(BoundSql boundSql, Object parameterObject) {
        String sql = boundSql.getSql().replaceAll("[\\s]+", " ").trim();
        List<ParameterMapping> parameterMappings = boundSql.getParameterMappings();

        if (parameterMappings == null || parameterMappings.isEmpty()) {
            return sql;
        }

        MetaObject metaObject = SystemMetaObject.forObject(parameterObject);

        for (ParameterMapping mapping : parameterMappings) {
            if (mapping.getMode() != ParameterMode.IN) {
                continue;
            }

            Object value;
            String property = mapping.getProperty();

            // 1. 优先从 additionalParameters 获取（MyBatis 内部临时参数）
            if (boundSql.hasAdditionalParameter(property)) {
                value = boundSql.getAdditionalParameter(property);
            }
            // 2. 处理 MyBatis-Plus 的嵌套参数：ew.paramNameValuePairs.MPGENVAL1
            else if (property.startsWith("ew.")) {
                value = getNestedParameterValue(metaObject, property);
            }
            // 3. 普通参数（POJO、Map、基本类型等）
            else {
                try {
                    value = metaObject.getValue(property);
                } catch (Exception ignored) {
                    value = null;
                }
            }

            String valueStr = formatValue(value);
            sql = replaceFirstPlaceholder(sql, valueStr);
        }

        return sql;
    }

    /**
     * 递归获取嵌套属性值（支持 ew.paramNameValuePairs.MPGENVAL1）
     */
    private Object getNestedParameterValue(MetaObject metaObject, String property) {
        if (metaObject == null) return null;

        // 去掉 "ew." 前缀，得到 "paramNameValuePairs.MPGENVAL1"
        String nestedPath = property.substring(3);
        try {
            Object ew = metaObject.getValue("ew");
            if (ew != null) {
                MetaObject ewMeta = SystemMetaObject.forObject(ew);
                return ewMeta.getValue(nestedPath);
            }
        } catch (Exception ignored) {
            // 忽略反射异常
        }
        return null;
    }

    /**
     * 替换第一个 ? 为实际值
     */
    private String replaceFirstPlaceholder(String sql, String value) {
        int index = sql.indexOf('?');
        if (index == -1) {
            return sql;
        }
        return sql.substring(0, index) + value + sql.substring(index + 1);
    }

    /**
     * 格式化参数值（用于 SQL 日志）
     */
    private String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        } else if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        } else if (value instanceof Date) {
            return "'" + new SimpleDateFormat(DATE_FORMAT).format(value) + "'";
        } else if (value instanceof LocalDateTime) {
            return "'" + ((LocalDateTime) value).format(DateTimeFormatter.ofPattern(DATE_FORMAT)) + "'";
        } else if (value instanceof LocalDate) {
            return "'" + ((LocalDate) value).format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "'";
        } else if (value instanceof LocalTime) {
            return "'" + ((LocalTime) value).format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "'";
        } else {
            // 字符串、枚举等，转义单引号
            String str = value.toString().replace("'", "''");
            return "'" + str + "'";
        }
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // 可扩展配置（如开关、日志级别）
    }
}