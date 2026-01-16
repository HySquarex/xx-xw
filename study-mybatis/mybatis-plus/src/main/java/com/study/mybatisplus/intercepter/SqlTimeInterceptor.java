package com.study.mybatisplus.intercepter;

import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.util.Properties;

/**
 * 拦截器拦截的是什么？
 * 拦截的是mybatis的四大组件中方法的调用
 Executor（执行器）
 Executor 是 MyBatis 执行 SQL 的顶层调度者，负责管理一级/二级缓存、事务提交与回滚，并调用底层组件完成实际查询或更新操作。
 通过拦截 Executor 的 query() 或 update() 方法，可以在 SQL 执行前/后插入全局逻辑，例如：记录完整 SQL 日志与执行耗时、实现基于用户角色的数据权限过滤（如自动附加部门条件）、动态路由读写数据源（读库/写库分离），或临时禁用缓存以保证强一致性。
 StatementHandler（语句处理器）
 StatementHandler 负责创建和预编译 JDBC 的 PreparedStatement，是 SQL 语句真正“成型”的关键环节，它将 Mapper 中定义的 SQL 模板转化为可执行的数据库语句。
 拦截 StatementHandler 的 prepare() 方法，可以在 SQL 发往数据库前对其进行解析和改写，典型应用包括：自动添加分页语句（如 LIMIT 或 ROWNUM）、注入多租户标识（如 AND tenant_id = ?）、屏蔽敏感表字段、或对 SELECT * 进行优化为具体列名，从而提升性能与安全性。
 ParameterHandler（参数处理器）
 ParameterHandler 的作用是将 Java 方法传入的参数对象（如实体类、Map 等）按顺序或命名规则绑定到 SQL 的占位符（?）中，完成 Java 类型到 JDBC 类型的转换。
 拦截 ParameterHandler 的 setParameters() 方法，可在参数写入数据库前进行加工处理，例如：对手机号、身份证等敏感字段自动加密存储；为 create_time、update_by 等审计字段自动填充当前时间或用户信息；或将枚举值转为数据库对应的 code 值，实现透明的类型适配。
 ResultSetHandler（结果集处理器）
 ResultSetHandler 负责将 JDBC 查询返回的 ResultSet 按照 ResultMap 映射规则转换为 Java 对象（POJO、Map 等），处理嵌套结果、关联查询及类型转换等复杂映射逻辑。
 拦截 ResultSetHandler 的 handleResultSets() 方法，可在结果返回给业务层前对数据进行后处理，例如：对已查出的手机号、银行卡号等字段自动脱敏（如显示为 138****5678）；根据当前用户权限动态移除无权查看的字段（如薪资）；或将数据库中的状态码（0/1）自动转为中文描述（“启用”/“禁用”），提升前端展示体验。
 * @author hanyangyang
 * @since 2026/1/16
 **/
@Intercepts({// 拦截 6 参数版本（CachingExecutor 实际调用的）
        @Signature(
                type = Executor.class,
                method = "query",
                args = {
                        MappedStatement.class,
                        Object.class,
                        RowBounds.class,
                        ResultHandler.class,
                        CacheKey.class,      // ← 必须加上
                        BoundSql.class       // ← 必须加上
                }
        ),
        // 为了兼容无缓存场景，也保留 4 参数版本（可选）
        @Signature(
                type = Executor.class,
                method = "query",
                args = {
                        MappedStatement.class,
                        Object.class,
                        RowBounds.class,
                        ResultHandler.class
                }
        )})
public class SqlTimeInterceptor implements Interceptor {
    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        long start = System.currentTimeMillis();

        // 执行原方法
        Object result = invocation.proceed();

        long end = System.currentTimeMillis();
        //获取拦截方法的如惨
        MappedStatement ms = (MappedStatement) invocation.getArgs()[0];
        String sqlId = ms.getId(); // 如 com.example.UserMapper.selectById

        long time = end - start;
        System.out.println("【查询耗时】SQL ID: " + sqlId + ", 耗时: " + time + "ms");
        return result;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target,this);
    }

    @Override
    public void setProperties(Properties properties) {
        Interceptor.super.setProperties(properties);
    }
}
