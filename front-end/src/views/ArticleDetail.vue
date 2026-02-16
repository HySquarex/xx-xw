<template>
  <div class="article-detail" v-loading="loading">
    <template v-if="article">
      <el-card class="article-card" shadow="never">
        <h1 class="title">{{ article.title }}</h1>
        <div class="meta">
          <span class="author">{{ article.authorName || '匿名' }}</span>
          <span class="time">{{ formatTime(article.publishTime) }}</span>
          <el-tag v-for="t in (article.tags || [])" :key="t" size="small" class="tag">{{ t }}</el-tag>
        </div>

        <!-- 阅读、点赞、评论数 -->
        <div class="stats-bar">
          <span class="stat-item">
            <el-icon><View /></el-icon>
            <strong>{{ article.viewCount ?? 0 }}</strong> 阅读
          </span>
          <span class="stat-item">
            <el-icon><ChatDotRound /></el-icon>
            <strong>{{ article.commentCount ?? 0 }}</strong> 评论
          </span>
          <span class="stat-item">
            <el-icon><Star /></el-icon>
            <strong>{{ article.likeCount ?? 0 }}</strong> 点赞
          </span>
        </div>

        <div class="cover" v-if="article.coverImage">
          <img :src="article.coverImage" :alt="article.title" />
        </div>
        <div class="content" v-html="contentHtml"></div>

        <!-- 操作按钮 -->
        <div class="actions">
          <el-button :type="liked ? 'primary' : 'default'" @click="toggleLike">
            <el-icon><Star /></el-icon>
            {{ liked ? '已点赞' : '点赞' }} ({{ article.likeCount ?? 0 }})
          </el-button>
          <el-button @click="collect">
            <el-icon><Collection /></el-icon>
            收藏
          </el-button>
          <el-button @click="router.push({ name: 'ArticleEditId', params: { id: article.id } })" v-if="article.id">
            <el-icon><Edit /></el-icon>
            编辑
          </el-button>
        </div>
      </el-card>

      <!-- 评论区域 -->
      <el-card class="comment-card" shadow="never">
        <template #header>
          <span>评论</span>
          <span class="comment-count">({{ article.commentCount ?? 0 }})</span>
        </template>
        <div class="comment-form">
          <el-input
            v-model="commentContent"
            type="textarea"
            :rows="3"
            :placeholder="replyPlaceholder"
            maxlength="500"
            show-word-limit
          />
          <div class="form-actions">
            <el-button v-if="replyingTo" link size="small" @click="cancelReply">取消回复</el-button>
            <el-button type="primary" class="submit-btn" @click="submitComment" :loading="submitting">发表评论</el-button>
          </div>
        </div>
        <div class="comment-list" v-loading="commentLoading">
          <div v-for="c in comments" :key="c.id" class="comment-item">
            <div class="comment-main">
              <span class="user">{{ c.userName || '匿名' }}</span>
              <span class="time">{{ formatTime(c.createTime) }}</span>
              <p class="text">{{ c.content }}</p>
              <div class="comment-actions">
                <el-button
                  link
                  size="small"
                  :type="likedCommentIds.has(c.id) ? 'primary' : undefined"
                  @click="toggleCommentLike(c)"
                >
                  点赞 {{ c.likeCount ?? 0 }}
                </el-button>
                <el-button link size="small" @click="replyTo(c)">回复</el-button>
                <el-button link size="small" type="danger" @click="deleteCommentConfirm(c)">删除</el-button>
              </div>
            </div>
            <div v-if="c.replies?.length" class="replies">
              <div v-for="r in c.replies" :key="r.id" class="reply-item">
                <span class="user">{{ r.userName }}</span>
                <span v-if="r.replyToUserName"> 回复 {{ r.replyToUserName }}</span>
                <span class="time">{{ formatTime(r.createTime) }}</span>
                <p class="text">{{ r.content }}</p>
                <div class="comment-actions">
                  <el-button
                    link
                    size="small"
                    :type="likedCommentIds.has(r.id) ? 'primary' : undefined"
                    @click="toggleCommentLike(r)"
                  >
                    点赞 {{ r.likeCount ?? 0 }}
                  </el-button>
                  <el-button link size="small" @click="replyTo(c, r)">回复</el-button>
                  <el-button link size="small" type="danger" @click="deleteCommentConfirm(r)">删除</el-button>
                </div>
              </div>
            </div>
          </div>
          <el-empty v-if="!commentLoading && !comments.length" description="暂无评论，来抢沙发吧" />
        </div>
      </el-card>
    </template>
    <el-empty v-else-if="!loading" description="文章不存在或已删除" />
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Star, Collection, Edit, View, ChatDotRound } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getArticleById, likeArticle, unlikeArticle, collectArticle } from '@/api/article'
import {
  getTopLevelComments,
  postComment,
  likeComment as apiLikeComment,
  unlikeComment as apiUnlikeComment,
  deleteComment as apiDeleteComment,
} from '@/api/comment'
import { getIdFromRoute, isValidId } from '@/utils/idHelper'

