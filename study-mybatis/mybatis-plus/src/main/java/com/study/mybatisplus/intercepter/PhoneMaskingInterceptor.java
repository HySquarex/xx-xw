package com.study.mybatisplus.intercepter;

import com.study.mybatisplus.entity.User;
import org.apache.ibatis.executor.resultset.ResultSetHandler;
import org.apache.ibatis.plugin.*;

import java.sql.Statement;
import java.util.List;

/**
 * @author hanyangyang
 * @since 2026/1/16
 **/
@Intercepts({
        @Signature(type = ResultSetHandler.class, method = "handleResultSets",
                args = {Statement.class})
})
public class PhoneMaskingInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        // 先执行原逻辑，获取结果列表
        Object result = invocation.proceed();

        // 如果结果是 List<User>，则遍历脱敏
        if (result instanceof List) {
            List<?> list = (List<?>) result;
            for (Object obj : list) {
                if (obj instanceof User) {
                    User user = (User) obj;
//                    String phone = user.getPhone();
//                    if (phone != null && phone.length() == 11) {
//                        String masked = phone.substring(0, 3) + "****" + phone.substring(7);
//                        user.setPhone(masked);
//                    }
                }
            }
        }

        return result;
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }
}
