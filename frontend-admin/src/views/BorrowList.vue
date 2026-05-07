<template>
  <div class="borrow-list">
    <h2 class="page-title">{{ isAdmin ? '借阅管理' : '我的借阅' }}</h2>
    <div class="content-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" :placeholder="isAdmin ? '搜索用户名/书名' : '搜索书名'" clearable style="width: 180px;" @keyup.enter="load" />
          <el-select v-model="status" placeholder="全部状态" clearable @change="load">
            <el-option label="在借" value="BORROWED" />
            <el-option label="已还" value="RETURNED" />
            <el-option label="逾期" value="OVERDUE" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
        <div class="toolbar-right">
          <el-button v-if="isAdmin" type="primary" :icon="Plus" @click="openBorrow">借阅登记</el-button>
          <el-button v-else type="primary" :icon="Plus" @click="openBorrow">预约/借阅图书</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="displayList" stripe class="table-full-width">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column v-if="isAdmin" prop="username" label="借阅人" width="100" show-overflow-tooltip />
        <el-table-column prop="bookTitle" label="图书" min-width="160" show-overflow-tooltip />
        <el-table-column prop="borrowDate" label="借阅日期" width="160" />
        <el-table-column prop="dueDate" label="应还日期" width="160">
          <template #default="{ row }">
            <span :style="row.overdue ? 'color: #F56C6C; font-weight: 600;' : ''">{{ row.dueDate }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="returnDate" label="实际归还" width="160" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.overdue" type="danger" size="small" effect="light">逾期</el-tag>
            <el-tag v-else :type="row.status === 'BORROWED' ? 'warning' : 'success'" size="small" effect="light">
              {{ row.status === 'BORROWED' ? '在借' : '已还' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="续借" width="70" align="center">
          <template #default="{ row }">
            <span v-if="row.status === 'BORROWED'">{{ row.renewCount || 0 }}/2</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isAdmin && status !== 'RETURNED'" label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'BORROWED'">
              <el-button type="primary" link size="small" :disabled="(row.renewCount || 0) >= 2" @click="handleRenew(row)">续借</el-button>
              <el-button type="success" link size="small" @click="handleReturn(row)">归还</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrapper">
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="load" />
      </div>
    </div>

    <!-- 借阅登记对话框 -->
    <el-dialog v-model="borrowVisible" :title="selectedBook?.availableStock > 0 ? '借阅登记' : '图书预约'" width="480px" @close="borrowFormRef?.resetFields()">
      <el-form ref="borrowFormRef" :model="borrowForm" :rules="borrowRules" label-width="80px">
        <el-form-item v-if="isAdmin" label="用户" prop="userId">
          <el-select v-model="borrowForm.userId" placeholder="选择用户" filterable style="width: 100%;" @change="onUserChange">
            <el-option v-for="u in userOptions" :key="u.id" :label="u.nickname || u.username" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="图书" prop="bookId">
          <el-select v-model="borrowForm.bookId" placeholder="选择图书" filterable style="width: 100%;" @change="onBookChange">
            <el-option v-for="b in bookOptions" :key="b.id" :label="`${b.title}${b.availableStock > 0 ? ' (可借' + b.availableStock + ')' : ' (无库存)'}`" :value="b.id" />
          </el-select>
        </el-form-item>
        <template v-if="borrowForm.bookId && selectedBook">
          <div v-if="selectedBook.availableStock > 0" style="margin-bottom: 12px;">
            <el-alert type="success" :closable="false" size="small">
              该图书当前有 {{ selectedBook.availableStock }} 本可借，可直接借阅。
            </el-alert>
          </div>
          <div v-else style="margin-bottom: 12px;">
            <el-alert type="warning" :closable="false" size="small">
              <div v-if="reservationStatus.userHasReservation">
                您已预约该书，当前排队位置：<strong>第 {{ reservationStatus.userQueuePosition }} 位</strong>
                <span v-if="reservationStatus.userReservationStatus === 'NOTIFIED'" style="color: #F56C6C; font-weight: 600;">（已通知，请尽快借阅！）</span>
              </div>
              <div v-else>
                该图书暂无库存，当前有 <strong>{{ reservationStatus.pendingCount }}</strong> 人在排队预约。
                <br />点击"预约"按钮加入排队，有书时将按顺序通知您。
              </div>
            </el-alert>
          </div>
        </template>
        <el-form-item v-if="selectedBook?.availableStock > 0" label="借阅天数" prop="days">
          <el-input-number v-model="borrowForm.days" :min="1" :max="365" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowVisible = false">取消</el-button>
        <el-button v-if="selectedBook?.availableStock > 0" type="primary" :loading="submitLoading" @click="submitBorrow">确定借阅</el-button>
        <el-button v-else-if="!reservationStatus.userHasReservation" type="warning" :loading="submitLoading" @click="submitReservation">加入预约排队</el-button>
        <el-button v-else type="info" disabled>已预约，等待通知</el-button>
      </template>
    </el-dialog>

    <!-- 续借对话框 -->
    <el-dialog v-model="renewVisible" title="续借" width="400px">
      <p style="margin-bottom: 16px;">为「{{ renewTarget.username }}」续借《{{ renewTarget.bookTitle }}》</p>
      <el-form label-width="80px">
        <el-form-item label="续借天数">
          <el-input-number v-model="renewDays" :min="1" :max="90" />
        </el-form-item>
        <el-form-item label="当前到期">
          <span>{{ renewTarget.dueDate }}</span>
        </el-form-item>
        <el-form-item label="已续借">
          <span>{{ renewTarget.renewCount || 0 }} / 2 次</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitRenew">确定续借</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getBorrows, borrowBook, returnBook, renewBook } from '@/api/borrow'
import { getUserOptions } from '@/api/user'
import { getBookOptions } from '@/api/book'
import { useUserStore } from '@/store/user'
import { createReservation, getBookReservationStatus } from '@/api/reservation'

const userStore = useUserStore()
const isAdmin = computed(() => userStore.isAdmin)

const loading = ref(false)
const submitLoading = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const status = ref('')
const keyword = ref('')
const borrowVisible = ref(false)
const renewVisible = ref(false)
const renewDays = ref(30)
const renewTarget = ref({})
const userOptions = ref([])
const bookOptions = ref([])
const borrowFormRef = ref(null)
const borrowForm = reactive({ userId: null, bookId: null, days: 30 })
const borrowRules = {
  userId: [{ required: true, message: '请选择用户', trigger: 'change' }],
  bookId: [{ required: true, message: '请选择图书', trigger: 'change' }]
}

const selectedBook = ref(null)
const reservationStatus = reactive({
  pendingCount: 0,
  userHasReservation: false,
  userQueuePosition: 0,
  userReservationStatus: ''
})

// 前端逾期筛选：status=OVERDUE 时只显示逾期记录
const displayList = computed(() => {
  if (status.value === 'OVERDUE') {
    return list.value.filter(r => r.overdue)
  }
  return list.value
})

async function load() {
  loading.value = true
  try {
    const queryStatus = status.value === 'OVERDUE' ? 'BORROWED' : (status.value || undefined)
    const res = await getBorrows({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status: queryStatus,
      keyword: keyword.value || undefined
    })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } finally { loading.value = false }
}

function openBorrow() {
  borrowForm.userId = isAdmin.value ? null : userStore.userInfo?.id
  borrowForm.bookId = null
  borrowForm.days = 30
  selectedBook.value = null
  reservationStatus.pendingCount = 0
  reservationStatus.userHasReservation = false
  reservationStatus.userQueuePosition = 0
  reservationStatus.userReservationStatus = ''
  borrowVisible.value = true
  nextTick(() => borrowFormRef.value?.clearValidate())
}

async function onUserChange() {
  if (borrowForm.bookId) {
    await loadReservationStatus()
  }
}

async function onBookChange(bookId) {
  selectedBook.value = bookOptions.value.find(b => b.id === bookId) || null
  await loadReservationStatus()
}

async function loadReservationStatus() {
  if (!borrowForm.bookId) return
  try {
    const res = await getBookReservationStatus(borrowForm.bookId)
    if (res.data) {
      reservationStatus.pendingCount = res.data.pendingCount || 0
      reservationStatus.userHasReservation = res.data.userHasReservation || false
      reservationStatus.userQueuePosition = res.data.userQueuePosition || 0
      reservationStatus.userReservationStatus = res.data.userReservationStatus || ''
    }
  } catch (e) {
    console.error('加载预约状态失败', e)
  }
}

async function loadOptions() {
  const [u, b] = await Promise.all([getUserOptions(), getBookOptions()])
  userOptions.value = u.data || []; bookOptions.value = b.data || []
}

async function submitBorrow() {
  try { await borrowFormRef.value?.validate() } catch { return }
  submitLoading.value = true
  try {
    await borrowBook(borrowForm); ElMessage.success('借阅成功')
    borrowVisible.value = false; load(); loadOptions()
  } finally { submitLoading.value = false }
}

async function submitReservation() {
  submitLoading.value = true
  try {
    const res = await createReservation({ bookId: borrowForm.bookId })
    const reservation = res.data
    ElMessage.success({
      message: `预约成功！您是第 ${reservation.queuePosition} 位预约者。请耐心等待，有书时我们会第一时间通知您。`,
      type: 'success',
      duration: 5000,
      showClose: true
    })
    borrowVisible.value = false
    await loadOptions()
  } catch (e) {
    if (e.response?.data?.message) {
      ElMessage.error({
        message: '预约失败：' + e.response.data.message,
        duration: 4000
      })
    } else {
      ElMessage.error('预约失败，请稍后重试')
    }
  } finally { submitLoading.value = false }
}

function handleReturn(row) {
  ElMessageBox.confirm(`确认为「${row.username}」归还《${row.bookTitle}》？`, '确认归还', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'info'
  }).then(async () => {
    await returnBook(row.id); ElMessage.success('归还成功'); load(); loadOptions()
  }).catch(() => {})
}

function handleRenew(row) {
  renewTarget.value = row
  renewDays.value = 30
  renewVisible.value = true
}

async function submitRenew() {
  submitLoading.value = true
  try {
    await renewBook(renewTarget.value.id, { extraDays: renewDays.value })
    ElMessage.success('续借成功')
    renewVisible.value = false
    load()
  } finally { submitLoading.value = false }
}

onMounted(() => { load(); if (isAdmin.value) loadOptions() })
</script>
