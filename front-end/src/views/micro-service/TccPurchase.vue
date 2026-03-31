<template>
  <div class="tcc-purchase">
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <div class="title-section">
            <el-icon :size="24" color="#E6A23C"><ShoppingBag /></el-icon>
            <span class="title">TCC 模式购买测试</span>
            <el-tag type="warning" effect="dark" size="small">分布式事务</el-tag>
          </div>
        </div>
      </template>

      <el-row :gutter="20">
        <!-- 左侧：TCC 购买表单 -->
        <el-col :xs="24" :sm="24" :md="14" :lg="14">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><CreditCard /></el-icon>
              TCC 购买商品
            </h3>
            <el-alert
              title="TCC 模式说明"
              description="使用 Seata TCC 模式进行分布式事务：冻结余额 → 创建订单 → 确认/取消"
              type="info"
              :closable="false"
              show-icon
              style="margin-bottom: 20px;"
            />
            <el-form :model="purchaseForm" :rules="rules" ref="formRef" label-width="80px" size="default">
              <el-form-item label="用户 ID" prop="userId">
                <el-input-number v-model="purchaseForm.userId" :min="1" :precision="0" style="width: 100%;" placeholder="请输入用户 ID" />
              </el-form-item>
              <el-form-item label="商品名称" prop="productName">
                <el-input v-model="purchaseForm.productName" placeholder="请输入商品名称" clearable />
              </el-form-item>
              <el-form-item label="购买金额" prop="amount">
                <el-input-number v-model="purchaseForm.amount" :min="0" :precision="2" :step="0.01" style="width: 100%;" placeholder="请输入购买金额" />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleTccPurchase" :loading="loading" icon="ShoppingBag">
                  TCC 购买
                </el-button>
                <el-button @click="resetForm" icon="RefreshLeft">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </el-col>

        <!-- 右侧：购买结果展示 -->
        <el-col :xs="24" :sm="24" :md="10" :lg="10">
          <div class="section-container">
            <h3 class="section-title">
              <el-icon><InfoFilled /></el-icon>
              购买结果
            </h3>

            <!-- 购买结果展示 -->
            <transition name="slide-fade">
              <div v-if="purchaseResult" class="purchase-result">
                <el-divider content-position="left">购买详情</el-divider>
                <el-descriptions :column="1" border size="small">
                  <el-descriptions-item label="订单 ID">
                    <el-tag type="primary" effect="plain">{{ purchaseResult.id }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="用户 ID">
                    <el-tag type="success" effect="plain">{{ purchaseResult.userId }}</el-tag>
                  </el-descriptions-item>
                  <el-descriptions-item label="商品名称">
                    {{ purchaseResult.productName }}
                  </el-descriptions-item>
                  <el-descriptions-item label="购买金额">
                    <span style="color: #f56c6c; font-weight: bold; font-size: 16px;">¥{{ purchaseResult.amount }}</span>
                  </el-descriptions-item>
                  <el-descriptions-item label="订单状态">
                    <el-tag :type="getStatusType(purchaseResult.status)" effect="dark" size="small">
                      {{ getStatusText(purchaseResult.status) }}
                    </el-tag>
                  </el-descriptions-item>
                </el-descriptions>

                <el-divider content-position="left">TCC 流程说明</el-divider>
                <el-timeline>
                  <el-timeline-item timestamp="Try 阶段" placement="top">
                    <el-card>
                      <p>1. 冻结用户余额</p>
                      <p>2. 预创建订单</p>
                    </el-card>
                  </el-timeline-item>
                  <el-timeline-item timestamp="Confirm 阶段" placement="top">
                    <el-card>
                      <p>1. 扣减冻结余额</p>
                      <p>2. 确认订单状态</p>
                    </el-card>
                  </el-timeline-item>
                  <el-timeline-item timestamp="Cancel 阶段" placement="top">
                    <el-card>
                      <p>1. 释放冻结余额</p>
                      <p>2. 删除预创建订单</p>
                    </el-card>
                  </el-timeline-item>
                </el-timeline>
              </div>
            </transition>

            <!-- 空状态 -->
            <div v-if="!purchaseResult" class="empty-state">
              <el-empty description="暂无购买记录" :image-size="80">
                <template #image>
                  <el-icon :size="80" color="#C0C4CC"><ShoppingBag /></el-icon>
                </template>
              </el-empty>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ShoppingBag, CreditCard, InfoFilled } from '@element-plus/icons-vue'
import { tccPurchase } from '@/api/micro-order'

// 表单数据
const purchaseForm = reactive({
  userId: null,
  productName: '',
  amount: null
})

// 表单验证规则
const rules = {
  userId: [
    { required: true, message: '请输入用户 ID', trigger: 'blur' },
    { type: 'number', min: 1, message: '用户 ID 必须大于 0', trigger: 'blur' }
  ],
  productName: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    { min: 1, max: 100, message: '商品名称长度在 1 到 100 个字符', trigger: 'blur' }
  ],
  amount: [
    { required: true, message: '请输入购买金额', trigger: 'blur' },
    { type: 'number', min: 0.01, message: '购买金额必须大于 0', trigger: 'blur' }
  ]
}

// 表单引用
const formRef = ref(null)

// 加载状态
const loading = ref(false)

// 购买结果
const purchaseResult = ref(null)

// 订单状态映射
const getStatusType = (status) => {
  const statusMap = {
    0: 'warning', // 待支付
    1: 'success', // 已支付
    2: 'info',    // 已发货
    3: 'primary', // 已完成
    4: 'danger'   // 已取消
  }
  return statusMap[status] || 'info'
}

const getStatusText = (status) => {
  const statusMap = {
    0: '待支付',
    1: '已支付',
    2: '已发货',
    3: '已完成',
    4: '已取消'
  }
  return statusMap[status] || '未知状态'
}

// TCC 购买处理
const handleTccPurchase = async () => {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
  } catch (error) {
    return
  }

  loading.value = true

  try {
    const response = await tccPurchase({
      userId: purchaseForm.userId,
      productName: purchaseForm.productName,
      amount: purchaseForm.amount
    })

    if (response.code === 200) {
      purchaseResult.value = response.data
      ElMessage.success('TCC 购买成功！')
    } else {
      ElMessage.error(response.message || 'TCC 购买失败')
    }
  } catch (error) {
    console.error('TCC 购买失败:', error)
    ElMessage.error(error.message || 'TCC 购买失败，请检查输入或服务状态')
  } finally {
    loading.value = false
  }
}

// 重置表单
const resetForm = () => {
  formRef.value?.resetFields()
  purchaseResult.value = null
}
</script>

<style scoped>
.tcc-purchase {
  padding: 20px;
}

.box-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-section {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.section-container {
  padding: 20px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  background-color: #fafafa;
}

.section-title {
  margin: 0 0 20px 0;
  font-size: 16px;
  font-weight: bold;
  display: flex;
  align-items: center;
  gap: 8px;
}

.purchase-result {
  margin-top: 20px;
}

.empty-state {
  text-align: center;
  padding: 40px 20px;
}

/* 动画效果 */
.slide-fade-enter-active {
  transition: all 0.3s ease;
}

.slide-fade-leave-active {
  transition: all 0.3s cubic-bezier(1, 0.5, 0.8, 1);
}

.slide-fade-enter-from,
.slide-fade-leave-to {
  transform: translateX(20px);
  opacity: 0;
}
</style>
