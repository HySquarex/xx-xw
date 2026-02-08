package com.study.ss.rwsplit.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @author hanyangyang
 * @since 2026/2/8
 **/
@Data
@TableName("user")
public class User {
    private Long id;
    private String username;
    private String email;
}
