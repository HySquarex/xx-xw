package com.study.esproject.service;

import com.study.esproject.pojo.SensitiveWord;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 敏感词过滤服务
 * 使用Trie树算法实现高效的敏感词检测和过滤
 * 与ES服务集成，支持动态维护
 * 
 * @author hanyangyang
 * @since 2026/1/1
 */
@Slf4j
@Service
public class SensitiveWordFilterService {
    
    @Resource
    private SensitiveWordEsService sensitiveWordEsService;
    
    /**
     * 敏感词Trie树根节点
     */
    private final TrieNode rootNode = new TrieNode();

    /**
     * 初始化敏感词库
     * 从ES服务加载敏感词到Trie树
     */
    public void initSensitiveWords() {
        try {
            log.info("开始初始化敏感词库...");
            
            // 从ES服务获取缓存的敏感词
            ConcurrentHashMap<String, SensitiveWord> wordCache = sensitiveWordEsService.getSensitiveWordCache();
            
            // 重建Trie树
            rebuildTrieTree(wordCache);
            
            log.info("敏感词库初始化完成，共加载 {} 个敏感词", wordCache.size());
        } catch (Exception e) {
            log.error("初始化敏感词库失败", e);
        }
    }

    /**
     * 重建Trie树
     * 
     * @param wordCache 敏感词缓存
     */
    private void rebuildTrieTree(ConcurrentHashMap<String, SensitiveWord> wordCache) {
        // 清空现有Trie树
        rootNode.getChildren().clear();
        
        // 重新构建
        for (SensitiveWord word : wordCache.values()) {
            if (word != null && StringUtils.hasText(word.getWord())) {
                String wordStr = word.getWord().trim();
                TrieNode currentNode = rootNode;
                for (char c : wordStr.toCharArray()) {
                    currentNode = currentNode.getChildren().computeIfAbsent(c, k -> new TrieNode());
                }
                currentNode.setEndOfWord(true);
                currentNode.setSensitiveWord(word);
            }
        }
    }

    /**
     * 当ES中的敏感词发生变化时，重新加载缓存和Trie树
     */
    public void reloadSensitiveWords() {
        try {
            sensitiveWordEsService.reloadCache();
            initSensitiveWords();
            log.info("敏感词库重新加载完成");
        } catch (Exception e) {
            log.error("重新加载敏感词库失败", e);
        }
    }

    /**
     * 检测文本是否包含敏感词
     * 
     * @param text 待检测文本
     * @return true-包含敏感词，false-不包含
     */
    public boolean containsSensitiveWord(String text) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        
        return !findSensitiveWords(text).isEmpty();
    }

    /**
     * 查找文本中的所有敏感词
     * 
     * @param text 待检测文本
     * @return 敏感词列表
     */
    public List<SensitiveWordMatch> findSensitiveWords(String text) {
        List<SensitiveWordMatch> matches = new ArrayList<>();
        
        if (!StringUtils.hasText(text)) {
            return matches;
        }
        
        char[] chars = text.toCharArray();
        
        for (int i = 0; i < chars.length; i++) {
            TrieNode node = rootNode;
            for (int j = i; j < chars.length; j++) {
                char c = chars[j];
                node = node.getChildren().get(c);
                
                if (node == null) {
                    break;
                }
                
                if (node.isEndOfWord()) {
                    SensitiveWordMatch match = new SensitiveWordMatch();
                    match.setWord(node.getSensitiveWord().getWord());
                    match.setType(node.getSensitiveWord().getType());
                    match.setStartIndex(i);
                    match.setEndIndex(j);
                    match.setOriginalText(text.substring(i, j + 1));
                    matches.add(match);
                }
            }
        }
        
        return matches;
    }

    /**
     * 过滤敏感词
     * 
     * @param text 原始文本
     * @return 过滤后的文本
     */
    public String filterSensitiveWords(String text) {
        if (!StringUtils.hasText(text)) {
            return text;
        }
        
        List<SensitiveWordMatch> matches = findSensitiveWords(text);
        
        if (CollectionUtils.isEmpty(matches)) {
            return text;
        }
        
        // 按位置排序，避免替换冲突
        matches.sort(Comparator.comparingInt(SensitiveWordMatch::getStartIndex));
        
        StringBuilder result = new StringBuilder(text);
        int offset = 0;
        
        for (SensitiveWordMatch match : matches) {
            String replacement = match.getSensitiveWord().getReplacement();
            if (replacement == null) {
                replacement = "***"; // 默认替换为***
            }
            
            int start = match.getStartIndex() + offset;
            int end = match.getEndIndex() + 1 + offset;
            
            result.replace(start, end, replacement);
            offset += replacement.length() - match.getOriginalText().length();
        }
        
        return result.toString();
    }

    /**
     * 获取敏感词统计信息
     * 
     * @return 统计信息Map
     */
    public Map<String, Object> getStatistics() {
        try {
            Map<String, Object> stats = new HashMap<>();
            ConcurrentHashMap<String, SensitiveWord> cache = sensitiveWordEsService.getSensitiveWordCache();
            stats.put("totalWords", cache.size());
            
            Map<String, Integer> typeCount = new HashMap<>();
            for (SensitiveWord word : cache.values()) {
                if (word != null && word.getType() != null) {
                    typeCount.merge(word.getType(), 1, Integer::sum);
                }
            }
            stats.put("typeDistribution", typeCount);
            
            return stats;
        } catch (Exception e) {
            log.error("获取敏感词统计信息失败", e);
            Map<String, Object> errorStats = new HashMap<>();
            errorStats.put("totalWords", 0);
            errorStats.put("error", "获取统计信息失败");
            return errorStats;
        }
    }

    /**
     * Trie树节点类
     */
    private static class TrieNode {
        private final Map<Character, TrieNode> children = new HashMap<>();
        private boolean endOfWord = false;
        private SensitiveWord sensitiveWord;
        
        public Map<Character, TrieNode> getChildren() {
            return children;
        }
        
        public boolean isEndOfWord() {
            return endOfWord;
        }
        
        public void setEndOfWord(boolean endOfWord) {
            this.endOfWord = endOfWord;
        }
        
        public SensitiveWord getSensitiveWord() {
            return sensitiveWord;
        }
        
        public void setSensitiveWord(SensitiveWord sensitiveWord) {
            this.sensitiveWord = sensitiveWord;
        }
    }

    /**
     * 敏感词匹配结果类
     */
    public static class SensitiveWordMatch {
        private String word;           // 敏感词
        private String type;           // 敏感词类型
        private int startIndex;        // 起始位置
        private int endIndex;          // 结束位置
        private String originalText;   // 原始匹配文本
        
        // getter和setter方法
        public String getWord() { return word; }
        public void setWord(String word) { this.word = word; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public int getStartIndex() { return startIndex; }
        public void setStartIndex(int startIndex) { this.startIndex = startIndex; }
        
        public int getEndIndex() { return endIndex; }
        public void setEndIndex(int endIndex) { this.endIndex = endIndex; }
        
        public String getOriginalText() { return originalText; }
        public void setOriginalText(String originalText) { this.originalText = originalText; }
        
        public SensitiveWord getSensitiveWord() {
            SensitiveWord wordObj = new SensitiveWord();
            wordObj.setWord(this.word);
            wordObj.setType(this.type);
            wordObj.setReplacement("***");
            return wordObj;
        }
    }
}