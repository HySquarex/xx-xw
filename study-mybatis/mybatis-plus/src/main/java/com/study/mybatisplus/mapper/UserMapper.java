package com.study.mybatisplus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.study.mybatisplus.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author hanyangyang
 * @since 2026/1/16
 **/
@Mapper
public interface UserMapper extends BaseMapper<User> {

}