const route = useRoute()
const router = useRouter()
const id = computed(() => getIdFromRoute(route))

const article = ref(null)
const loading = ref(true)
const comments = ref([])
const commentLoading = ref(false)
const commentContent = ref('')
const submitting = ref(false)
const liked = ref(false)
const likedCommentIds = ref(new Set())
const replyingTo = ref(null)

const contentHtml = computed(() => {
  const c = article.value?.content
  if (!c) return ''
  return c.replace(/\n/g, '<br/>')
})

const replyPlaceholder = computed(() => {
  if (replyingTo.value) {
    return `回复 ${replyingTo.value.replyToUserName || '用户'}：`
  }
  return '写下你的评论...'
})

function formatTime(t) {
  if (!t) return ''
  return new Date(t).toLocaleString()
}

function loadArticle() {
  if (!isValidId(id.value)) return
  loading.value = true
  getArticleById(id.value)
    .then((res) => {
      article.value = res
    })
    .catch((e) => ElMessage.error(e.message || '加载失败'))
    .finally(() => (loading.value = false))
}

function loadComments() {
  if (!isValidId(id.value)) return
  commentLoading.value = true
  getTopLevelComments(id.value, 0, 50)
    .then((res) => {
      comments.value = Array.isArray(res) ? res : []
    })
    .catch(() => {})
    .finally(() => (commentLoading.value = false))
}

function toggleLike() {
  if (!isValidId(article.value?.id)) return
  const api = liked.value ? unlikeArticle : likeArticle
  api(article.value.id)
    .then(() => {
      liked.value = !liked.value
      if (article.value)
        article.value.likeCount = Math.max(0, (article.value.likeCount || 0) + (liked.value ? 1 : -1))
      ElMessage.success(liked.value ? '已点赞' : '已取消点赞')
    })
    .catch((e) => ElMessage.error(e.message || '操作失败'))
}

function collect() {
  if (!isValidId(article.value?.id)) return
  collectArticle(article.value.id)
    .then(() => {
      ElMessage.success('收藏成功')
      if (article.value) article.value.collectCount = (article.value.collectCount || 0) + 1
    })
    .catch((e) => ElMessage.error(e.message || '收藏失败'))
}

function submitComment() {
  const content = commentContent.value?.trim()
  if (!content) {
    ElMessage.warning('请输入评论内容')
    return
  }
  submitting.value = true
  const body = {
    articleId: id.value,
    content,
    userId: 1,
    userName: '当前用户',
  }
  if (replyingTo.value) {
    body.parentId = replyingTo.value.parentId
    body.replyToUserId = replyingTo.value.replyToUserId
    body.replyToUserName = replyingTo.value.replyToUserName
  }
  postComment(body)
    .then(() => {
      commentContent.value = ''
      replyingTo.value = null
      ElMessage.success('评论成功')
      loadComments()
      if (article.value) article.value.commentCount = (article.value.commentCount || 0) + 1
    })
    .catch((e) => ElMessage.error(e.message || '评论失败'))
    .finally(() => (submitting.value = false))
}

