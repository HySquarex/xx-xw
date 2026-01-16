package com.study.mybatisplus.intercepter.sql;

/**
 * @author hanyangyang
 * @since 2026/1/18
 **/
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 *包内的sql拦截器多选一，但是需要在使用之前做好测试，mybatisplus环境下推荐使用 SqlPrintInterceptor
 */
@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare",
                args = {java.sql.Connection.class, Integer.class})
})
public class SqlPrintInterceptorStatementHandlerPrepare implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        StatementHandler statementHandler = (StatementHandler) invocation.getTarget();

        // 安全获取 BoundSql（穿透 RoutingStatementHandler -> delegate）
        BoundSql boundSql = getBoundSql(statementHandler);
        if (boundSql == null) {
            return invocation.proceed();
        }

        String originalSql = boundSql.getSql().replaceAll("[\\s]+", " ").trim();
        List<ParameterMapping> parameterMappings = boundSql.getParameterMappings();
        Object parameterObject = boundSql.getParameterObject();

        // 如果没有参数映射（如纯静态 SQL 或使用 ${}），直接打印原 SQL
        if (parameterMappings == null || parameterMappings.isEmpty()) {
            System.out.println("【SQL】" + originalSql);
            return invocation.proceed();
        }

        // 构建带值的完整 SQL
        String fullSql = buildFullSql(originalSql, parameterObject, parameterMappings);
        System.out.println("【完整SQL】" + fullSql);

        return invocation.proceed();
    }

    /**
     * 安全获取 BoundSql，兼容 MyBatis 3.5+
     */
    private BoundSql getBoundSql(StatementHandler handler) {
        try {
            MetaObject meta = SystemMetaObject.forObject(handler);
            // 处理 RoutingStatementHandler -> delegate
            while (meta.hasGetter("delegate")) {
                Object delegate = meta.getValue("delegate");
                meta = SystemMetaObject.forObject(delegate);
            }
            if (meta.hasGetter("boundSql")) {
                return (BoundSql) meta.getValue("boundSql");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private String buildFullSql(String sql, Object paramObj, List<ParameterMapping> paramMappings) {
        MetaObject metaObject = null;
        if (paramObj != null && !(paramObj instanceof String) && !isPrimitive(paramObj)) {
            metaObject = SystemMetaObject.forObject(paramObj);
        }

        StringBuilder fullSql = new StringBuilder();
        int offset = 0;

        for (ParameterMapping mapping : paramMappings) {
            if (mapping.getMode() != ParameterMode.IN) continue;

            Object value;
            String property = mapping.getProperty();

            // 单个基本类型参数（如 mapper.selectById(100)）
            if (paramObj == null || isPrimitive(paramObj)) {
                value = paramObj;
            } else if (paramObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> paramMap = (Map<String, Object>) paramObj;

                if (property.contains(".")) {
                    // 拆分路径：ew.paramNameValuePairs.MPGENVAL1 → ["ew", "paramNameValuePairs", "MPGENVAL1"]
                    String[] parts = property.split("\\.");
                    Object current = paramMap.get(parts[0]); // 先取 "ew"

                    for (int i = 1; i < parts.length; i++) {
                        if (current == null) break;
                        MetaObject meta = SystemMetaObject.forObject(current);
                        if (meta.hasGetter(parts[i])) {
                            current = meta.getValue(parts[i]);
                        } else if (current instanceof Map) {
                            // 支持 Map 访问（如 paramNameValuePairs 是 Map）
                            current = ((Map<?, ?>) current).get(parts[i]);
                        } else {
                            current = null;
                            break;
                        }
                    }
                    value = current;
                } else {
                    value = paramMap.get(property);
                }
            } else {
                // POJO 对象（如 User user）
                if (metaObject != null && metaObject.hasGetter(property)) {
                    value = metaObject.getValue(property);
                } else {
                    value = null;
                }
            }

            String valueStr = formatValue(value);
            int index = sql.indexOf('?', offset);
            if (index == -1) break;

            fullSql.append(sql, offset, index);
            fullSql.append(valueStr);
            offset = index + 1;
        }

        fullSql.append(sql.substring(offset));
        return fullSql.toString();
    }

    private String formatValue(Object value) {
        if (value == null) return "NULL";

        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }

        // 支持 Java 8+ 时间类型
        if (value instanceof LocalDateTime) {
            return "'" + ((LocalDateTime) value).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "'";
        }
        if (value instanceof LocalDate) {
            return "'" + ((LocalDate) value).format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "'";
        }
        if (value instanceof LocalTime) {
            return "'" + ((LocalTime) value).format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "'";
        }

        // 字符串、枚举等
        String str = value.toString().replace("'", "''"); // 转义单引号
        return "'" + str + "'";
    }

    private boolean isPrimitive(Object obj) {
        return obj instanceof String ||
                obj instanceof Number ||
                obj instanceof Boolean ||
                obj instanceof java.util.Date ||
                obj instanceof LocalDateTime ||
                obj instanceof LocalDate ||
                obj instanceof LocalTime;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }
}
