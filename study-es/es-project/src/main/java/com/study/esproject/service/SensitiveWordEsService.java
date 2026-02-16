package com.study.esproject.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.study.esproject.common.EsIndexConstant;
import com.study.esproject.pojo.SensitiveWord;
import com.study.starter.common.web.exception.BusinessException;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 敏感词ES服务类
 * 使用Elasticsearch存储和管理敏感词，支持页面维护功能
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Slf4j
@Service
public class SensitiveWordEsService {

    @Resource
    private ElasticsearchClient elasticsearchClient;

    /**
     * 敏感词缓存（内存中快速检索）
     */
    private final ConcurrentHashMap<String, SensitiveWord> sensitiveWordCache = new ConcurrentHashMap<>();

    /**
     * 初始化时从ES加载敏感词到缓存
     */
    @PostConstruct
    public void initSensitiveWordsFromES() {
        try {
            loadSensitiveWordsFromES();
            log.info("敏感词缓存初始化完成，共加载 {} 个敏感词", sensitiveWordCache.size());
        } catch (Exception e) {
            log.error("初始化敏感词缓存失败", e);
        }
    }

    /**
     * 从ES加载所有启用的敏感词到缓存
     * 
     * @throws IOException ES操作异常
     */
    public void loadSensitiveWordsFromES() throws IOException {
        // 查询所有启用的敏感词
        Query query = Query.of(q -> q.term(t -> t.field("status").value("ENABLED")));
        
        SearchRequest searchRequest = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .query(query)
                .size(10000) // 假设敏感词不会超过10000个
                .build();

        SearchResponse<SensitiveWord> response = elasticsearchClient.search(searchRequest, SensitiveWord.class);

        sensitiveWordCache.clear();
        for (Hit<SensitiveWord> hit : response.hits().hits()) {
            SensitiveWord word = hit.source();
            if (word != null && StringUtils.hasText(word.getWord())) {
                sensitiveWordCache.put(word.getWord().trim(), word);
            }
        }
        
        log.info("从ES加载敏感词完成，共 {} 个", sensitiveWordCache.size());
    }

    /**
     * 添加敏感词
     * 
     * @param sensitiveWord 敏感词对象
     * @throws IOException ES操作异常
     */
    public void addSensitiveWord(SensitiveWord sensitiveWord) throws IOException {
        if (sensitiveWord == null || !StringUtils.hasText(sensitiveWord.getWord())) {
            throw new BusinessException("敏感词内容不能为空");
        }

        // 设置默认值
        sensitiveWord.setCreateTime(LocalDateTime.now());
        sensitiveWord.setUpdateTime(LocalDateTime.now());
        
        if (!StringUtils.hasText(sensitiveWord.getStatus())) {
            sensitiveWord.setStatus("ENABLED");
        }
        
        if (!StringUtils.hasText(sensitiveWord.getReplacement())) {
            sensitiveWord.setReplacement("***");
        }

        String wordId = UUID.randomUUID().toString();
        
        IndexRequest<SensitiveWord> indexRequest = new IndexRequest.Builder<SensitiveWord>()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .id(wordId)
                .document(sensitiveWord)
                .build();

        elasticsearchClient.index(indexRequest);
        
        // 更新缓存
        sensitiveWordCache.put(sensitiveWord.getWord().trim(), sensitiveWord);
        
        log.info("添加敏感词成功: {}", sensitiveWord.getWord());
    }

    /**
     * 更新敏感词
     * 
     * @param sensitiveWord 敏感词对象
     * @throws IOException ES操作异常
     */
    public void updateSensitiveWord(SensitiveWord sensitiveWord) throws IOException {
        if (sensitiveWord == null || Objects.isNull(sensitiveWord.getId())) {
            throw new BusinessException("敏感词ID不能为空");
        }

        sensitiveWord.setUpdateTime(LocalDateTime.now());
        
        UpdateRequest<SensitiveWord, SensitiveWord> updateRequest = new UpdateRequest.Builder<SensitiveWord, SensitiveWord>()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .id(String.valueOf(sensitiveWord.getId()))
                .doc(sensitiveWord)
                .build();

        elasticsearchClient.update(updateRequest, SensitiveWord.class);
        
        // 更新缓存
        if (StringUtils.hasText(sensitiveWord.getWord())) {
            sensitiveWordCache.put(sensitiveWord.getWord().trim(), sensitiveWord);
        }
        
        log.info("更新敏感词成功: {}", sensitiveWord.getWord());
    }

