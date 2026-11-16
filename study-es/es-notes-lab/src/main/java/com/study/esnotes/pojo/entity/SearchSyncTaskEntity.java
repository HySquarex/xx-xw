package com.study.esnotes.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName(value = "search_sync_task")
public class SearchSyncTaskEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long noteId;
    private String status;
    private Integer attempts;
    private String lastError;
    private Instant createdAt;
}
