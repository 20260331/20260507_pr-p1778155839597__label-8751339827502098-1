<template>
  <div class="book-list">
    <h2 class="page-title">图书管理</h2>
    <div class="content-card">
      <div class="toolbar">
        <div class="toolbar-left">
          <el-input v-model="keyword" placeholder="书名/作者/ISBN" clearable style="width: 220px;" @clear="load">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="categoryId" placeholder="全部分类" clearable @change="load">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
        <el-button type="primary" :icon="Plus" @click="openEdit()">新增图书</el-button>
      </div>
      <el-table v-loading="loading" :data="list" stripe class="table-full-width">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="书名" min-width="140" show-overflow-tooltip />
        <el-table-column prop="author" label="作者" width="100" show-overflow-tooltip />
        <el-table-column prop="isbn" label="ISBN" width="140" show-overflow-tooltip />
        <el-table-column prop="categoryName" label="分类" width="100" />
        <el-table-column prop="totalStock" label="总库存" width="80" align="center" />
        <el-table-column prop="availableStock" label="可借" width="80" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.availableStock > 0 ? 'var(--success)' : 'var(--danger)', fontWeight: 600 }">
              {{ row.availableStock }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-wrapper">
        <el-pagination v-model:current-page="pageNum" v-model:page-size="pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="load" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑图书' : '新增图书'" width="540px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="书名" prop="title">
          <el-input v-model="form.title" placeholder="请输入书名" />
        </el-form-item>
        <el-form-item label="作者" prop="author">
          <el-input v-model="form.author" placeholder="请输入作者" />
        </el-form-item>
        <el-form-item label="ISBN" prop="isbn">
          <el-input v-model="form.isbn" placeholder="请输入ISBN" />
        </el-form-item>
        <el-form-item label="出版社" prop="publisher">
          <el-input v-model="form.publisher" placeholder="请输入出版社" />
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="请选择分类" clearable style="width: 100%;">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="总库存" prop="totalStock">
          <el-input-number v-model="form.totalStock" :min="0" />
        </el-form-item>
        <el-form-item label="简介" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入简介" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { getBooks, getBook, createBook, updateBook, deleteBook } from '@/api/book'
import { getCategories } from '@/api/category'

const loading = ref(false)
const submitLoading = ref(false)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')
const categoryId = ref(null)
const categories = ref([])
const dialogVisible = ref(false)
const editId = ref(null)
const formRef = ref(null)
const form = reactive({ title: '', author: '', isbn: '', publisher: '', categoryId: null, totalStock: 0, description: '' })
const rules = { title: [{ required: true, message: '请输入书名', trigger: 'blur' }] }

async function load() {
  loading.value = true
  try {
    const res = await getBooks({ pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value || undefined, categoryId: categoryId.value || undefined })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  const res = await getCategories()
  categories.value = res.data || []
}

function openEdit(row) {
  editId.value = row?.id ?? null
  if (row) {
    Object.assign(form, { title: row.title, author: row.author, isbn: row.isbn, publisher: row.publisher, categoryId: row.categoryId, totalStock: row.totalStock, description: row.description })
  } else {
    Object.assign(form, { title: '', author: '', isbn: '', publisher: '', categoryId: null, totalStock: 0, description: '' })
  }
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

async function submit() {
  try { await formRef.value?.validate() } catch { return }
  submitLoading.value = true
  try {
    if (editId.value) {
      await updateBook(editId.value, form)
      ElMessage.success('更新成功')
    } else {
      await createBook(form)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    load()
  } finally {
    submitLoading.value = false
  }
}

function handleDelete(row) {
  ElMessageBox.confirm(`确定删除《${row.title}》？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
    .then(async () => { await deleteBook(row.id); ElMessage.success('删除成功'); load() }).catch(() => {})
}

onMounted(() => { load(); loadCategories() })
</script>
