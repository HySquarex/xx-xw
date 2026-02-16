<template>
  <div class="home-page">
    <div class="search-bar">
      <el-input
        v-model="keyword"
        placeholder="搜索文章标题或内容"
        clearable
        class="search-input"
        @keyup.enter="doSearch"
      >
        <template #append>
          <el-button native-type="button" type="primary" :icon="Search" @click="doSearch">搜索</el-button>
        </template>
      </el-input>
      <el-input
        v-model="tagFilter"
        placeholder="按标签筛选"
        clearable
        class="tag-input"
        @keyup.enter="doSearchByTag"
      >
        <template #append>
          <el-button native-type="button" @click="doSearchByTag">按标签搜</el-button>
        </template>
      </el-input>
    </div>

    <div v-loading="loading" class="article-list">
      <template v-if="articles.length">
        <el-card
          v-for="(a, index) in articles"
          :key="String(a?.id ?? a?._id ?? index)"
          class="article-card"
          shadow="hover"
          @click.stop="goDetail(a)"
        >
          <div class="card-cover" v-if="a.coverImage">
            <img :src="a.coverImage" :alt="a.title" />
          </div>
          <div class="card-body">
            <h3 class="title" v-html="a.title"></h3>
            <p class="summary" v-html="a.summary || a.content?.slice(0, 120)"></p>
            <div class="meta">
              <span class="author">{{ a.authorName || '匿名' }}</span>
              <span class="time">{{ formatTime(a.publishTime) }}</span>
              <el-tag v-for="t in (a.tags || []).slice(0, 3)" :key="t" size="small" class="tag">{{ t }}</el-tag>
            </div>
            <div class="stats">
              <span><el-icon><View /></el-icon> {{ a.viewCount ?? 0 }}</span>
              <span><el-icon><ChatDotRound /></el-icon> {{ a.commentCount ?? 0 }}</span>
              <span><el-icon><Star /></el-icon> {{ a.likeCount ?? 0 }}</span>
            </div>
          </div>
        </el-card>
        <el-pagination
          v-if="total > pageSize"
          class="pagination"
          layout="prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="page + 1"
          @current-change="onPageChange"
        />
      </template>
      <el-empty v-else description="暂无文章，试试搜索或按标签筛选" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, View, ChatDotRound, Star } from '@element-plus/icons-vue'
import { searchArticles, searchByTag } from '@/api/article'
import { normalizeId } from '@/utils/idHelper'

const router = useRouter()
const keyword = ref('')
const tagFilter = ref('')
const articles = ref([])
const loading = ref(false)
const page = ref(0)
const pageSize = 10
const total = ref(0)

function formatTime(t) {
  if (!t) return ''
  const d = new Date(t)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)} 分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)} 小时前`
  return d.toLocaleDateString()
}

function doSearch() {
  tagFilter.value = ''
  page.value = 0
  fetchList()
}

function doSearchByTag() {
  if (tagFilter.value.trim()) {
    page.value = 0
    fetchListByTag()
  } else {
    page.value = 0
    fetchList()
  }
}

function fetchList() {
  loading.value = true
  const kw = keyword.value?.trim() ?? ''
  searchArticles(kw, page.value, pageSize)
    .then((res) => {
      articles.value = Array.isArray(res) ? res : []
      total.value = articles.value.length
    })
    .catch((e) => ElMessage.error(e.message || '搜索失败'))
    .finally(() => (loading.value = false))
}

function fetchListByTag() {
  const tag = tagFilter.value?.trim()
  if (!tag) return
  loading.value = true
  searchByTag(tag, page.value, pageSize)
    .then((res) => {
      articles.value = Array.isArray(res) ? res : []
      total.value = articles.value.length
    })
    .catch((e) => ElMessage.error(e.message || '按标签搜索失败'))
    .finally(() => (loading.value = false))
}

function onPageChange(p) {
  page.value = p - 1
  if (tagFilter.value.trim()) fetchListByTag()
  else fetchList()
}

function goDetail(article) {
  if (!article) return
  const id = article.id != null ? article.id : article._id
  const normalizedId = normalizeId(id)
  if (!normalizedId) return
  router.push({ name: 'ArticleDetail', params: { id: normalizedId } }).catch((e) => {
    console.error('跳转失败', e)
    ElMessage.error('无法打开文章')
  })
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
.home-page {
  padding: 0 8px;
}

.search-bar {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.search-input {
  flex: 1;
  min-width: 260px;
}

.tag-input {
  width: 220px;
}

.article-list {
  min-height: 200px;
}

.article-card {
  margin-bottom: 16px;
  cursor: pointer;
  border-radius: 12px;
}

.article-card:hover {
  transform: translateY(-2px);
  transition: transform 0.2s;
}

.card-cover {
  width: 100%;
  height: 180px;
  overflow: hidden;
  border-radius: 8px;
  margin: -4px -4px 12px -4px;
}

.card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.card-body .title {
  font-size: 1.125rem;
  margin-bottom: 8px;
  color: #1a1a1a;
}

.card-body .summary {
  color: #666;
  font-size: 0.9rem;
  line-height: 1.5;
  margin-bottom: 12px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.meta .author {
  color: #e94f6a;
  font-weight: 500;
}

.meta .time {
  color: #999;
  font-size: 0.85rem;
}

.meta .tag {
  margin-left: 4px;
}

.stats {
  display: flex;
  gap: 16px;
  color: #999;
  font-size: 0.85rem;
}

.stats span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

:deep(.highlight) {
  color: #e94f6a;
  font-style: normal;
  font-weight: 600;
  background-color: #fef3f0;
  padding: 0 4px;
}

.pagination {
  margin-top: 24px;
  justify-content: center;
}
</style>
