package com.xx.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xx.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper 接口
 * <p>
 * 继承 MyBatis Plus 的 BaseMapper，获得基础 CRUD 能力
 * </p>
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    // 可在此添加自定义 SQL 方法
    // 例如：根据用户名查询
    // User selectByUsername(String username);
}
