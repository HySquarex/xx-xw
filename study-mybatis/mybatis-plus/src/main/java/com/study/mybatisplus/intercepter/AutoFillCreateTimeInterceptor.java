package com.study.mybatisplus.intercepter;

import com.study.mybatisplus.entity.User;
import org.apache.ibatis.executor.parameter.ParameterHandler;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;

import java.sql.PreparedStatement;

/**
 * @author hanyangyang
 * @since 2026/1/16
 **/
@Intercepts({
        @Signature(type = ParameterHandler.class, method = "setParameters",
                args = {PreparedStatement.class})
})
public class AutoFillCreateTimeInterceptor implements Interceptor {

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        ParameterHandler parameterHandler = (ParameterHandler) invocation.getTarget();

        // 通过反射获取 parameterObject（即传入的实体对象）
        MetaObject metaParam = SystemMetaObject.forObject(parameterHandler);
        Object parameterObject = metaParam.getValue("parameterObject");

        // 假设是 User 实体且 createTime 为 null
        if (parameterObject instanceof User) {
            User user = (User) parameterObject;
//            if (user.getCreateTime() == null) {
//                user.setCreateTime(new Date());
//            }
        }

        return invocation.proceed();
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }
}