    /**
     * 删除敏感词
     * 
     * @param id 敏感词ID
     * @throws IOException ES操作异常
     */
    public void deleteSensitiveWord(Long id) throws IOException {
        if (Objects.isNull(id)) {
            throw new BusinessException("敏感词ID不能为空");
        }

        // 先获取原数据用于清除缓存
        SensitiveWord existingWord = getSensitiveWordById(id);
        
        DeleteRequest deleteRequest = new DeleteRequest.Builder()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .id(String.valueOf(id))
                .build();

        elasticsearchClient.delete(deleteRequest);
        
        // 清除缓存
        if (existingWord != null && StringUtils.hasText(existingWord.getWord())) {
            sensitiveWordCache.remove(existingWord.getWord().trim());
        }
        
        log.info("删除敏感词成功: ID={}", id);
    }

    /**
     * 根据ID获取敏感词
     * 
     * @param id 敏感词ID
     * @return 敏感词对象
     * @throws IOException ES操作异常
     */
    public SensitiveWord getSensitiveWordById(Long id) throws IOException {
        if (Objects.isNull(id)) {
            throw new BusinessException("敏感词ID不能为空");
        }

        GetRequest getRequest = new GetRequest.Builder()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .id(String.valueOf(id))
                .build();

        GetResponse<SensitiveWord> response = elasticsearchClient.get(getRequest, SensitiveWord.class);
        
        if (!response.found()) {
            return null;
        }
        
        return response.source();
    }

    /**
     * 分页查询敏感词列表
     * 
     * @param keyword 搜索关键词
     * @param type 敏感词类型
     * @param status 状态
     * @param page 页码
     * @param size 每页大小
     * @return 敏感词列表
     * @throws IOException ES操作异常
     */
    public List<SensitiveWord> searchSensitiveWords(String keyword, String type, String status, int page, int size) throws IOException {
        SearchRequest.Builder searchBuilder = new SearchRequest.Builder()
                .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                .from(page * size)
                .size(size)
                .sort(s -> s.field(f -> f.field("createTime").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)));

        // 构建查询条件
        List<Query> queries = new ArrayList<>();
        
        // 添加关键词查询
        if (StringUtils.hasText(keyword)) {
            queries.add(Query.of(q -> q.multiMatch(m -> m
                    .query(keyword)
                    .fields("word", "type"))));
        }
        
        // 添加类型筛选
        if (StringUtils.hasText(type)) {
            queries.add(Query.of(q -> q.term(t -> t.field("type").value(type))));
        }
        
        // 添加状态筛选
        if (StringUtils.hasText(status)) {
            queries.add(Query.of(q -> q.term(t -> t.field("status").value(status))));
        }

        // 如果有查询条件，使用bool查询组合
        if (!queries.isEmpty()) {
            searchBuilder.query(q -> q.bool(b -> b.must(queries)));
        }

        SearchRequest searchRequest = searchBuilder.build();
        SearchResponse<SensitiveWord> response = elasticsearchClient.search(searchRequest, SensitiveWord.class);

        List<SensitiveWord> results = new ArrayList<>();
        for (Hit<SensitiveWord> hit : response.hits().hits()) {
            results.add(hit.source());
        }

        return results;
    }

    /**
     * 获取缓存中的敏感词（用于快速检测）
     * 
     * @return 敏感词缓存
     */
    public ConcurrentHashMap<String, SensitiveWord> getSensitiveWordCache() {
        return sensitiveWordCache;
    }

    /**
     * 重新加载缓存（当在页面上修改了敏感词后调用）
     * 
     * @throws IOException ES操作异常
     */
    public void reloadCache() throws IOException {
        loadSensitiveWordsFromES();
    }

    /**
     * 批量导入敏感词
     * 
     * @param words 敏感词列表
     * @throws IOException ES操作异常
     */
    public void batchImportSensitiveWords(List<SensitiveWord> words) throws IOException {
        if (words == null || words.isEmpty()) {
            throw new BusinessException("敏感词列表不能为空");
        }

        List<BulkOperation> operations = new ArrayList<>();
        
        for (SensitiveWord word : words) {
            if (!StringUtils.hasText(word.getWord())) {
                continue;
            }
            
            word.setCreateTime(LocalDateTime.now());
            word.setUpdateTime(LocalDateTime.now());
            if (!StringUtils.hasText(word.getStatus())) {
                word.setStatus("ENABLED");
            }
            if (!StringUtils.hasText(word.getReplacement())) {
                word.setReplacement("***");
            }

            String wordId = UUID.randomUUID().toString();
            
            operations.add(BulkOperation.of(op -> op.index(idx -> idx
                    .index(EsIndexConstant.INDEX_SENSITIVE_WORD)
                    .id(wordId)
                    .document(word))));
        }

        if (!operations.isEmpty()) {
            BulkRequest bulkRequest = new BulkRequest.Builder()
                    .operations(operations)
                    .build();
            
            elasticsearchClient.bulk(bulkRequest);
            
            // 重新加载缓存
            loadSensitiveWordsFromES();
            
            log.info("批量导入敏感词完成，共 {} 个", words.size());
        }
    }
}