function replyTo(parentComment, replyComment) {
  const parentId = parentComment?.id
  const replyToUserId = replyComment ? replyComment.userId : parentComment?.userId
  const replyToUserName = replyComment ? replyComment.userName : parentComment?.userName
  replyingTo.value = { parentId, replyToUserId, replyToUserName }
  commentContent.value = replyToUserName ? `@${replyToUserName} ` : ''
}

function cancelReply() {
  replyingTo.value = null
  commentContent.value = ''
}

function toggleCommentLike(comment) {
  const isLiked = likedCommentIds.value.has(comment.id)
  const api = isLiked ? apiUnlikeComment : apiLikeComment
  api(comment.id)
    .then(() => {
      if (isLiked) {
        likedCommentIds.value.delete(comment.id)
        comment.likeCount = Math.max(0, (comment.likeCount || 0) - 1)
      } else {
        likedCommentIds.value.add(comment.id)
        comment.likeCount = (comment.likeCount || 0) + 1
      }
      likedCommentIds.value = new Set(likedCommentIds.value)
    })
    .catch(() => {})
}

function deleteCommentConfirm(comment) {
  ElMessageBox.confirm('确定删除这条评论？', '提示', { type: 'warning' })
    .then(() => apiDeleteComment(comment.id))
    .then(() => {
      ElMessage.success('已删除')
      loadComments()
      if (article.value) article.value.commentCount = Math.max(0, (article.value.commentCount || 0) - 1)
    })
    .catch((e) => e !== 'cancel' && ElMessage.error(e?.message || '删除失败'))
}

watch(id, () => {
  loadArticle()
  loadComments()
  likedCommentIds.value = new Set()
  replyingTo.value = null
}, { immediate: true })
</script>

<style scoped>
.article-detail {
  max-width: 800px;
  margin: 0 auto;
}

.article-card,
.comment-card {
  border-radius: 12px;
  margin-bottom: 24px;
}

.title {
  font-size: 1.75rem;
  margin-bottom: 16px;
  color: #1a1a1a;
}

.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.meta .author {
  color: #e94f6a;
  font-weight: 500;
}

.meta .time {
  color: #999;
  font-size: 0.9rem;
}

.stats-bar {
  display: flex;
  gap: 24px;
  padding: 12px 0;
  margin-bottom: 16px;
  color: #606266;
  font-size: 0.9rem;
  border-bottom: 1px solid #f0f0f0;
}

.stats-bar .stat-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.stats-bar .stat-item strong {
  color: #303133;
}

.cover {
  margin-bottom: 20px;
  border-radius: 8px;
  overflow: hidden;
}

.cover img {
  width: 100%;
  max-height: 400px;
  object-fit: cover;
}

.content {
  line-height: 1.8;
  color: #333;
  margin-bottom: 24px;
}

.actions {
  display: flex;
  gap: 12px;
}

.comment-count {
  color: #909399;
  font-weight: normal;
  margin-left: 4px;
}

.comment-form {
  margin-bottom: 24px;
}

.form-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
}

.submit-btn {
  margin-top: 0;
}

.comment-item {
  padding: 16px 0;
  border-bottom: 1px solid #f0f0f0;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-main .user {
  color: #e94f6a;
  font-weight: 500;
  margin-right: 8px;
}

.comment-main .time {
  color: #999;
  font-size: 0.85rem;
}

.comment-main .text {
  margin: 8px 0;
  color: #333;
  line-height: 1.5;
}

.comment-actions {
  margin-top: 4px;
}

.replies {
  margin-left: 32px;
  margin-top: 12px;
  padding-left: 12px;
  border-left: 2px solid #f0f0f0;
}

.reply-item {
  padding: 8px 0;
  font-size: 0.9rem;
}

.reply-item .user {
  color: #e94f6a;
}

.reply-item .time {
  color: #999;
  margin-left: 8px;
}

.reply-item .text {
  margin: 4px 0;
  color: #555;
}
</style>
