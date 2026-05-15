package com.secondhand.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.admin.entity.SensitiveWord;
import com.secondhand.admin.mapper.SensitiveWordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 敏感词服务 — Redis 缓存 + 检测
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SensitiveWordService {

    private final SensitiveWordMapper sensitiveWordMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final String SENSITIVE_WORDS_KEY = "sensitive:words";

    /**
     * 启动时从 DB 加载敏感词到 Redis
     */
    @PostConstruct
    public void init() {
        try {
            List<SensitiveWord> words = sensitiveWordMapper.selectList(new LambdaQueryWrapper<>());
            if (!words.isEmpty()) {
                Set<String> wordSet = words.stream().map(SensitiveWord::getWord).collect(Collectors.toSet());
                redisTemplate.delete(SENSITIVE_WORDS_KEY);
                redisTemplate.opsForSet().add(SENSITIVE_WORDS_KEY, wordSet.toArray());
            }
            log.info("敏感词加载完成: {} 条", words.size());
        } catch (Exception e) {
            log.warn("敏感词加载失败（DB 未就绪）: {}", e.getMessage());
        }
    }

    public void refresh() {
        init();
    }

    /**
     * 检查文本是否包含敏感词，返回检测结果：null=通过，非null=检测到的问题
     */
    public String checkText(String text) {
        if (text == null || text.isBlank()) return null;

        Set<Object> words = redisTemplate.opsForSet().members(SENSITIVE_WORDS_KEY);
        if (words == null || words.isEmpty()) return null;

        for (Object obj : words) {
            String word = obj.toString();
            if (text.contains(word)) {
                return word;
            }
        }
        return null;
    }

    /**
     * 过滤文本中的敏感词：level=1 替换为 ***
     */
    public String filterText(String text) {
        if (text == null || text.isBlank()) return text;

        Set<Object> words = redisTemplate.opsForSet().members(SENSITIVE_WORDS_KEY);
        if (words == null || words.isEmpty()) return text;

        String result = text;
        for (Object obj : words) {
            String word = obj.toString();
            if (result.contains(word)) {
                result = result.replace(word, "***");
            }
        }
        return result;
    }
}
