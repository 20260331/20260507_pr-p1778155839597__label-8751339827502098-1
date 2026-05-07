<template>
  <div class="dashboard">
    <h2 class="page-title">首页概览</h2>
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="8" :md="6" :lg="4" v-for="item in statItems" :key="item.key">
        <div class="stat-card">
          <div class="stat-icon" :style="{ background: item.gradient }">
            <el-icon :size="24"><component :is="item.icon" /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ stats[item.key] ?? '-' }}</div>
            <div class="stat-label">{{ item.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="content-card welcome-card">
      <div class="welcome-icon">👋</div>
      <div class="welcome-text">
        <h3>欢迎使用图书管理系统</h3>
        <p>通过左侧菜单可以管理图书、分类、借阅记录、用户信息和操作日志。</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Reading, User, Document, Collection, WarningFilled } from '@element-plus/icons-vue'
import { getStats } from '@/api/dashboard'

const stats = ref({})

const statItems = [
  { key: 'bookCount', label: '图书总数', icon: Reading, gradient: 'linear-gradient(135deg, #4F46E5, #6366F1)' },
  { key: 'userCount', label: '用户总数', icon: User, gradient: 'linear-gradient(135deg, #059669, #10B981)' },
  { key: 'borrowCount', label: '在借数量', icon: Document, gradient: 'linear-gradient(135deg, #D97706, #F59E0B)' },
  { key: 'overdueCount', label: '逾期数量', icon: WarningFilled, gradient: 'linear-gradient(135deg, #DC2626, #EF4444)' },
  { key: 'categoryCount', label: '分类数量', icon: Collection, gradient: 'linear-gradient(135deg, #2563EB, #3B82F6)' },
]

onMounted(async () => {
  try {
    const res = await getStats()
    stats.value = res.data
  } catch (e) {}
})
</script>

<style lang="scss" scoped>
.stat-row {
  margin-bottom: 24px;
}
.stat-card {
  margin-bottom: 20px;
}
.welcome-card {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 28px;
}
.welcome-icon {
  font-size: 36px;
  flex-shrink: 0;
}
.welcome-text {
  h3 {
    font-size: 17px;
    font-weight: 700;
    color: var(--text-primary);
    margin-bottom: 6px;
  }
  p {
    font-size: 14px;
    color: var(--text-secondary);
    line-height: 1.6;
  }
}

@media (max-width: 480px) {
  .welcome-card {
    flex-direction: column;
    text-align: center;
    padding: 20px;
  }
}
</style>
