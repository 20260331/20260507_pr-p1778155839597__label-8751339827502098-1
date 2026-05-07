<template>
  <div class="reservation-list">
    <h2 class="page-title">{{ isAdmin ? '预约管理' : '我的预约' }}</h2>
    <div class="content-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-select v-model="status" placeholder="全部状态" clearable @change="load">
            <el-option label="排队中" value="WAITING" />
            <el-option label="已通知" value="NOTIFIED" />
            <el-option label="已完成" value="FULFILLED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="list" stripe class="table-full-width">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column v-if="isAdmin" prop="username" label="预约人" width="100" show-overflow-tooltip />
        <el-table-column prop="bookTitle" label="图书" min-width="160" show-overflow-tooltip />
        <el-table-column label="排队位置" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.status === 'WAITING'" style="font-weight: 600;">第 {{ row.queuePosition }} 位</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="notifiedAt" label="通知时间" width="160">
          <template #default="{ row }">
            <span>{{ row.notifiedAt || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="预约时间" width="160" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'WAITING' || row.status === 'NOTIFIED'">
              <el-button type="danger" link size="small" @click="handleCancel(row)">取消预约</el-button>
            </template>
            <template v-if="isAdmin && row.status === 'NOTIFIED'">
              <el-button type="success" link size="small" @click="handleFulfill(row)">确认完成</el-button>
            </template>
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
import { getReservations, cancelReservation, fulfillReservation } from '@/api/reservation'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const status = ref('')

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

function statusTagType(s) {
  const map = { WAITING: 'warning', NOTIFIED: 'success', FULFILLED: 'info', CANCELLED: 'danger' }
  return map[s] || 'info'
}

function statusLabel(s) {
  const map = { WAITING: '排队中', NOTIFIED: '已通知', FULFILLED: '已完成', CANCELLED: '已取消' }
  return map[s] || s
}

function handleCancel(row) {
  ElMessageBox.confirm(`确定取消预约《${row.bookTitle}》？`, '确认取消', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
  }).then(async () => {
    await cancelReservation(row.id)
    ElMessage.success('取消预约成功')
    load()
  }).catch(() => {})
}

function handleFulfill(row) {
  ElMessageBox.confirm(`确认该用户已领取《${row.bookTitle}》？`, '确认完成', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'info'
  }).then(async () => {
    await fulfillReservation(row.id)
    ElMessage.success('预约已完成')
    load()
  }).catch(() => {})
}

onMounted(() => { load() })
</script>
