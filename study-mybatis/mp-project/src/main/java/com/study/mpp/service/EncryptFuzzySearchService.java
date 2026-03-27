package com.study.mpp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.study.mpp.entity.EncryptFuzzySearch;

import java.util.List;

/**
* @author hyy
* @description 针对表【encrypt_fuzzy_search】的数据库操作Service
* @createDate 2026-03-27 22:59:37
*/
public interface EncryptFuzzySearchService extends IService<EncryptFuzzySearch> {

    /**
     * 保存实体类
     * @param phone
     */
    void saveEntity(String phone);

    /**
     * 模糊搜索
     * @param phoneKeyword
     * @return
     */
    List<EncryptFuzzySearch> searchByKeyword(String phoneKeyword);
}
