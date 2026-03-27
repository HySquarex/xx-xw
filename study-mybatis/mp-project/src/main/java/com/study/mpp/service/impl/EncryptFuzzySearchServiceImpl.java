package com.study.mpp.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.AES;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.study.mpp.entity.EncryptFuzzySearch;
import com.study.mpp.service.EncryptFuzzySearchService;
import com.study.mpp.mapper.EncryptFuzzySearchMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.DigestUtils;

import java.util.ArrayList;
import java.util.List;

/**
* @author hyy
* @description 针对表【encrypt_fuzzy_search】的数据库操作Service实现
* @createDate 2026-03-27 22:59:37
*/
@Service
public class EncryptFuzzySearchServiceImpl extends ServiceImpl<EncryptFuzzySearchMapper, EncryptFuzzySearch>
    implements EncryptFuzzySearchService{

    private static final String PHONE_ENCRYPT_KEY="phone_encrypt_ke";

    @Override
    public void saveEntity(String phone) {
        Assert.hasLength(phone,"手机号不能为空");

        EncryptFuzzySearch encryptFuzzySearch = new EncryptFuzzySearch();
        encryptFuzzySearch.setPhone(phone);

        // 加密手机号码
        String encryptBase64 = new AES(PHONE_ENCRYPT_KEY.getBytes()).encryptBase64(phone.getBytes());
        System.out.println(encryptBase64);
        encryptFuzzySearch.setEncryptPhone(encryptBase64);
        // 拆分手机号
        List<String> list = new ArrayList<>();
        List<String> sha256TextList = new ArrayList<>();
        int len = phone.length();
        for (int i = 0; i < len; i++) {
            for (int j = i + 1; j <= len; j++) {
                String substring = phone.substring(i, j);
                list.add(substring);
                sha256TextList.add(DigestUtil.sha256Hex(substring));
            }
        }
        System.out.println(list);
        System.out.println(sha256TextList);
        encryptFuzzySearch.setSearchPhone(CollUtil.join(sha256TextList,","));
        this.save(encryptFuzzySearch);
    }

    @Override
    public List<EncryptFuzzySearch> searchByKeyword(String phoneKeyword) {
        Assert.hasLength(phoneKeyword,"搜索关键字不能为空");
        String searchSha256 = DigestUtil.sha256Hex(phoneKeyword);
        return this.list(new LambdaQueryWrapper<EncryptFuzzySearch>().like(EncryptFuzzySearch::getSearchPhone, searchSha256));

    }
}




