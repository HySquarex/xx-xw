package com.study.esnotes.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("search_index_rebuild")
public class IndexRebuildEntity {
    @TableId
    private Long id;
    private String targetVersion;
    private String stage;
    private Instant updatedAt;
}
