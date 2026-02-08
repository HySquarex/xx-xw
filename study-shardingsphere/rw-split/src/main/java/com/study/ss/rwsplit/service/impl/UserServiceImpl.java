package com.study.ss.rwsplit.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.study.ss.rwsplit.entity.User;
import com.study.ss.rwsplit.mapper.IUserMapper;
import com.study.ss.rwsplit.service.IUserService;
import org.springframework.stereotype.Service;

/**
 * @author hanyangyang
 * @since 2026/2/8
 **/
@Service
public class UserServiceImpl extends ServiceImpl<IUserMapper, User> implements IUserService {
}
