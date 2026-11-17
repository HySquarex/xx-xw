package com.study.esnotes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.study.esnotes.pojo.entity.NoteEntity;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;

public interface NoteMapper extends BaseMapper<NoteEntity> {
    /**
     * 分页读取公开笔记或作者的有效笔记，并关联作者昵称。
     *
     * @param page 分页参数
     * @param authorId 作者 ID，公开列表为空
     * @return 笔记分页
     */
    Page<NoteEntity> selectVisiblePage(Page<NoteEntity> page, @Param("authorId") Long authorId);

    /**
     * 读取未删除笔记，需要时获取行锁。
     *
     * @param id 笔记 ID
     * @param lock 是否加行锁
     * @return 笔记，不存在时为空
     */
    NoteEntity selectDetail(@Param("id") long id, @Param("lock") boolean lock);

    /**
     * 按更新时间分页读取同步数据，包含草稿和已删除状态。
     *
     * @param page 分页参数
     * @param updatedAt 更新时间下界，包含此时间
     * @return 按更新时间和 ID 排序的笔记分页
     */
    Page<NoteEntity> selectUpdatedPage(Page<NoteEntity> page, @Param("updatedAt") LocalDateTime updatedAt);
    /**
     * 读取用于同步的笔记，包含已删除状态及作者昵称。
     *
     * @param id 笔记 ID
     * @return 笔记，不存在时为空
     */
    NoteEntity selectSyncDetail(@Param("id") long id);
}
