package com.study.esnotes.schedual;

import com.study.esnotes.common.ApiException;
import com.study.esnotes.search.SyncTaskProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.search.sync-enabled", havingValue = "true")
public class SyncTaskSchedule {
    private static final Logger log = LoggerFactory.getLogger(SyncTaskSchedule.class);
    private final SyncTaskProcessor processor;

    /**
     * 创建可选的定时消费者。
     *
     * @param processor 串行任务消费者
     */
    public SyncTaskSchedule(SyncTaskProcessor processor) {
        this.processor = processor;
    }

    /**
     * 小批消费任务，维护期间跳过；TODO 未完成时保持默认关闭。
     */
    @Scheduled(fixedDelayString = "${app.search.sync-delay-ms:10000}")
    public void process() {
        try {
            processor.process(20);
        } catch (ApiException exception) {
            log.info("自动同步暂缓 reason={}", exception.getMessage());
        }
    }
}
