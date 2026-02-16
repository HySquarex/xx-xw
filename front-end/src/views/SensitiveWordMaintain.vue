<template>
  <div class="sensitive-maintain-page">
    <el-card class="toolbar-card" shadow="hover">
      <el-form :inline="true" class="toolbar">
        <el-form-item label="关键词">
          <el-input v-model="filters.keyword" placeholder="搜索敏感词" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="filters.type" placeholder="全部" clearable style="width: 120px">
            <el-option label="政治" value="POLITICAL" />
            <el-option label="暴力" value="VIOLENCE" />
            <el-option label="色情" value="SEXUAL" />
            <el-option label="广告" value="ADVERTISING" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filters.status" placeholder="全部" clearable style="width: 100px">
            <el-option label="启用" value="ENABLED" />
            <el-option label="禁用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadList">查询</el-button>
          <el-button @click="openAdd">新增</el-button>
          <el-button @click="openBatchImport">批量导入</el-button>
          <el-button type="warning" plain @click="reloadCache" :loading="reloadLoading">重载缓存</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="table-card" shadow="hover">
      <template #header>
        <span>敏感词列表</span>
        <span class="stats-tip">（统计：{{ statisticsText }}）</span>
      </template>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="word" label="敏感词" min-width="120" />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">{{ typeMap[row.type] || row.type }}</template>
        </el-table-column>
        <el-table-column prop="replacement" label="替换词" width="120" />
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ENABLED' ? 'success' : 'info'" size="small">
              {{ row.status === 'ENABLED' ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="级别" width="80">
          <template #default="{ row }">{{ levelMap[row.level] || row.level }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        class="pagination"
        layout="total, prev, pager, next"
        :total="total"
        :page-size="pageSize"
        :current-page="page + 1"
        @current-change="onPageChange"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="480px" destroy-on-close @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="敏感词" prop="word">
          <el-input v-model="form.word" placeholder="必填" />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-select v-model="form.type" placeholder="选填" clearable style="width: 100%">
            <el-option label="政治" value="POLITICAL" />
            <el-option label="暴力" value="VIOLENCE" />
            <el-option label="色情" value="SEXUAL" />
            <el-option label="广告" value="ADVERTISING" />
            <el-option label="其他" value="OTHER" />
          </el-select>
        </el-form-item>
        <el-form-item label="替换词" prop="replacement">
          <el-input v-model="form.replacement" placeholder="过滤时替换为该词，选填" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="启用" value="ENABLED" />
            <el-option label="禁用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="级别" prop="level">
          <el-select v-model="form.level" style="width: 100%">
            <el-option label="低" value="LOW" />
            <el-option label="中" value="MEDIUM" />
            <el-option label="高" value="HIGH" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="batchVisible" title="批量导入" width="560px" destroy-on-close>
      <p class="batch-desc">每行一条敏感词，或 JSON 数组（含 word、type、replacement 等字段）。</p>
      <el-input v-model="batchText" type="textarea" :rows="10" placeholder="每行一个敏感词，或粘贴 JSON 数组" />
      <template #footer>
        <el-button @click="batchVisible = false">取消</el-button>
        <el-button type="primary" @click="submitBatch" :loading="batchLoading">导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getSensitiveWordList,
  getSensitiveWordDetail,
  addSensitiveWord,
  updateSensitiveWord,
  deleteSensitiveWord,
  batchImportSensitiveWords,
  reloadCache as reloadCacheApi,
  getStatistics,
} from '@/api/sensitiveWord'

const typeMap = { POLITICAL: '政治', VIOLENCE: '暴力', SEXUAL: '色情', ADVERTISING: '广告', OTHER: '其他' }
const levelMap = { LOW: '低', MEDIUM: '中', HIGH: '高' }

const list = ref([])
const total = ref(0)
const page = ref(0)
const pageSize = ref(10)
const loading = ref(false)
const reloadLoading = ref(false)
const statistics = ref({})

const filters = ref({
  keyword: '',
  type: '',
  status: '',
})

const statisticsText = computed(() => {
  const s = statistics.value
  if (!s || typeof s !== 'object') return '-'
  const parts = []
  if (s.totalCount != null) parts.push(`共 ${s.totalCount} 条`)
  if (s.enabledCount != null) parts.push(`启用 ${s.enabledCount}`)
  return parts.length ? parts.join('，') : '-'
})

function loadList() {
  loading.value = true
  getSensitiveWordList({
    keyword: filters.value.keyword || undefined,
    type: filters.value.type || undefined,
    status: filters.value.status || undefined,
    page: page.value,
    size: pageSize.value,
  })
    .then((res) => {
      list.value = Array.isArray(res) ? res : []
      total.value = list.value.length
    })
    .catch((e) => ElMessage.error(e.message || '查询失败'))
    .finally(() => (loading.value = false))
}

function loadStatistics() {
  getStatistics()
    .then((res) => {
      statistics.value = res && typeof res === 'object' ? res : {}
    })
    .catch(() => {})
}

function onPageChange(p) {
  page.value = p - 1
  loadList()
}

function reloadCache() {
  reloadLoading.value = true
  reloadCacheApi()
    .then(() => {
      ElMessage.success('缓存已重载')
      loadStatistics()
    })
    .catch((e) => ElMessage.error(e.message || '重载失败'))
    .finally(() => (reloadLoading.value = false))
}

const dialogVisible = ref(false)
const dialogTitle = ref('新增敏感词')
const formRef = ref(null)
const submitLoading = ref(false)
const form = ref({
  id: null,
  word: '',
  type: 'OTHER',
  replacement: '',
  status: 'ENABLED',
  level: 'MEDIUM',
})
const rules = {
  word: [{ required: true, message: '请输入敏感词', trigger: 'blur' }],
}

function openAdd() {
  dialogTitle.value = '新增敏感词'
  form.value = { id: null, word: '', type: 'OTHER', replacement: '', status: 'ENABLED', level: 'MEDIUM' }
  dialogVisible.value = true
}

function openEdit(row) {
  dialogTitle.value = '编辑敏感词'
  getSensitiveWordDetail(row.id)
    .then((res) => {
      form.value = {
        id: res.id,
        word: res.word,
        type: res.type || 'OTHER',
        replacement: res.replacement || '',
        status: res.status || 'ENABLED',
        level: res.level || 'MEDIUM',
      }
      dialogVisible.value = true
    })
    .catch((e) => ElMessage.error(e.message || '获取详情失败'))
}

function resetForm() {
  form.value = { id: null, word: '', type: 'OTHER', replacement: '', status: 'ENABLED', level: 'MEDIUM' }
}

function submitForm() {
  formRef.value?.validate((valid) => {
    if (!valid) return
    submitLoading.value = true
    const api = form.value.id ? updateSensitiveWord : addSensitiveWord
    api(form.value)
      .then(() => {
        ElMessage.success(form.value.id ? '更新成功' : '添加成功')
        dialogVisible.value = false
        loadList()
        loadStatistics()
      })
      .catch((e) => ElMessage.error(e.message || '操作失败'))
      .finally(() => (submitLoading.value = false))
  })
}

function handleDelete(row) {
  ElMessageBox.confirm(`确定删除敏感词「${row.word}」？`, '提示', {
    type: 'warning',
  })
    .then(() => {
      return deleteSensitiveWord(row.id)
    })
    .then(() => {
      ElMessage.success('删除成功')
      loadList()
      loadStatistics()
    })
    .catch((e) => e !== 'cancel' && ElMessage.error(e?.message || '删除失败'))
}

const batchVisible = ref(false)
const batchText = ref('')
const batchLoading = ref(false)

function openBatchImport() {
  batchText.value = ''
  batchVisible.value = true
}

function submitBatch() {
  const raw = batchText.value?.trim()
  if (!raw) {
    ElMessage.warning('请输入要导入的内容')
    return
  }
  let words = []
  try {
    const first = raw.trim().charAt(0)
    if (first === '[') {
      words = JSON.parse(raw)
      if (!Array.isArray(words)) throw new Error('需为数组')
      words = words.map((w) => (typeof w === 'string' ? { word: w, status: 'ENABLED', type: 'OTHER', level: 'MEDIUM' } : { status: 'ENABLED', type: 'OTHER', level: 'MEDIUM', ...w }))
    } else {
      words = raw.split(/\n/).filter(Boolean).map((word) => ({ word: word.trim(), status: 'ENABLED', type: 'OTHER', level: 'MEDIUM' }))
    }
  } catch (e) {
    ElMessage.warning('格式错误：请使用每行一个敏感词，或 JSON 数组')
    return
  }
  if (!words.length) {
    ElMessage.warning('没有可导入的敏感词')
    return
  }
  batchLoading.value = true
  batchImportSensitiveWords(words)
    .then(() => {
      ElMessage.success(`导入成功，共 ${words.length} 条`)
      batchVisible.value = false
      loadList()
      loadStatistics()
    })
    .catch((e) => ElMessage.error(e.message || '导入失败'))
    .finally(() => (batchLoading.value = false))
}

onMounted(() => {
  loadList()
  loadStatistics()
})
</script>

<style scoped>
.sensitive-maintain-page {
  padding: 0 8px;
}

.toolbar-card {
  margin-bottom: 16px;
  border-radius: 12px;
}

.toolbar {
  margin-bottom: 0;
}

.table-card {
  border-radius: 12px;
}

.stats-tip {
  font-size: 0.85rem;
  color: #909399;
  margin-left: 8px;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.batch-desc {
  color: #606266;
  font-size: 0.9rem;
  margin-bottom: 12px;
}
</style>
