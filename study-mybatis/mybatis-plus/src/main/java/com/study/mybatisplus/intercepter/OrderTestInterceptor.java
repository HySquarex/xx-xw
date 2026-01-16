package com.study.mybatisplus.intercepter;

import org.apache.ibatis.cache.CacheKey;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.executor.parameter.ParameterHandler;
import org.apache.ibatis.executor.resultset.ResultSetHandler;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * @author hanyangyang
 * @since 2026/1/17
 **/
// 拦截所有四大组件
@Intercepts({
        // 拦截 6 参数版本（CachingExecutor 实际调用的）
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
        ),
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class}),
        @Signature(type = ParameterHandler.class, method = "setParameters", args = {PreparedStatement.class}),
        @Signature(type = ResultSetHandler.class, method = "handleResultSets", args = {Statement.class})
})
public class OrderTestInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        Object target = invocation.getTarget();
        MetaObject metaObject = SystemMetaObject.forObject(target);

        // 不断 unwrap 代理，直到拿到真实对象
        // metaObject 是层层代理后的代理对象，代理对象实现了Proxy所以最外层的代理对象是有h属性的，然后剥开了第一层代理之后
        // 后面拿到的target就是实际就是Plugin对象，这个对象里面有一个target属性，所以针对这两个属性进行判断，一层一层剥离可以找到原始对象
        Object unwrap = MyBatisProxyUtils.unwrap(target);


        // 此时 metaObject.getOriginalObject() 就是原始对象
        Object realTarget = metaObject.getOriginalObject();
        String targetClassName = unwrap.getClass().getSimpleName();
        String methodName = invocation.getMethod().getName();
        System.out.println("【拦截】" + targetClassName + "." + methodName + "()");

        return invocation.proceed();
    }


    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }





    /**
     * MyBatis 代理对象解包工具类。
     * <p>
     * 在 MyBatis 拦截器（Interceptor）中，{@code invocation.getTarget()} 返回的是一个
     * JDK 动态代理对象（如 {@code com.sun.proxy.$Proxy123}），而非真实的 Executor、
     * StatementHandler 等组件实例。为了获取真实对象（例如用于日志打印、类型判断等），
     * 需要“穿透” MyBatis 的代理链。
     * </p>
     *
     * <h2>代理结构说明</h2>
     * MyBatis 使用 {@link Plugin}（实现了 {@link InvocationHandler}）对目标对象进行代理：
     * <pre>
     * $ProxyXXX (JDK 代理)
     *   └─ h = Plugin 实例（通过 Proxy.getInvocationHandler() 获取）
     *        └─ target = 真实对象（如 SimpleExecutor、PreparedStatementHandler）
     * </pre>
     *
     * <h2>为什么不能直接反射 {@code Proxy.h}？</h2>
     * <ul>
     *   <li>从 Java 9 开始，模块系统（JPMS）禁止反射访问 {@code java.base} 模块内部字段（如 {@code Proxy.h}）。</li>
     *   <li>直接调用 {@code Proxy.class.getDeclaredField("h").setAccessible(true)} 会抛出：
     *       {@code InaccessibleObjectException: Unable to make field ... accessible}</li>
     * </ul>
     *
     * <h2>本工具如何解决？</h2>
     * <ul>
     *   <li>✅ 使用标准 API {@link Proxy#getInvocationHandler(Object)} 获取 {@code InvocationHandler}（即 {@code Plugin} 实例）</li>
     *   <li>✅ 仅反射 {@code Plugin.target} 字段（属于 MyBatis，位于应用 classpath，无模块限制）</li>
     *   <li>✅ 支持多层代理（多个拦截器嵌套场景）</li>
     * </ul>
     *
     * <h2>使用示例</h2>
     * <pre>{@code
     * @Override
     * public Object intercept(Invocation invocation) throws Throwable {
     *     Object realTarget = MyBatisProxyUtils.unwrap(invocation.getTarget());
     *     System.out.println("真实组件类型: " + realTarget.getClass().getSimpleName());
     *     return invocation.proceed();
     * }
     * }</pre>
     *
     * @author YourName
     * @since 2026-01-17
     */
    public final class MyBatisProxyUtils {

        private MyBatisProxyUtils() {
            // 工具类，禁止实例化
        }

        /**
         * 递归解包 MyBatis 代理对象，返回最内层的真实目标对象。
         * <p>
         * 支持以下场景：
         * <ul>
         *   <li>单层代理：{@code $Proxy → Plugin → RealObject}</li>
         *   <li>多层代理：{@code $Proxy1 → Plugin1 → $Proxy2 → Plugin2 → RealObject}</li>
         *   <li>非代理对象：直接返回原对象</li>
         * </ul>
         * </p>
         *
         * @param target 可能是代理对象，也可能是真实对象
         * @return 真实的目标对象（如 {@code CachingExecutor}, {@code PreparedStatementHandler} 等）
         */
        public static Object unwrap(Object target) {
            if (target == null) {
                return null;
            }

            // 判断是否为 JDK 动态代理对象
            if (Proxy.isProxyClass(target.getClass())) {
                try {
                    // ✅ 安全方式：使用 JDK 公开 API 获取 InvocationHandler
                    InvocationHandler handler = Proxy.getInvocationHandler(target);

                    // 检查是否为 MyBatis 的 Plugin 代理
                    if (handler instanceof Plugin) {
                        // 反射获取 Plugin 内部的 target 字段（真实对象或下一层代理）
                        Field targetField = Plugin.class.getDeclaredField("target");
                        targetField.setAccessible(true);
                        Object nextTarget = targetField.get(handler);

                        // 递归解包，处理多层代理
                        return unwrap(nextTarget);
                    }
                    // 如果不是 MyBatis Plugin（如其他框架代理），直接返回
                    return target;
                } catch (Exception e) {
                    // 发生异常时保守返回原对象，避免中断业务逻辑
                    return target;
                }
            }

            // 非代理对象，直接返回
            return target;
        }
    }
}