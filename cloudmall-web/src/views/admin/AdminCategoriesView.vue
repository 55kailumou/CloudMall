<template>
  <section class="admin-page" aria-labelledby="admin-categories-heading">
    <!-- 顶部玻璃标题栏 -->
    <header class="glass-header-bar page-header">
      <div class="header-main">
        <div class="header-title-row">
          <h1 id="admin-categories-heading" class="page-title">商品分类管理</h1>
          <span class="glass-pill count-pill">共 {{ categories.length }} 个分类</span>
          <span class="glass-pill stat-pill stat-pill--ok">启用 {{ enabledCount }}</span>
          <span v-if="disabledCount > 0" class="glass-pill stat-pill stat-pill--off">
            停用 {{ disabledCount }}
          </span>
        </div>
        <p class="page-subtitle">
          维护商城前台与后台的商品类目层级、展示排序权重及启停状态
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="fetchCategories">
          刷新
        </el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">
          新增分类
        </el-button>
      </div>
    </header>

    <!-- 分类数据表格 -->
    <div class="glass-panel table-panel">
      <div class="table-scroll" tabindex="0" role="region" aria-label="商品分类列表表格">
        <el-table
          v-loading="loading"
          :data="categories"
          row-key="id"
          style="width: 100%"
          empty-text="暂无商品分类，点击右上角新增分类"
        >
          <el-table-column prop="id" label="ID" width="88" align="center">
            <template #default="{ row }">
              <span class="mono-num">#{{ row.id }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="name" label="分类名称" min-width="180">
            <template #default="{ row }">
              <div class="category-name-cell">
                <span
                  class="level-dot"
                  :class="row.parentId === 0 ? 'level-dot--root' : 'level-dot--child'"
                  aria-hidden="true"
                />
                <span class="category-name">{{ row.name }}</span>
                <span v-if="row.parentId === 0" class="root-tag">顶级</span>
              </div>
            </template>
          </el-table-column>

          <el-table-column prop="parentId" label="父级 ID" min-width="170">
            <template #default="{ row }">
              <div class="parent-cell">
                <span class="mono-num parent-id">{{ row.parentId ?? 0 }}</span>
                <span class="parent-name">
                  {{ formatParentLabel(row.parentId) }}
                </span>
              </div>
            </template>
          </el-table-column>

          <el-table-column prop="sortOrder" label="排序权重" width="120" align="center">
            <template #default="{ row }">
              <span class="glass-pill sort-pill mono-num">{{ row.sortOrder ?? 0 }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="status" label="状态" width="180" align="center">
            <template #default="{ row }">
              <div class="status-cell">
                <el-tag
                  :type="row.status === 1 ? 'success' : 'info'"
                  effect="light"
                  round
                  size="small"
                >
                  {{ row.status === 1 ? '已启用' : '已停用' }}
                </el-tag>
                <el-switch
                  v-model="row.status"
                  :active-value="1"
                  :inactive-value="0"
                  :loading="Boolean(statusLoadingMap[row.id])"
                  :before-change="() => handleToggleStatus(row)"
                  :aria-label="`切换分类 ${row.name} 启停状态`"
                />
              </div>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="180" align="center" fixed="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-button
                  size="small"
                  type="primary"
                  plain
                  :icon="Edit"
                  :aria-label="`编辑分类 ${row.name}`"
                  @click="openEditDialog(row)"
                >
                  编辑
                </el-button>
                <el-button
                  size="small"
                  type="danger"
                  plain
                  :icon="Delete"
                  :loading="Boolean(deleteLoadingMap[row.id])"
                  :aria-label="`删除分类 ${row.name}`"
                  @click="handleDelete(row)"
                >
                  删除
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 新增/编辑分类玻璃弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? `编辑分类 · #${editingId}` : '新增商品分类'"
      width="480px"
      destroy-on-close
      :close-on-click-modal="false"
      @closed="resetForm"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        class="dialog-form"
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="分类名称" prop="name">
          <el-input
            v-model="form.name"
            placeholder="请输入分类名称，如：智能数码"
            maxlength="50"
            show-word-limit
            clearable
          />
        </el-form-item>

        <el-form-item label="父级分类 (parentId)" prop="parentId">
          <el-select
            v-model="form.parentId"
            placeholder="选择父级分类（默认顶级分类 0）"
            style="width: 100%"
          >
            <el-option label="顶级分类 (ID: 0)" :value="0" />
            <el-option
              v-for="cat in parentOptions"
              :key="cat.id"
              :label="`${cat.name} (ID: ${cat.id})`"
              :value="cat.id"
            />
          </el-select>
          <p class="field-hint">选择 0 表示创建为一级主分类；编辑时不可选自身作为父级。</p>
        </el-form-item>

        <el-form-item label="排序权重 (sortOrder)" prop="sortOrder">
          <el-input-number
            v-model="form.sortOrder"
            :min="0"
            :max="9999"
            :step="1"
            controls-position="right"
            style="width: 100%"
          />
          <p class="field-hint">非负整数，数值越小在前台分类栏展示越靠前。</p>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button native-type="button" @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认创建' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Plus, Refresh } from '@element-plus/icons-vue'
import {
  adminCreateCategory,
  adminDeleteCategory,
  adminListCategories,
  adminUpdateCategory,
  adminUpdateCategoryStatus
} from '@/api/product'

const loading = ref(false)
const categories = ref([])
const statusLoadingMap = reactive({})
const deleteLoadingMap = reactive({})

const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  name: '',
  parentId: 0,
  sortOrder: 0
})

