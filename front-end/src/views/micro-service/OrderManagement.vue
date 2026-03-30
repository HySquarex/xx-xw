<template>
  <div class="order-management">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <div class="title-section">
            <el-icon :size="24" color="#67C23A"><ShoppingCart /></el-icon>
            <span class="title">订单服务管理</span>
            <el-tag type="success" effect="dark" size="small">运行中</el-tag>
          </div>
        </div>
      </template>

      <el-row :gutter="20">
        <!-- 左侧：创建订单 -->
        <el-col :xs="24" :sm="24" :md="14" :lg="14">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><Plus /></el-icon>
              创建订单
            </h3>
            <el-form :model="orderForm" :rules="rules" ref="formRef" label-width="80px" size="default">
              <el-form-item label="用户 ID" prop="userId">
                <el-input-number v-model="orderForm.userId" :min="1" :precision="0" style="width: 100%;" placeholder="请输入用户 ID" />
              </el-form-item>
              <el-form-item label="商品名称" prop="productName">
                <el-input v-model="orderForm.productName" placeholder="请输入商品名称" clearable />
              </el-form-item>
              <el-form-item label="订单金额" prop="amount">
                <el-input-number v-model="orderForm.amount" :min="0" :precision="2" :step="0.01" style="width: 100%;" placeholder="请输入订单金额" />
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="orderForm.remark" type="textarea" :rows="3" placeholder="选填备注信息" maxlength="200" show-word-limit />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleCreateOrder" :loading="loading" icon="CircleCheck">
                  创建订单
                </el-button>
                <el-button @click="resetForm" icon="RefreshLeft">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-col>

        <!-- 右侧：订单查询 -->
        <el-col :xs="24" :sm="24" :md="10" :lg="10">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><Search /></el-icon>
              订单查询
            </h3>
            <el-form :inline="true">
              <el-form-item label="订单 ID">
                <el-input v-model="queryId" placeholder="输入订单 ID" clearable style="width: 100%;" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleQueryOrder" :loading="queryLoading" icon="Search">
                  查询
                </el-button>
              </el-form-item>
            </el-form>

            <!-- 订单信息展示 -->
            <transition name="slide-fade">
              <div v-if="orderInfo" class="order-info">
                <el-divider content-position="left">订单详情</el-divider>
                <el-descriptions :column="1" border size="small">
                  <el-descriptions-item label="订单 ID">
                    <el-tag type="primary" effect="plain">{{ orderInfo.id }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="订单编号">
                    <el-tag type="info" effect="plain">{{ orderInfo.orderNo }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="用户 ID">
                    <el-tag type="success" effect="plain">{{ orderInfo.userId }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="商品名称">
                    {{ orderInfo.productName }}
                  </el-descriptions-item>
                  <el-descriptions-item label="订单金额">
                    <span style="color: #f56c6c; font-weight: bold; font-size: 16px;">¥{{ orderInfo.amount }}</span>
                  </el-descriptions-item>
                  <el-descriptions-item label="订单状态">
                    <el-tag :type="getStatusType(orderInfo.status)" effect="dark" size="small">
                      {{ getStatusText(orderInfo.status) }}
                    </el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="备注">
                    {{ orderInfo.remark || '-' }}
                  </el-descriptions-item>
                  <el-descriptions-item label="创建时间">
                    <span style="font-size: 12px;">{{ orderInfo.createTime || '-' }}</span>
                  </el-descriptions-item>
                  <el-descriptions-item label="更新时间">
                    <span style="font-size: 12px;">{{ orderInfo.updateTime || '-' }}</span>
                  </el-descriptions-item>
                </el-descriptions>
              </div>
            </transition>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { ShoppingCart, Plus, Search, CircleCheck, RefreshLeft } from '@element-plus/icons-vue'
import { createOrder, getOrderById } from '@/api/micro-order'

const formRef = ref(null)
const loading = ref(false)
const queryLoading = ref(false)
const queryId = ref('')
const orderInfo = ref(null)

const orderForm = reactive({
  userId: '',
  productName: '',
  amount: 0,
  remark: ''
})

const rules = {
  userId: [
    { required: true, message: '请输入用户 ID', trigger: 'blur' }
  ],
  productName: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  amount: [
    { required: true, message: '请输入订单金额', trigger: 'blur' }
  ]
}

// 订单状态映射
const statusMap = {
  0: { text: '待支付', type: 'warning' },
  1: { text: '已支付', type: 'success' },
  2: { text: '已发货', type: 'primary' },
  3: { text: '已完成', type: 'info' },
  4: { text: '已取消', type: 'danger' }
}

const getStatusType = (status) => statusMap[status]?.type || 'info'
const getStatusText = (status) => statusMap[status]?.text || '未知状态'

// 处理创建订单
const handleCreateOrder = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    
    loading.value = true
    try {
      const result = await createOrder(orderForm)
      ElMessage.success('订单创建成功')
      console.log('订单创建结果:', result)
      resetForm()
    } catch (error) {
      ElMessage.error(error.message || '创建失败')
    } finally {
      loading.value = false
    }
  })
}

// 重置表单
const resetForm = () => {
  if (!formRef.value) return
  formRef.value.resetFields()
  orderInfo.value = null
}

// 查询订单
const handleQueryOrder = async () => {
  if (!queryId.value) {
    ElMessage.warning('请输入订单 ID')
    return
  }
  
  queryLoading.value = true
  try {
    const result = await getOrderById(queryId.value)
    orderInfo.value = result
    ElMessage.success('查询成功')
  } catch (error) {
    ElMessage.error(error.message || '查询失败')
    orderInfo.value = null
  } finally {
    queryLoading.value = false
  }
}
</script>

<style scoped>
.order-management {
  width: 100%;
  height: 100%;
  padding: 0;
  margin: 0;
}

.box-card {
  width: 100%;
  min-height: calc(100vh - 140px);
  border-radius: 8px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.section-container {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 8px;
  height: 100%;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #67C23A;
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 2px solid #e4e7ed;
}

.order-info {
  margin-top: 24px;
  background: #fff;
  padding: 16px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

/* 过渡动画 */
.slide-fade-enter-active {
  transition: all 0.3s ease-out;
}

.slide-fade-leave-active {
  transition: all 0.3s cubic-bezier(1, 0.5, 0.8, 1);
}

.slide-fade-enter-from,
.slide-fade-leave-to {
  transform: translateX(20px);
  opacity: 0;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .section-container {
    margin-bottom: 16px;
  }
}
</style>
