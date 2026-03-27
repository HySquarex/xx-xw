package com.study.mpp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

/**
 * 加密模糊搜索的实体类
 */
@Data
public class EncryptFuzzySearch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String phone;
    // AES加密后的手机号
    private String encryptPhone;
    // 用来模糊搜索的手机号内容，对手机号进行拆分后，在使用sha256计算摘要hash,最后进行 拼接
    // 比如 123456，分别对1，2，3，4，5，6，12，23，34，45，56，123，234。。。进行摘要计算，然后拼接
    // 搜索时对用户输入进行摘要计算，然后对这个字段进行模糊匹配
    private String searchPhone;
}
