package com.study.esnotes.schedual;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import jakarta.annotation.Resource;
import lombok.CustomLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;
import org.springframework.stereotype.Component;

/**
 * 数据同步定时任务
 */

@Slf4j
@Component
public class DataSyncSchedule {
    @Resource
    private ElasticsearchClient esClient;

    @Resource
    private JdbcClient jdbcClient;

    @Scheduled(cron = "*/5 * * * * ?")
    public void syncTest(){
      log.info("数据同步任务开始执行");

    }
}
