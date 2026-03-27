package com.study.mpp;

import com.study.mpp.entity.EncryptFuzzySearch;
import com.study.mpp.service.EncryptFuzzySearchService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@Slf4j
@SpringBootTest
class MpProjectApplicationTests {

    @Resource
    private EncryptFuzzySearchService encryptFuzzySearchService;

    @Test
    void contextLoads() {
        encryptFuzzySearchService.saveEntity("18223658788");
    }
    @Test
    void testSearch(){
        List<EncryptFuzzySearch> encryptFuzzySearches = encryptFuzzySearchService.searchByKeyword("22");
        log.info("搜索结果：size:{},数据：{}",encryptFuzzySearches.size(),encryptFuzzySearches);
    }

}
