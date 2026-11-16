package com.study.esnotes.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "sensitive_word")
public class SensitiveWordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String word;
    private String kind;
    private String category;
    private Boolean enabled;
    private Instant updatedAt;
}
