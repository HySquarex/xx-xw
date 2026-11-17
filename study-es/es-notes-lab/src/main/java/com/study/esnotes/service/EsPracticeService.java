package com.study.esnotes.service;

import com.study.esnotes.note.Note;
import com.study.esnotes.service.impl.SyncProjectionService;
import com.study.esnotes.service.NoteSearch.SearchInput;
import com.study.esnotes.service.NoteSearch.SearchPage;
import com.study.esnotes.service.SearchFeatures.*;
import java.io.IOException;
import java.time.Instant;
import java.util.List;

/** 新 ES 能力的练习入口；仅替换 TODO 方法体即可接通页面和业务流程。 */

public interface EsPracticeService {
    /**
     * 搜索筛选、聚合和热门笔记。
     *
     * @param input 全部搜索条件，标签全部满足，日期使用 UTC
     * @return 分页结果及基于全部命中文档的分类/标签计数
     * @throws IOException ES 通信失败
     */
     SearchPage search(SearchInput input) throws IOException;

    /**
     * 查找相似的公开笔记。
     *
     * @param note 已通过可见性检查的参照笔记
     * @param size 建议数量
     * @return 公开候选，排除参照笔记
     * @throws IOException ES 通信失败
     */
     List<NoteSearch.SearchHit> related(Note note, int size);

    /**
     * 获取输入建议。
     *
     * @param prefix 非空的输入内容
     * @return 去重的公开笔记标题
     * @throws IOException ES 通信失败
     */
     List<String> suggestions(String prefix);

    /**
     * 在指定笔记中搜索未删除评论。
     *
     * @param noteId 已通过可见性检查的笔记
     * @param keyword 非空关键词
     * @param page 从 1 开始的页码
     * @param size 每页数量
     * @return 原文和安全高亮分离的结果，保留根楼层与回复对象
     * @throws IOException ES 通信失败
     */
     CommentPage comments(long noteId, String keyword, int page, int size) ;

    /**
     * 保存一次成功的非空关键词搜索事件。
     *
     * @param event 服务端生成的事件，时间为 UTC
     * @throws IOException ES 通信失败
     */
     void recordEvent(SearchEvent event);

    /**
     * 统计窗口内搜索次数最多的关键词。
     *
     * @param from 包含的起点
     * @param to 不包含的终点
     * @return 按实际事件次数降序排列的候选，业务层再过滤敏感词
     * @throws IOException ES 通信失败
     */
     List<TrendingTerm> trending(Instant from, Instant to) ;

    /**
     * 管理员查看搜索统计。
     *
     * @param from 包含的起点
     * @param to 不包含的终点
     * @return UTC 按日搜索量、零结果数及其比例和无结果词
     * @throws IOException ES 通信失败
     */
     Statistics statistics(Instant from, Instant to);

    /**
     * 同步笔记及其评论，只有所有操作得到真实 ES 确认才返回。
     *
     * @param projection MySQL 最新快照，非公开笔记及删除评论需要删除 ES 文档
     * @throws IOException ES 通信或任意 Bulk 项失败
     */
     void synchronize(SyncProjectionService.Projection projection);
    /**
     * 为连续浏览打开快照。
     *
     * @return 新 PIT ID
     * @throws IOException ES 通信失败
     */
     String openPit();

    /**
     * 从同一快照继续查询。
     *
     * @param input 搜索上下文，始终从第一页开始
     * @param pitId 当前 PIT ID
     * @param after 上一批最后一条的原始 sort 值，首批为空
     * @return 最新 PIT ID、下一批 sort 值与结果，hasMore 不能仅凭猜测
     * @throws IOException ES 通信失败，PIT 过期应转换为 HTTP 410
     */
     CursorBatch cursor(SearchInput input, String pitId, List<Object> after);

    /**
     * 主动释放搜索快照。
     *
     * @param pitId 当前 PIT ID
     * @throws IOException ES 通信失败
     */
     void closePit(String pitId);

    /**
     * 创建新的笔记与评论版本索引。
     *
     * @param version 管理员指定的版本前缀，例如 notes_v2
     * @throws IOException ES 通信或确认失败
     */
     void createVersion(String version);
    /**
     * 向新索引回填一批数据库投影。
     *
     * @param version 新版本前缀
     * @param batch 一批笔记及评论，包含非公开/删除状态
     * @throws IOException ES 通信或任意 Bulk 项失败
     */
     void backfill(String version, List<SyncProjectionService.Projection> batch);

    /**
     * 核对新版本的数据与查询。
     *
     * @param version 待核对版本
     * @param expectedNotes 数据库公开笔记数
     * @param expectedComments 数据库公开笔记中的有效评论数
     * @return 是否通过数量、发布范围、排序和样例查询核对
     * @throws IOException ES 通信失败
     */
     boolean verifyVersion(String version, long expectedNotes, long expectedComments);

    /**
     * 在维护窗口中同时切换读写别名。
     *
     * @param version 已核对的新版本
     * @throws IOException ES 通信或未确认成功
     */
     void switchVersion(String version);


}
