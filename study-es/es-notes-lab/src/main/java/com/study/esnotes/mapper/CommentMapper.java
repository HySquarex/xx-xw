package com.study.esnotes.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.study.esnotes.pojo.entity.CommentEntity;
import org.apache.ibatis.annotations.Param;

public interface CommentMapper extends BaseMapper<CommentEntity> {
    /**
     * 分页读取楼层或回复，包括删除占位。
     *
     * @param page 分页参数
     * @param noteId 笔记 ID
     * @param rootId 根评论 ID，顶层列表为空
     * @return 评论分页
     */
    Page<CommentEntity> selectFloorPage(Page<CommentEntity> page, @Param("noteId") long noteId, @Param("rootId") Long rootId);

    /**
     * 读取评论，需要时获取行锁。
     *
     * @param id 评论 ID
     * @param lock 是否加行锁
     * @return 评论，不存在时为空
     */
    CommentEntity selectDetail(@Param("id") long id, @Param("lock") boolean lock);
    /**
     * 查询笔记全部评论，包含删除记录。
     *
     * @param noteId 笔记 ID
     * @return 带作者昵称的评论
     */
    java.util.List<CommentEntity> selectSyncComments(@Param("noteId") long noteId);

    /**
     * 统计公开笔记中的未删除评论。
     *
     * @return 有效评论数
     */
    long countPublishedComments();
}
