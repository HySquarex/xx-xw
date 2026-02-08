package com.study.ss.rwsplit;

import com.study.ss.rwsplit.entity.User;
import com.study.ss.rwsplit.service.IUserService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@Slf4j
@SpringBootTest(classes = RwSplitApplication.class)
class RwSplitApplicationTests {
    @Autowired
    private IUserService userService;

    @Test
    void contextLoads() {
        User user = new User();
        user.setUsername("zhangsan");
        user.setEmail("zhangsan@123.com");
        userService.save(user);
    }

    @Test
    void testRead(){
        List<User> list = userService.list();
        log.info("查询结果：{}",list);
    }

}
