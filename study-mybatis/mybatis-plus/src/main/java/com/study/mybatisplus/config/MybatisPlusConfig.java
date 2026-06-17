package com.study.mybatisplus.config;

import com.baomidou.mybatisplus.autoconfigure.ConfigurationCustomizer;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.study.mybatisplus.intercepter.OrderTestInterceptor;
import com.study.mybatisplus.intercepter.SqlTimeInterceptor;
import com.study.mybatisplus.intercepter.sql.SqlPrintInterceptor;
import com.study.mybatisplus.intercepter.sql.SqlPrintInterceptorStatementHandlerParameterize;
import com.study.mybatisplus.intercepter.sql.SqlPrintInterceptorV2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author hanyangyang
 * @since 2026/1/17
 **/
@Configuration
public class MybatisPlusConfig {


    @Value("${mybatis.interceptor.sqllog.enabled:true}")
    private boolean enabled;

    @Value("${mybatis.interceptor.sqllog.print-sql:true}")
    private boolean printSql;

    @Value("${mybatis.interceptor.sqllog.slow-threshold:3000}")
    private long slowThreshold;

    @Value("${mybatis.interceptor.sqllog.print-result:true}")
    private boolean printResult;

    @Value("${mybatis.interceptor.sqllog.print-result-data:false}")
    private boolean printResultData;

    @Value("${mybatis.interceptor.sqllog.max-result-data-size:50}")
    private int maxResultDataSize;

    /**
     * 拦截器完全可以通过 @Bean 的方式直接注册到 MyBatis-Plus（或 MyBatis）中，
     * MybatisAutoConfiguration/MybatisPlusAutoConfiguration
     * 它会在创建 SqlSessionFactory 时，扫描 Spring 容器中所有 Interceptor 类型的 Bean 并添加到mybatis拦截器中
     * @return
     */
    @Bean
    public SqlPrintInterceptor sqlPrintInterceptor(){
        return new SqlPrintInterceptor();
    }

    /**
     * 生产环境建议使用这个，可以配合@RefreshScope实现动态配置
     * # MyBatis SQL 拦截器配置（支持 Nacos 动态刷新，修改后无需重启）
     * mybatis:
     *   interceptor:
     *     enabled: true              # 总开关
     *     print-sql: true            # 是否打印完整 SQL（带实际参数值）
     *     slow-threshold: 3000       # 慢 SQL 阈值（毫秒）
     *     print-result: true         # 是否打印结果集摘要（条数 / 影响行数）
     *     print-result-data: false   # 是否打印查询结果数据（调试时开启，生产关闭）
     *     max-result-data-size: 50   # print-result-data 开启时最多打印多少条
     * @return
     */
    @Bean
    public SqlPrintInterceptorV2 sqlPrintInterceptorV2() {
        SqlPrintInterceptorV2 interceptor = new SqlPrintInterceptorV2();
        interceptor.setEnabled(enabled);
        interceptor.setPrintSql(printSql);
        interceptor.setSlowThreshold(slowThreshold);
        interceptor.setPrintResult(printResult);
        interceptor.setPrintResultData(printResultData);
        interceptor.setMaxResultDataSize(maxResultDataSize);
        return interceptor;
    }

    /**
     * 在mybatis plus 环境下自定义mybatis配置 并添加拦截器
     * @return
     */
    @Bean
    public ConfigurationCustomizer configurationCustomizer(){
        return  configuration -> {
            configuration.addInterceptor(new SqlTimeInterceptor());
            configuration.addInterceptor(new SqlPrintInterceptorStatementHandlerParameterize());
            configuration.addInterceptor(new OrderTestInterceptor());
        };
    }

    /**
     * 配置mybatis plus插件，插件需要实现Mybatis plus 提供的InnerInterceptor 接口
     * 默认下，Mybatis plus 只向mybatis中注册了一个插件，就是MybatisPlusInteceptor,其他的插件可以通过实现提供的InnerInterceptor接口
     * 然后添加到MybatisPlusInterceptor中来完成注册
     * MyBatis-Plus 并没有“绕过” MyBatis 插件，而是：自己实现了一个 MyBatis 的 Interceptor 即 com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor
     * 在这个 Interceptor 内部维护一个 List<InnerInterceptor> 所有具体功能（分页、多租户、乐观锁等）都以 InnerInterceptor 形式注册进来
     * 在 intercept() 方法中，按顺序调用这些 InnerInterceptor 形成 责任链（Chain of Responsibility）
     * @return
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor(){
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        return interceptor;
    }

}