const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('分类名称不能为空白字符'))
        } else if (String(value).trim().length > 50) {
          callback(new Error('分类名称不能超过 50 个字符'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  parentId: [
    { required: true, message: '请选择父级分类', trigger: 'change' },
    {
      validator: (_, value, callback) => {
        if (value == null || Number(value) < 0) {
          callback(new Error('父级 ID 不能小于 0'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  sortOrder: [
    { required: true, message: '请输入排序权重', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value == null || Number(value) < 0) {
          callback(new Error('排序权重不能小于 0'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

const categoryMap = computed(() => {
  const map = new Map()
  for (const item of categories.value) {
    map.set(item.id, item)
  }
  return map
})

const parentOptions = computed(() =>
  categories.value.filter((item) => !isEdit.value || item.id !== editingId.value)
)

const enabledCount = computed(
  () => categories.value.filter((item) => item.status === 1).length
)

const disabledCount = computed(
  () => categories.value.filter((item) => item.status !== 1).length
)

const formatParentLabel = (parentId) => {
  if (!parentId || Number(parentId) === 0) return '顶级分类'
  const parent = categoryMap.value.get(parentId)
  return parent ? parent.name : `父分类 #${parentId}`
}

const fetchCategories = async () => {
  loading.value = true
  try {
    const res = await adminListCategories()
    categories.value = Array.isArray(res.data) ? res.data : []
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  isEdit.value = false
  editingId.value = null
  form.name = ''
  form.parentId = 0
  form.sortOrder = 0
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name ?? ''
  form.parentId = row.parentId ?? 0
  form.sortOrder = row.sortOrder ?? 0
  dialogVisible.value = true
}

const resetForm = () => {
  formRef.value?.clearValidate()
}

const handleSubmit = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  const payload = {
    name: form.name.trim(),
    parentId: Number(form.parentId ?? 0),
    sortOrder: Number(form.sortOrder ?? 0)
  }

  try {
    if (isEdit.value && editingId.value != null) {
      await adminUpdateCategory(editingId.value, payload)
      ElMessage.success('分类修改已保存')
    } else {
      await adminCreateCategory(payload)
      ElMessage.success('分类创建成功')
    }
    dialogVisible.value = false
    await fetchCategories()
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row) => {
  const nextStatus = row.status === 1 ? 0 : 1
  statusLoadingMap[row.id] = true
  try {
    await adminUpdateCategoryStatus(row.id, nextStatus)
    ElMessage.success(nextStatus === 1 ? `分类「${row.name}」已启用` : `分类「${row.name}」已停用`)
    return true
  } catch {
    return false
  } finally {
    statusLoadingMap[row.id] = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定删除分类「${row.name}」（ID: #${row.id}）吗？若其下存在子分类或商品，系统将拦截该删除操作。`,
      '删除分类确认',
      {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        confirmButtonClass: 'el-button--danger'
      }
    )
  } catch {
    return
  }

  deleteLoadingMap[row.id] = true
  try {
    await adminDeleteCategory(row.id)
    ElMessage.success(`分类「${row.name}」已删除`)
    await fetchCategories()
  } catch {
    // 后端存在子分类或关联商品时的清晰错误已由 request.js 拦截器统一提示
  } finally {
    deleteLoadingMap[row.id] = false
  }
}

onMounted(() => {
  fetchCategories()
})
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 18px 22px;
  border-radius: 18px;
}

.header-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.header-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: 1.375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
  letter-spacing: -0.01em;
}

.page-subtitle {
  margin: 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.count-pill {
  min-block-size: auto;
  padding: 4px 12px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-accent, #2563eb);
  pointer-events: none;
}

.stat-pill {
  min-block-size: auto;
  padding: 4px 10px;
  font-size: 0.78rem;
  font-weight: 600;
  pointer-events: none;
}

.stat-pill--ok {
  color: #059669;
}

.stat-pill--off {
  color: #64748b;
}

.table-panel {
  padding: 16px 20px 18px;
  border-radius: 20px;
}

.table-scroll {
  overflow-x: auto;
  border-radius: 14px;
}

.table-scroll:focus-visible {
  outline: 2px solid var(--glass-accent, #2563eb);
  outline-offset: 2px;
}

.mono-num {
  font-variant-numeric: tabular-nums;
}

.category-name-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.level-dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
  flex-shrink: 0;
}

.level-dot--root {
  background: var(--glass-accent, #2563eb);
  box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.14);
}

.level-dot--child {
  background: #06b6d4;
  box-shadow: 0 0 0 3px rgba(6, 182, 212, 0.14);
}

.category-name {
  font-weight: 600;
  color: var(--glass-text-primary, #0f172a);
}

.root-tag {
  font-size: 0.72rem;
  padding: 1px 7px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.1);
  color: #1d4ed8;
  font-weight: 600;
}

.parent-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.parent-id {
  padding: 2px 8px;
  border-radius: 6px;
  font-size: 0.78rem;
  font-weight: 600;
  background: rgba(15, 23, 42, 0.05);
  color: var(--glass-text-secondary, #475569);
}

.parent-name {
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.sort-pill {
  display: inline-flex;
  min-block-size: auto;
  min-width: 38px;
  padding: 2px 10px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-primary, #0f172a);
  pointer-events: none;
}

.status-cell {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.dialog-form {
  padding-top: 4px;
}

.field-hint {
  margin: 6px 0 0;
  font-size: 0.78rem;
  line-height: 1.4;
  color: var(--glass-text-secondary, #475569);
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
