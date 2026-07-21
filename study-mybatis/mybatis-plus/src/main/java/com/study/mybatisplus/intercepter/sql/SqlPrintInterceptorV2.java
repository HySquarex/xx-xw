package com.study.mybatisplus.intercepter.sql;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.ResultHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.lang.reflect.Method;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 生产级 SQL 打印拦截器(推荐使用这个，AI 做了优化的)
 * <p>
 * 拦截 {@link StatementHandler#parameterize(Statement)} 与 query/update/batch 方法：
 * <ul>
 *   <li>parameterize 阶段：打印带实际参数值的完整 SQL（可直接复制到数据库执行）</li>
 *   <li>query/update/batch 阶段：统计执行耗时 + 慢 SQL 告警 + 结果集摘要</li>
 * </ul>
 * <p>
 * 配置项（通过 MyBatis 配置 properties 传入）：
 * <ul>
 *   <li>enabled - 总开关，默认 true</li>
 *   <li>printSql - 是否打印完整 SQL，默认 true</li>
 *   <li>slowThreshold - 慢 SQL 阈值（毫秒），默认 3000</li>
 *   <li>printResult - 是否打印结果集摘要，默认 true</li>
 * </ul>
 */
@Intercepts({
        @Signature(type = StatementHandler.class, method = "parameterize", args = {Statement.class}),
        @Signature(type = StatementHandler.class, method = "query", args = {Statement.class, ResultHandler.class}),
        @Signature(type = StatementHandler.class, method = "update", args = {Statement.class}),
        @Signature(type = StatementHandler.class, method = "batch", args = {Statement.class})
})
public class SqlPrintInterceptorV2 implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(SqlPrintInterceptor.class);
    private static final Logger SLOW_SQL_LOG = LoggerFactory.getLogger("SlowSQL");

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** 预编译正则，避免每次调用都重新编译 */
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("[\\s]+");

    /** JSON 序列化器（线程安全，复用单例） */
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    // ========== 可配置项 ==========
    private boolean enabled = true;
    private boolean printSql = true;
    private long slowThreshold = 3000L;
    private boolean printResult = true;
    /** 是否打印查询结果数据（默认关闭，仅调试时开启，避免大量数据序列化影响性能） */
    private boolean printResultData = false;
    /** printResultData 开启时，最多打印多少条结果（防止大结果集拖垮日志） */
    private int maxResultDataSize = 50;

    /** 动态数据源 peek 方法（可选，不存在则忽略） */
    private Method peekCurrDataSource;

    /**
     * ThreadLocal 存储 parameterize 阶段解析好的完整 SQL，
     * 供 query/update/batch 阶段使用，避免重复解析
     */
    private static final ThreadLocal<String> SQL_HOLDER = new ThreadLocal<>();

    /** sqlSource 缓存，key 为 MappedStatement.id，避免每次反射 + split */
    private final ConcurrentHashMap<String, String> sqlSourceCache = new ConcurrentHashMap<>(64);

    public SqlPrintInterceptorV2() {
        try {
            Class<?> dsCtxClass = Class.forName(
                    "com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder");
            this.peekCurrDataSource = dsCtxClass.getMethod("peek");
        } catch (Throwable ignored) {
            // 未引入 dynamic-datasource，忽略
        }
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        if (!enabled) {
            return invocation.proceed();
        }

        String method = invocation.getMethod().getName();

        // parameterize 阶段：解析并打印完整 SQL
        if ("parameterize".equals(method)) {
            return handleParameterize(invocation);
        }

        // query / update / batch 阶段：统计耗时 + 慢 SQL + 结果集
        return handleExecution(invocation, method);
    }

    // ========================= parameterize 阶段 =========================

    private Object handleParameterize(Invocation invocation) throws Throwable {
        if (!printSql || !log.isInfoEnabled()) {
            return invocation.proceed();
        }

        // 仅在需要打印时才操作 ThreadLocal
        SQL_HOLDER.remove();

        try {
            StatementHandler handler = (StatementHandler) invocation.getTarget();
            BoundSql boundSql = handler.getBoundSql();
            Object parameterObject = boundSql.getParameterObject();

            String fullSql = buildFullSql(boundSql, parameterObject);
            String sqlSource = resolveSqlSource(handler);
            String dsName = resolveDataSourceName();

            SQL_HOLDER.set(fullSql);

            log.info("==> [DS:{}] [{}] {}", dsName, sqlSource, fullSql);
        } catch (Exception e) {
            log.warn("SQL 解析打印失败（不影响执行）: {}", e.getMessage());
        }

        return invocation.proceed();
    }

    // ========================= query / update / batch 阶段 =========================

    private Object handleExecution(Invocation invocation, String method) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = invocation.proceed();
            return result;
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            long elapsed = System.currentTimeMillis() - start;
            logExecutionResult(invocation, elapsed, result, error, method);
        }
    }

    private void logExecutionResult(Invocation invocation, long elapsed, Object result,
                                    Throwable error, String method) {
        boolean isSlow = elapsed > slowThreshold;
        boolean needLog = error != null || isSlow
                || (printResult && log.isInfoEnabled())
                || (printResult && log.isDebugEnabled());

        if (!needLog) {
            return;
        }

        // 仅在需要输出日志时才解析 SQL，优先取 parameterize 阶段缓存的完整 SQL
        String sql = SQL_HOLDER.get();
        SQL_HOLDER.remove();

        if (sql == null) {
            // parameterize 阶段未缓存（printSql 关闭或日志级别不够），
            // 仅慢 SQL / 异常场景需要 SQL 文本，取原始 SQL 即可，不做正则格式化
            try {
                StatementHandler handler = (StatementHandler) invocation.getTarget();
                sql = handler.getBoundSql().getSql();
            } catch (Exception e) {
                sql = "[SQL解析失败]";
            }
        }

        if (error != null) {
            log.error("<== [{}] 执行失败, 耗时:{}ms, SQL: {}", method, elapsed, sql);
            return;
        }

        // 慢 SQL 告警（即使 printResult=false 也输出）
        if (isSlow) {
            SLOW_SQL_LOG.warn("慢SQL [{}ms] {}", elapsed, sql);
            log.warn("<== [慢SQL] 耗时:{}ms, SQL: {}", elapsed, sql);
        }

        if (!printResult || !log.isInfoEnabled()) {
            return;
        }

        // 结果集摘要
        if ("query".equals(method) && result instanceof Collection<?> collection) {
            int size = collection.size();
            if (printResultData && size > 0) {
                // 开启数据打印：按 maxResultDataSize 截断，JSON 格式输出
                Object toPrint = size <= maxResultDataSize
                        ? collection
                        : new ArrayList<>(collection).subList(0, maxResultDataSize);
                String json = toJson(toPrint);
                if (size <= maxResultDataSize) {
                    log.info("<== 查询结果({}条, {}ms): {}", size, elapsed, json);
                } else {
                    log.info("<== 查询结果(共{}条, 仅展示前{}条, {}ms): {}", size, maxResultDataSize, elapsed, json);
                }
            } else {
                log.info("<== 查询到 {} 条记录, 耗时:{}ms", size, elapsed);
            }
        } else if ("update".equals(method) || "batch".equals(method)) {
            log.info("<== 影响 {} 行, 耗时:{}ms", result, elapsed);
        } else {
            log.info("<== 耗时:{}ms", elapsed);
        }
    }

    // ========================= SQL 构建 =========================

    /**
     * 将 BoundSql 中的 ? 占位符替换为实际参数值，构建可执行的完整 SQL。
     * <p>
     * 采用两阶段策略：先收集所有格式化参数值，再通过 StringBuilder 单次遍历 SQL 完成替换，
     * 避免逐个 indexOf + substring 拼接在批量参数场景（如 500+ 参数的 INSERT / 1000+ 的 IN 子句）
     * 下产生大量中间 String 对象导致性能问题。
     * </p>
     */
    private String buildFullSql(BoundSql boundSql, Object parameterObject) {
        String sql = WHITESPACE_PATTERN.matcher(boundSql.getSql()).replaceAll(" ").trim();
        List<ParameterMapping> parameterMappings = boundSql.getParameterMappings();

        if (parameterMappings == null || parameterMappings.isEmpty()) {
            return sql;
        }

        MetaObject metaObject = parameterObject != null
                ? SystemMetaObject.forObject(parameterObject)
                : null;

        // 阶段一：收集所有 IN 参数的格式化值
        List<String> formattedValues = new ArrayList<>(parameterMappings.size());
        for (ParameterMapping mapping : parameterMappings) {
            if (mapping.getMode() != ParameterMode.IN) {
                continue;
            }
            Object value = resolveParameterValue(boundSql, metaObject, mapping);
            formattedValues.add(formatValue(value));
        }

        if (formattedValues.isEmpty()) {
            return sql;
        }

        // 阶段二：StringBuilder 单次遍历，遇到 ? 即替换为对应参数值
        StringBuilder sb = new StringBuilder(sql.length() + formattedValues.size() * 16);
        int paramIndex = 0;
        for (int i = 0; i < sql.length(); i++) {
            char c = sql.charAt(i);
            if (c == '?' && paramIndex < formattedValues.size()) {
                sb.append(formattedValues.get(paramIndex++));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 按优先级解析参数值
     */
    private Object resolveParameterValue(BoundSql boundSql, MetaObject metaObject, ParameterMapping mapping) {
        String property = mapping.getProperty();

        // 1. additionalParameters（MyBatis 内部临时参数，如 foreach 产生的）
        if (boundSql.hasAdditionalParameter(property)) {
            return boundSql.getAdditionalParameter(property);
        }

        if (metaObject == null) {
            return null;
        }

        // 2. MyBatis-Plus Wrapper 嵌套参数：ew.paramNameValuePairs.MPGENVAL1
        if (property.startsWith("ew.")) {
            return resolveNestedEwParameter(metaObject, property);
        }

        // 3. 普通参数
        try {
            return metaObject.getValue(property);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 解析 MyBatis-Plus Wrapper 的嵌套参数（如 ew.paramNameValuePairs.MPGENVAL1）
     */
    private Object resolveNestedEwParameter(MetaObject metaObject, String property) {
        try {
            Object ew = metaObject.getValue("ew");
            if (ew != null) {
                MetaObject ewMeta = SystemMetaObject.forObject(ew);
                String nestedPath = property.substring(3); // 去掉 "ew."
                return ewMeta.getValue(nestedPath);
            }
        } catch (Exception ignored) {
            // 反射异常不中断
        }
        return null;
    }


    /**
     * 格式化参数值为 SQL 字面量（线程安全，无 SimpleDateFormat）
     */
    private String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Date date) {
            return "'" + date.toInstant().atZone(java.time.ZoneId.systemDefault())
                    .toLocalDateTime().format(DATETIME_FMT) + "'";
        }
        if (value instanceof LocalDateTime ldt) {
            return "'" + ldt.format(DATETIME_FMT) + "'";
        }
        if (value instanceof LocalDate ld) {
            return "'" + ld.format(DATE_FMT) + "'";
        }
        if (value instanceof LocalTime lt) {
            return "'" + lt.format(TIME_FMT) + "'";
        }
        // 字符串、枚举等，转义单引号防止注入
        return "'" + value.toString().replace("'", "''") + "'";
    }

    // ========================= 辅助方法 =========================

    /**
     * 解析 Mapper 方法标识（如 UserMapper.selectById）
     */
    private String resolveSqlSource(StatementHandler handler) {
        try {
            MetaObject metaObject = SystemMetaObject.forObject(handler);
            MappedStatement ms = (MappedStatement) metaObject.getValue("delegate.mappedStatement");
            if (ms != null) {
                String id = ms.getId();
                // 命中缓存直接返回，避免重复 split
                return sqlSourceCache.computeIfAbsent(id, this::formatSqlSourceId);
            }
        } catch (Exception ignored) {
        }
        return "unknown";
    }

    /**
     * 格式化 MappedStatement id 为 MapperClassName.methodName
     */
    private String formatSqlSourceId(String id) {
        String[] parts = id.split("\\.");
        if (parts.length >= 2) {
            return parts[parts.length - 2] + "." + parts[parts.length - 1];
        }
        return id;
    }

    /**
     * 获取当前数据源名称（兼容 dynamic-datasource）
     */
    private String resolveDataSourceName() {
        if (peekCurrDataSource != null) {
            try {
                Object name = peekCurrDataSource.invoke(null);
                return name != null ? name.toString() : "default";
            } catch (Exception ignored) {
            }
        }
        return "default";
    }

    /**
     * 将对象序列化为 JSON 字符串，失败时降级为 toString()
     */
    private String toJson(Object obj) {
        try {
            return JSON_MAPPER.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("JSON 序列化失败，降级为 toString: {}", e.getMessage());
            return String.valueOf(obj);
        }
    }

    // ========================= Interceptor 接口实现 =========================

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        if (properties == null) {
            return;
        }
        String enabledStr = properties.getProperty("enabled");
        if (enabledStr != null) {
            this.enabled = Boolean.parseBoolean(enabledStr);
        }
        String printSqlStr = properties.getProperty("printSql");
        if (printSqlStr != null) {
            this.printSql = Boolean.parseBoolean(printSqlStr);
        }
        String slowThresholdStr = properties.getProperty("slowThreshold");
        if (slowThresholdStr != null) {
            this.slowThreshold = Long.parseLong(slowThresholdStr);
        }
        String printResultStr = properties.getProperty("printResult");
        if (printResultStr != null) {
            this.printResult = Boolean.parseBoolean(printResultStr);
        }
        String printResultDataStr = properties.getProperty("printResultData");
        if (printResultDataStr != null) {
            this.printResultData = Boolean.parseBoolean(printResultDataStr);
        }
        String maxResultDataSizeStr = properties.getProperty("maxResultDataSize");
        if (maxResultDataSizeStr != null) {
            this.maxResultDataSize = Integer.parseInt(maxResultDataSizeStr);
        }
    }

    // ========================= Setter（支持编程式配置） =========================

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setPrintSql(boolean printSql) {
        this.printSql = printSql;
    }

    public void setSlowThreshold(long slowThreshold) {
        this.slowThreshold = slowThreshold;
    }

    public void setPrintResult(boolean printResult) {
        this.printResult = printResult;
    }

    public void setPrintResultData(boolean printResultData) {
        this.printResultData = printResultData;
    }

    public void setMaxResultDataSize(int maxResultDataSize) {
        this.maxResultDataSize = maxResultDataSize;
    }
}
