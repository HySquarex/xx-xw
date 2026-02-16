<template>
  <div class="article-edit">
    <el-card shadow="never">
      <template #header>
        <span>{{ isEdit ? '编辑文章' : '发表文章' }}</span>
      </template>
      <el-form :model="form" label-width="100px" class="form">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" placeholder="请输入标题" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="form.summary" type="textarea" :rows="2" placeholder="选填，用于列表展示" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="form.content" type="textarea" :rows="12" placeholder="请输入正文" />
        </el-form-item>
        <el-form-item label="封面图">
          <el-input v-model="form.coverImage" placeholder="封面图片 URL" />
        </el-form-item>
        <el-form-item label="标签">
          <el-select
            v-model="form.tags"
            multiple
            filterable
            allow-create
            placeholder="选择或输入标签，回车添加"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="form.category" placeholder="如：生活、技术、美食" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submit" :loading="submitting">
            {{ isEdit ? '保存' : '发表' }}
          </el-button>
          <el-button @click="router.push('/')">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { publishArticle, editArticle, getArticleById } from '@/api/article'
import { getIdFromRoute, isValidId, normalizeId } from '@/utils/idHelper'

const route = useRoute()
const router = useRouter()
const id = computed(() => getIdFromRoute(route))
const isEdit = computed(() => !!id.value)

const form = ref({
  title: '',
  summary: '',
  content: '',
  coverImage: '',
  tags: [],
  category: '',
  authorId: 1,
  authorName: '当前用户',
  status: 'PUBLISHED',
  allowComment: true,
  visibility: 'PUBLIC',
  sourceType: 'ORIGINAL',
})

const submitting = ref(false)

function submit() {
  if (!form.value.title?.trim()) {
    ElMessage.warning('请输入标题')
    return
  }
  if (!form.value.content?.trim()) {
    ElMessage.warning('请输入内容')
    return
  }
  submitting.value = true
  const api = isEdit.value ? editArticle : publishArticle
  const payload = { ...form.value }
  if (isEdit.value) payload.id = normalizeId(id.value)
  api(payload)
    .then(() => {
      ElMessage.success(isEdit.value ? '保存成功' : '发表成功')
      if (isEdit.value) router.push({ name: 'ArticleDetail', params: { id: normalizeId(id.value) } })
      else router.push('/')
    })
    .catch((e) => ElMessage.error(e.message || '操作失败'))
    .finally(() => (submitting.value = false))
}

function loadArticle() {
  if (!isValidId(id.value)) return
  getArticleById(id.value)
    .then((res) => {
      form.value = {
        ...form.value,
        id: res.id,
        title: res.title,
        summary: res.summary,
        content: res.content,
        coverImage: res.coverImage,
        tags: res.tags || [],
        category: res.category,
      }
    })
    .catch((e) => ElMessage.error(e.message || '加载失败'))
}

watch(id, (v) => { if (v) loadArticle() }, { immediate: true })
onMounted(() => {})
</script>

<style scoped>
.article-edit {
  max-width: 720px;
  margin: 0 auto;
}

.form {
  padding: 0 8px;
}
</style>
