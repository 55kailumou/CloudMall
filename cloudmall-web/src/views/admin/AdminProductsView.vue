<template>
  <section class="admin-page" aria-labelledby="admin-products-heading">
    <!-- 顶部玻璃标题栏 -->
    <header class="glass-panel page-header">
      <div class="header-leading">
        <div class="glass-icon-box page-icon-box page-icon-box--products" aria-hidden="true">
          <el-icon :size="20"><Goods /></el-icon>
        </div>
        <div class="header-main">
          <div class="header-title-row">
            <h1 id="admin-products-heading" class="page-title">商品管理</h1>
            <span class="glass-pill count-pill">共 {{ total }} 件商品</span>
            <span class="glass-pill feign-header-pill">
              <el-icon aria-hidden="true"><Connection /></el-icon>
              <span>创建人 Feign 跨服务回填</span>
            </span>
          </div>
          <p class="page-subtitle">
            管理全平台商品档案、库存价格与上下架流转；创建人昵称由商品服务通过 OpenFeign 实时回填
          </p>
        </div>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="fetchProducts">
          刷新
        </el-button>
        <el-button
          type="primary"
          class="obsidian-cta-btn"
          :icon="Plus"
          @click="openCreateDialog"
        >
          新增商品
        </el-button>
      </div>
    </header>

    <!-- 顶部玻璃筛选条 -->
    <div role="search" class="glass-panel filter-panel" aria-label="商品筛选条件">
      <el-form :model="filters" class="filter-form" @submit.prevent="handleSearch">
        <div class="filter-grid">
          <el-form-item label="分类" class="filter-item">
            <el-select
              v-model="filters.categoryId"
              placeholder="全部分类"
              clearable
              class="filter-select"
            >
              <el-option label="全部分类" value="" />
              <el-option
                v-for="cat in categories"
                :key="cat.id"
                :label="cat.status === 0 ? `${cat.name} (已停用)` : cat.name"
                :value="cat.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="关键词" class="filter-item filter-item--grow">
            <el-input
              v-model="filters.keyword"
              placeholder="搜索商品名称 / 副标题"
              clearable
              :prefix-icon="SearchIcon"
              autocorrect="off"
              autocapitalize="none"
              spellcheck="false"
              @clear="handleSearch"
            />
          </el-form-item>

          <el-form-item label="状态" class="filter-item">
            <el-select
              v-model="filters.status"
              placeholder="全部状态"
              clearable
              class="filter-select filter-select--sm"
            >
              <el-option label="全部状态" value="" />
              <el-option label="已上架 (1)" :value="1" />
              <el-option label="已下架 (0)" :value="0" />
            </el-select>
          </el-form-item>

          <el-form-item label="排序" class="filter-item">
            <el-select v-model="filters.sort" class="filter-select">
              <el-option label="默认排序" value="default" />
              <el-option label="销量从高到低" value="sales" />
              <el-option label="价格从低到高" value="price_asc" />
              <el-option label="价格从高到低" value="price_desc" />
            </el-select>
          </el-form-item>

          <div class="filter-buttons">
            <el-button type="primary" native-type="submit" :icon="SearchIcon">
              查询
            </el-button>
            <el-button native-type="button" :icon="Refresh" @click="handleReset">
              重置
            </el-button>
          </div>
        </div>
      </el-form>
    </div>

    <!-- 商品数据表格 -->
    <div class="glass-panel table-panel">
      <div class="table-scroll" tabindex="0" role="region" aria-label="商品管理表格">
        <el-table
          v-loading="loading"
          :data="tableData"
          row-key="id"
          style="width: 100%"
          empty-text="暂无符合条件的商品"
        >
          <el-table-column label="商品信息" min-width="250">
            <template #default="{ row }">
              <div class="product-cell">
                <div class="thumb-box">
                  <el-image
                    v-if="row.imageUrl"
                    :src="row.imageUrl"
                    :alt="row.name || '商品缩略图'"
                    fit="cover"
                    class="product-thumb"
                    lazy
                  >
                    <template #placeholder>
                      <div class="thumb-fallback" aria-hidden="true">
                        <el-icon><Picture /></el-icon>
                      </div>
                    </template>
                    <template #error>
                      <div class="thumb-fallback thumb-fallback--broken" title="图片加载失败">
                        <el-icon aria-hidden="true"><Picture /></el-icon>
                        <span>无图</span>
                      </div>
                    </template>
                  </el-image>
                  <div v-else class="thumb-fallback" aria-label="暂无商品图">
                    <el-icon aria-hidden="true"><Picture /></el-icon>
                    <span>无图</span>
                  </div>
                </div>

                <div class="product-meta">
                  <div class="product-name-row">
                    <span class="product-id mono-num">#{{ row.id }}</span>
                    <span class="product-name" :title="row.name">{{ row.name }}</span>
                  </div>
                  <p class="product-subtitle" :title="row.subtitle || ''">
                    {{ row.subtitle || '暂无商品副标题' }}
                  </p>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column prop="categoryName" label="所属分类" width="96" class-name="category-col">
            <template #default="{ row }">
              <span class="glass-pill category-pill">
                {{ row.categoryName || `分类 #${row.categoryId ?? '-'}` }}
              </span>
            </template>
          </el-table-column>

          <el-table-column prop="price" label="价格" width="88" align="right" class-name="price-col">
            <template #default="{ row }">
              <span class="price-text mono-num">¥{{ formatPrice(row.price) }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="stock" label="库存" width="76" align="center" class-name="stock-col">
            <template #default="{ row }">
              <el-tag
                v-if="Number(row.stock) <= 0"
                type="danger"
                effect="plain"
                round
                class="stock-alert-tag"
              >
                <el-icon class="tag-icon" aria-hidden="true"><Warning /></el-icon>
                <span class="mono-num">0 · 售罄</span>
              </el-tag>
              <span
                v-else
                class="mono-num stock-value"
                :class="{ 'stock-value--low': Number(row.stock) < 10 }"
              >
                {{ row.stock }}
              </span>
            </template>
          </el-table-column>

          <el-table-column prop="sales" label="销量" width="64" align="center" class-name="sales-col">
            <template #default="{ row }">
              <span class="mono-num sales-value">{{ row.sales ?? 0 }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="creatorNickname" label="创建人 (Feign)" width="162" class-name="creator-col">
            <template #default="{ row }">
              <el-tooltip
                v-if="row.creatorNickname"
                content="由 cloudmall-product 经 OpenFeign 跨服务调用 cloudmall-user 实时回填"
                placement="top"
              >
                <div class="creator-chip creator-chip--ok">
                  <span class="feign-tag">Feign</span>
                  <span class="creator-name">{{ row.creatorNickname }}</span>
                </div>
              </el-tooltip>
              <el-tooltip
                v-else
                content="未获取到创建人昵称（用户服务可能暂不可用，已触发降级兜底）"
                placement="top"
              >
                <div class="creator-chip creator-chip--fallback">
                  <el-icon aria-hidden="true"><Warning /></el-icon>
                  <span>未知/服务降级</span>
                </div>
              </el-tooltip>
            </template>
          </el-table-column>

          <el-table-column prop="status" label="上下架状态" width="115" align="center">
            <template #default="{ row }">
              <div class="status-switch-wrap">
                <el-switch
                  v-model="row.status"
                  :active-value="1"
                  :inactive-value="0"
                  :loading="Boolean(statusLoadingMap[row.id])"
                  :before-change="() => handleToggleStatus(row)"
                  :aria-label="`切换商品 ${row.name} 上下架状态`"
                />
                <span
                  class="status-label"
                  :class="row.status === 1 ? 'status-label--on' : 'status-label--off'"
                >
                  {{ row.status === 1 ? '上架' : '下架' }}
                </span>
              </div>
            </template>
          </el-table-column>

          <el-table-column label="操作" width="148" align="center" fixed="right">
            <template #default="{ row }">
              <div class="row-actions">
                <el-button
                  size="small"
                  type="primary"
                  plain
                  :icon="Edit"
                  :aria-label="`编辑商品 ${row.name}`"
                  @click="openEditDialog(row)"
                >
                  编辑
                </el-button>

                <el-tooltip
                  :disabled="row.status === 0"
                  content="请先下架后再删除"
                  placement="top"
                >
                  <span class="disabled-btn-wrap">
                    <el-button
                      size="small"
                      type="danger"
                      plain
                      :icon="Delete"
                      :disabled="row.status !== 0"
                      :loading="Boolean(deleteLoadingMap[row.id])"
                      :aria-label="`删除商品 ${row.name}`"
                      @click="handleDelete(row)"
                    >
                      删除
                    </el-button>
                  </span>
                </el-tooltip>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <footer class="table-footer">
        <span class="footer-summary">
          第 {{ pagination.pageNum }} 页 · 当前展示 {{ tableData.length }} / 共 {{ total }} 件商品
        </span>
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="fetchProducts"
        />
      </footer>
    </div>

    <!-- 新增 / 编辑商品玻璃弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? `编辑商品 · #${editingId}` : '新增商品'"
      width="620px"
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
        <div class="form-row-2">
          <el-form-item label="所属分类" prop="categoryId">
            <el-select
              v-model="form.categoryId"
              placeholder="请选择商品分类"
              style="width: 100%"
            >
              <el-option
                v-for="cat in categories"
                :key="cat.id"
                :label="cat.status === 0 ? `${cat.name} (已停用)` : cat.name"
                :value="cat.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="商品名称" prop="name">
            <el-input
              v-model="form.name"
              placeholder="请输入商品名称"
              maxlength="100"
              show-word-limit
              clearable
            />
          </el-form-item>
        </div>

        <el-form-item label="商品副标题" prop="subtitle">
          <el-input
            v-model="form.subtitle"
            placeholder="简明卖点或规格亮点（选填，最多 200 字）"
            maxlength="200"
            show-word-limit
            clearable
          />
        </el-form-item>

        <div class="form-row-2">
          <el-form-item label="商品价格 (元)" prop="price">
            <el-input-number
              v-model="form.price"
              :min="0.01"
              :max="9999999.99"
              :precision="2"
              :step="1"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>

          <el-form-item label="库存数量" prop="stock">
            <el-input-number
              v-model="form.stock"
              :min="0"
              :max="999999"
              :step="1"
              :precision="0"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </div>

        <el-form-item label="商品主图 URL" prop="imageUrl">
          <div class="image-url-row">
            <el-input
              v-model="form.imageUrl"
              placeholder="https://... 或站内图片地址（选填）"
              maxlength="255"
              clearable
              autocorrect="off"
              autocapitalize="none"
              spellcheck="false"
            />
            <div class="preview-thumb-box">
              <el-image
                v-if="form.imageUrl && form.imageUrl.trim()"
                :src="form.imageUrl.trim()"
                alt="主图预览"
                fit="cover"
                class="preview-thumb"
              >
                <template #error>
                  <div class="thumb-fallback thumb-fallback--broken">
                    <el-icon aria-hidden="true"><Picture /></el-icon>
                  </div>
                </template>
              </el-image>
              <div v-else class="thumb-fallback" aria-hidden="true">
                <el-icon><Picture /></el-icon>
              </div>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="商品详情描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            :rows="4"
            placeholder="请输入商品参数、包装清单或售后说明（选填）"
            resize="vertical"
          />
        </el-form-item>

        <p v-if="!isEdit" class="create-tip">
          提示：新建商品默认处于“已下架”状态，保存后请在列表中确认库存大于 0 并开启上架。
        </p>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Connection,
  Delete,
  Edit,
  Goods,
  Picture,
  Plus,
  Refresh,
  Search as SearchIcon,
  Warning
} from '@element-plus/icons-vue'
import {
  adminCreateProduct,
  adminDeleteProduct,
  adminListCategories,
  adminPageProducts,
  adminUpdateProduct,
  adminUpdateProductStatus
} from '@/api/product'

const loading = ref(false)
const categories = ref([])
const tableData = ref([])
const total = ref(0)
const statusLoadingMap = reactive({})
const deleteLoadingMap = reactive({})

const filters = reactive({
  categoryId: '',
  keyword: '',
  status: '',
  sort: 'default'
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref(null)

const form = reactive({
  categoryId: null,
  name: '',
  subtitle: '',
  price: 99.0,
  stock: 10,
  imageUrl: '',
  description: ''
})

const rules = {
  categoryId: [{ required: true, message: '请选择所属分类', trigger: 'change' }],
  name: [
    { required: true, message: '请输入商品名称', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('商品名称不能为空白字符'))
        } else if (String(value).trim().length > 100) {
          callback(new Error('商品名称不能超过 100 个字符'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  subtitle: [{ max: 200, message: '商品副标题不能超过 200 个字符', trigger: 'blur' }],
  price: [
    { required: true, message: '请输入商品价格', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value == null || Number(value) < 0.01) {
          callback(new Error('商品价格必须大于等于 0.01 元'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  stock: [
    { required: true, message: '请输入库存数量', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (value == null || Number(value) < 0 || !Number.isInteger(Number(value))) {
          callback(new Error('库存必须为大于等于 0 的整数'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  imageUrl: [{ max: 255, message: '商品主图 URL 不能超过 255 个字符', trigger: 'blur' }]
}

const formatPrice = (val) => {
  const num = Number(val)
  if (Number.isNaN(num)) return '0.00'
  return num.toFixed(2)
}

const buildQueryParams = () => {
  const params = {
    pageNum: pagination.pageNum,
    pageSize: pagination.pageSize,
    sort: filters.sort || 'default'
  }
  if (filters.categoryId !== '' && filters.categoryId !== null && filters.categoryId !== undefined) {
    params.categoryId = filters.categoryId
  }
  const kw = filters.keyword.trim()
  if (kw) params.keyword = kw
  if (filters.status !== '' && filters.status !== null && filters.status !== undefined) {
    params.status = filters.status
  }
  return params
}

const fetchCategories = async () => {
  try {
    const res = await adminListCategories()
    categories.value = Array.isArray(res.data) ? res.data : []
  } catch {
    categories.value = []
  }
}

const fetchProducts = async () => {
  loading.value = true
  try {
    const res = await adminPageProducts(buildQueryParams())
    const page = res.data || {}
    tableData.value = Array.isArray(page.records) ? page.records : []
    total.value = Number(page.total || 0)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  fetchProducts()
}

const handleReset = () => {
  filters.categoryId = ''
  filters.keyword = ''
  filters.status = ''
  filters.sort = 'default'
  pagination.pageNum = 1
  fetchProducts()
}

const handleSizeChange = () => {
  pagination.pageNum = 1
  fetchProducts()
}

const handleToggleStatus = async (row) => {
  const nextStatus = row.status === 1 ? 0 : 1
  statusLoadingMap[row.id] = true
  try {
    await adminUpdateProductStatus(row.id, nextStatus)
    row.statusDesc = nextStatus === 1 ? '上架' : '下架'
    ElMessage.success(nextStatus === 1 ? `商品「${row.name}」已上架` : `商品「${row.name}」已下架`)
    return true
  } catch {
    // 若库存为 0 上架被后端拦截，返回 false 自动保持原开关状态
    return false
  } finally {
    statusLoadingMap[row.id] = false
  }
}

const openCreateDialog = () => {
  isEdit.value = false
  editingId.value = null
  form.categoryId = categories.value[0]?.id ?? null
  form.name = ''
  form.subtitle = ''
  form.price = 99.0
  form.stock = 10
  form.imageUrl = ''
  form.description = ''
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  isEdit.value = true
  editingId.value = row.id
  form.categoryId = row.categoryId ?? null
  form.name = row.name ?? ''
  form.subtitle = row.subtitle ?? ''
  form.price = row.price != null ? Number(row.price) : 0.01
  form.stock = row.stock != null ? Number(row.stock) : 0
  form.imageUrl = row.imageUrl ?? ''
  form.description = row.description ?? ''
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
    categoryId: form.categoryId,
    name: form.name.trim(),
    subtitle: form.subtitle ? form.subtitle.trim() : '',
    price: Number(Number(form.price).toFixed(2)),
    stock: Number(form.stock),
    imageUrl: form.imageUrl ? form.imageUrl.trim() : '',
    description: form.description ?? ''
  }

  try {
    if (isEdit.value && editingId.value != null) {
      await adminUpdateProduct(editingId.value, payload)
      ElMessage.success('商品修改已保存')
    } else {
      await adminCreateProduct(payload)
      ElMessage.success('商品创建成功（默认下架状态）')
    }
    dialogVisible.value = false
    await fetchProducts()
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  if (row.status !== 0) {
    ElMessage.warning('请先下架后再删除')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确定永久删除已下架商品「${row.name}」（ID: #${row.id}）吗？此操作不可撤销。`,
      '删除商品确认',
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
    await adminDeleteProduct(row.id)
    ElMessage.success(`商品「${row.name}」已删除`)
    if (tableData.value.length === 1 && pagination.pageNum > 1) {
      pagination.pageNum -= 1
    }
    await fetchProducts()
  } finally {
    deleteLoadingMap[row.id] = false
  }
}

onMounted(async () => {
  await Promise.all([fetchCategories(), fetchProducts()])
})
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  padding: 20px 24px;
  border-radius: 24px;
}

.header-leading {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.header-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 0;
}

.header-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.glass-icon-box.page-icon-box {
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    0 4px 12px rgba(15, 23, 42, 0.05);
}

.glass-icon-box.page-icon-box--products {
  color: #111827;
}

.page-title {
  margin: 0;
  font-size: 1.4rem;
  font-weight: 700;
  color: var(--glass-text-primary, #111827);
  letter-spacing: -0.025em;
}

.page-subtitle {
  margin: 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.el-button.obsidian-cta-btn {
  background: var(--glass-accent-gradient, linear-gradient(180deg, #1F2937 0%, #111827 100%));
  border: 1px solid #111827;
  color: #FFFFFF;
  font-weight: 600;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.14),
    0 4px 12px rgba(15, 23, 42, 0.16);
}

.el-button.obsidian-cta-btn:hover,
.el-button.obsidian-cta-btn:focus-visible {
  background: #030712;
  border-color: #030712;
  color: #FFFFFF;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.16),
    0 6px 16px rgba(15, 23, 42, 0.22);
  transform: translateY(-1px);
}

.glass-pill.count-pill {
  min-block-size: auto;
  padding: 4px 12px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: #374151;
  background: rgba(15, 23, 42, 0.04);
  border-color: rgba(15, 23, 42, 0.09);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.85);
  pointer-events: none;
}

.glass-pill.feign-header-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  min-block-size: auto;
  padding: 4px 12px;
  font-size: 0.78rem;
  font-weight: 600;
  color: #1E40AF;
  background: rgba(29, 78, 216, 0.07);
  border-color: rgba(29, 78, 216, 0.18);
  pointer-events: none;
}

.filter-panel {
  padding: 20px 24px 8px;
  border-radius: 24px;
}

.filter-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px 14px;
}

.filter-item {
  margin-bottom: 12px;
}

.filter-item--grow {
  flex: 1 1 220px;
}

.filter-select {
  width: 160px;
}

.filter-select--sm {
  width: 140px;
}

.filter-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  margin-inline-start: auto;
}

.table-panel {
  padding: 18px 22px 20px;
  border-radius: 24px;
}

.table-scroll {
  overflow-x: auto;
  border-radius: 16px;
}

.table-scroll:focus-visible {
  outline: 2px solid var(--glass-accent-blue, #1D4ED8);
  outline-offset: 2px;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.thumb-box {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.05);
  background: #F8FAFC;
}

.product-thumb {
  width: 100%;
  height: 100%;
  display: block;
}

.thumb-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  font-size: 0.7rem;
  color: var(--glass-text-muted, #6B7280);
  background: #F3F4F6;
}

.thumb-fallback--broken {
  color: #9CA3AF;
}

.product-meta {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.product-name-row {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.product-id {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-text-muted, #6B7280);
  flex-shrink: 0;
}

.product-name {
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.product-subtitle {
  margin: 0;
  font-size: 0.8rem;
  color: var(--glass-text-secondary, #4B5563);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.glass-pill.category-pill {
  display: inline-block;
  min-block-size: auto;
  padding: 2px 8px;
  font-size: 0.76rem;
  font-weight: 500;
  color: #374151;
  background: rgba(15, 23, 42, 0.04);
  border-color: rgba(15, 23, 42, 0.09);
  max-width: 100%;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  pointer-events: none;
}

.table-scroll :deep(.category-col .cell),
.table-scroll :deep(.price-col .cell),
.table-scroll :deep(.sales-col .cell),
.table-scroll :deep(.creator-col .cell) {
  padding-inline: 8px;
}

.table-scroll :deep(.stock-col .cell) {
  padding-inline: 4px;
  overflow: visible;
}

.mono-num {
  font-variant-numeric: tabular-nums;
}

.price-text {
  font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
  font-weight: 700;
  font-size: 0.92rem;
  color: #111827;
}

.el-tag.stock-alert-tag {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 0 6px;
  font-size: 0.72rem;
  font-weight: 600;
  --el-tag-bg-color: rgba(185, 28, 28, 0.07);
  --el-tag-border-color: rgba(185, 28, 28, 0.18);
  --el-tag-text-color: #B91C1C;
  background: rgba(185, 28, 28, 0.07);
  border-color: rgba(185, 28, 28, 0.18);
  color: #B91C1C;
}

.tag-icon {
  vertical-align: middle;
}

.stock-value {
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
}

.stock-value--low {
  color: #B45309;
}

.sales-value {
  color: var(--glass-text-secondary, #4B5563);
  font-weight: 500;
}

.creator-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 9999px;
  font-size: 0.8rem;
  max-width: 100%;
}

.creator-chip--ok {
  background: rgba(29, 78, 216, 0.07);
  border: 1px solid rgba(29, 78, 216, 0.18);
  color: #1E40AF;
}

.feign-tag {
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  padding: 1px 6px;
  border-radius: 9999px;
  background: #1E40AF;
  color: #FFFFFF;
  flex-shrink: 0;
}

.creator-name {
  font-weight: 600;
  color: #1E40AF;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.creator-chip--fallback {
  background: rgba(180, 83, 9, 0.08);
  border: 1px solid rgba(180, 83, 9, 0.20);
  color: #92400E;
  font-weight: 600;
}

.status-switch-wrap {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.status-label {
  font-size: 0.8125rem;
  font-weight: 600;
  min-width: 28px;
  text-align: left;
}

.status-label--on {
  color: #047857;
}

.status-label--off {
  color: var(--glass-text-muted, #6B7280);
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.row-actions :deep(.el-button) {
  padding: 5px 8px;
}

.disabled-btn-wrap {
  display: inline-flex;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px solid rgba(15, 23, 42, 0.08);
}

.footer-summary {
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #4B5563);
}

.dialog-form {
  padding-top: 4px;
}

.form-row-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

@media (max-width: 640px) {
  .form-row-2 {
    grid-template-columns: 1fr;
  }
}

.image-url-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}

.preview-thumb-box {
  width: 46px;
  height: 46px;
  border-radius: 10px;
  overflow: hidden;
  flex-shrink: 0;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: #F8FAFC;
}

.preview-thumb {
  width: 100%;
  height: 100%;
  display: block;
}

.create-tip {
  margin: 4px 0 0;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 0.8rem;
  color: #1E40AF;
  background: rgba(29, 78, 216, 0.06);
  border: 1px solid rgba(29, 78, 216, 0.16);
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
