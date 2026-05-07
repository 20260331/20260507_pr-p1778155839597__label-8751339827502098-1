<template>
  <div class="reservation-list">
    <h2 class="page-title">{{ isAdmin ? '预约管理' : '我的预约' }}</h2>
    <div class="content-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" :placeholder="isAdmin ? '搜索用户名/书名' : '搜索书名'" clearable style="width: 180px;" @keyup.enter="load" />
          <el-select v-model="status" placeholder="全部状态" clearable @change="load">
            <el-option label="排队中" value="PENDING" />
            <el-option label="已通知" value="NOTIFIED" />
            <el-option label="已取消" value="CANCELLED" />
            <el-option label="已完成" value="FULFILLED" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="displayList" stripe class="table-full-width">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column v-if="isAdmin" prop="username" label="预约人" width="100" show-overflow-tooltip />
        <el-table-column prop="bookTitle" label="图书" min-width="160" show-overflow-tooltip />
        <el-table-column prop="bookAuthor" label="作者" width="100" show-overflow-tooltip />
        <el-table-column prop="queuePosition" label="排队位置" width="90" align="center" />
        <el-table-column prop="createdAt" label="预约时间" width="160" />
        <el-table-column prop="notifiedAt" label="通知时间" width="160" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTagType(row.status)" size="small" effect="light">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING' || row.status === 'NOTIFIED'" type="danger" link size="small" @click="handleCancel(row)">取消</el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrapper">
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getReservations, cancelReservation } from '@/api/reservation'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const status = ref('')
const keyword = ref('')

const displayList = computed(() => {
  if (!keyword.value) return list.value
  const kw = keyword.value.toLowerCase()
  return list.value.filter(r =>
    (r.username && r.username.toLowerCase().includes(kw)) ||
    (r.bookTitle && r.bookTitle.toLowerCase().includes(kw))
  )
})

function getStatusTagType(s) {
  switch (s) {
    case 'PENDING': return 'warning'
    case 'NOTIFIED': return 'success'
    case 'CANCELLED': return 'info'
    case 'FULFILLED': return 'primary'
    default: return 'info'
  }
}

function getStatusText(s) {
  switch (s) {
    case 'PENDING': return '排队中'
    case 'NOTIFIED': return '已通知'
    case 'CANCELLED': return '已取消'
    case 'FULFILLED': return '已完成'
    default: return s
  }
}

async function load() {
  loading.value = true
  try {
    const res = await getReservations({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status: status.value || undefined
    })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } finally { loading.value = false }
}

function handleCancel(row) {
  ElMessageBox.confirm(`确定取消对《${row.bookTitle}》的预约？`, '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    await cancelReservation(row.id)
    ElMessage.success('取消成功')
    load()
  }).catch(() => {})
}

onMounted(() => load())
</script>
