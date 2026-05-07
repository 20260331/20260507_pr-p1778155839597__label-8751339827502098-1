<template>
  <div class="category-list">
    <h2 class="page-title">分类管理</h2>
    <div class="content-card">
      <div class="toolbar">
        <div class="toolbar-left"></div>
        <el-button type="primary" :icon="Plus" @click="openEdit()">新增分类</el-button>
      </div>
      <el-table v-loading="loading" :data="list" stripe class="table-full-width">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="分类名称" min-width="120" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editId ? '编辑分类' : '新增分类'" width="460px" @close="formRef?.resetFields()">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="分类名称" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="描述" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" />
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
import { Plus } from '@element-plus/icons-vue'
import { getCategories, createCategory, updateCategory, deleteCategory } from '@/api/category'

const loading = ref(false)
const submitLoading = ref(false)
const list = ref([])
const dialogVisible = ref(false)
const editId = ref(null)
const formRef = ref(null)
const form = reactive({ name: '', description: '', sortOrder: 0 })
const rules = { name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }] }

async function load() {
  loading.value = true
  try { const res = await getCategories(); list.value = res.data || [] }
  finally { loading.value = false }
}

function openEdit(row) {
  editId.value = row?.id ?? null
  if (row) Object.assign(form, { name: row.name, description: row.description, sortOrder: row.sortOrder ?? 0 })
  else Object.assign(form, { name: '', description: '', sortOrder: 0 })
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

async function submit() {
  try { await formRef.value?.validate() } catch { return }
  submitLoading.value = true
  try {
    if (editId.value) { await updateCategory(editId.value, form); ElMessage.success('更新成功') }
    else { await createCategory(form); ElMessage.success('创建成功') }
    dialogVisible.value = false; load()
  } finally { submitLoading.value = false }
}

function handleDelete(row) {
  ElMessageBox.confirm(`确定删除分类「${row.name}」？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
    .then(async () => { await deleteCategory(row.id); ElMessage.success('删除成功'); load() }).catch(() => {})
}

onMounted(load)
</script>
