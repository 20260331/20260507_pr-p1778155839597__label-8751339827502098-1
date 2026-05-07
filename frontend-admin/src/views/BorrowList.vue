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
        <el-button v-if="isAdmin" type="primary" :icon="Plus" @click="openBorrow">借阅登记</el-button>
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
    <el-dialog v-model="borrowVisible" title="借阅登记" width="460px" @close="borrowFormRef?.resetFields()">
      <el-form ref="borrowFormRef" :model="borrowForm" :rules="borrowRules" label-width="80px">
        <el-form-item label="用户" prop="userId">
          <el-select v-model="borrowForm.userId" placeholder="选择用户" filterable style="width: 100%;">
            <el-option v-for="u in userOptions" :key="u.id" :label="u.nickname || u.username" :value="u.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="图书" prop="bookId">
          <el-select v-model="borrowForm.bookId" placeholder="选择图书" filterable style="width: 100%;">
            <el-option v-for="b in bookOptions" :key="b.id" :label="`${b.title} (可借${b.availableStock})`" :value="b.id" :disabled="!b.availableStock" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="selectedBookOutOfStock" label="">
          <el-button type="warning" @click="handleReserveFromDialog">库存不足，预约排队</el-button>
        </el-form-item>
        <el-form-item label="借阅天数" prop="days">
          <el-input-number v-model="borrowForm.days" :min="1" :max="365" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="borrowVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submitBorrow">确定</el-button>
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
import { reserveBook } from '@/api/reservation'
import { useUserStore } from '@/store/user'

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

const selectedBookOutOfStock = computed(() => {
  if (!borrowForm.bookId) return false
  const book = bookOptions.value.find(b => b.id === borrowForm.bookId)
  return book && book.availableStock <= 0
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
  borrowForm.userId = null; borrowForm.bookId = null; borrowForm.days = 30
  borrowVisible.value = true
  nextTick(() => borrowFormRef.value?.clearValidate())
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

async function handleReserveFromDialog() {
  if (!borrowForm.userId || !borrowForm.bookId) {
    ElMessage.warning('请先选择用户和图书')
    return
  }
  submitLoading.value = true
  try {
    await reserveBook({ bookId: borrowForm.bookId, userId: borrowForm.userId })
    ElMessage.success('预约排队成功，有货时将按顺序通知')
    borrowVisible.value = false
  } catch {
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
