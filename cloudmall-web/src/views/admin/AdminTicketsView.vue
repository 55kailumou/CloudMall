<template>
  <section class="admin-page" aria-labelledby="admin-tickets-heading">
    <!-- 顶部玻璃标题栏 -->
    <header class="glass-panel page-header">
      <div class="header-leading">
        <div class="glass-icon-box page-icon-box page-icon-box--tickets" aria-hidden="true">
          <el-icon :size="20"><Service /></el-icon>
        </div>
        <div class="header-main">
          <div class="header-title-row">
            <h1 id="admin-tickets-heading" class="page-title">客服工单处理</h1>
            <span class="glass-pill count-pill">共 {{ total }} 条工单</span>
          </div>
          <p class="page-subtitle">
            遵循严格状态机流转（待处理 → 处理中 → 已解决 → 已关闭），支持受理、回复与归档操作
          </p>
        </div>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="fetchTickets">
          刷新工单
        </el-button>
      </div>
    </header>

    <!-- 顶部玻璃筛选条 -->
    <div role="search" class="glass-panel filter-panel" aria-label="工单筛选条件">
      <el-form :model="filters" class="filter-form" @submit.prevent="handleSearch">
        <div class="filter-grid">
          <el-form-item label="状态" class="filter-item">
            <el-select
              v-model="filters.status"
              placeholder="全部状态"
              clearable
              class="filter-select"
            >
              <el-option label="全部状态" value="" />
              <el-option label="0 · 待处理" :value="0" />
              <el-option label="1 · 处理中" :value="1" />
              <el-option label="2 · 已解决" :value="2" />
              <el-option label="3 · 已关闭" :value="3" />
            </el-select>
          </el-form-item>

          <el-form-item label="类型" class="filter-item">
            <el-select
              v-model="filters.type"
              placeholder="全部类型"
              clearable
              class="filter-select filter-select--sm"
            >
              <el-option label="全部类型" value="" />
              <el-option label="咨询" value="咨询" />
              <el-option label="退换货" value="退换货" />
              <el-option label="投诉" value="投诉" />
            </el-select>
          </el-form-item>

          <el-form-item label="关键词" class="filter-item filter-item--grow">
            <el-input
              v-model="filters.keyword"
              placeholder="搜索工单号 / 标题 / 关联订单号"
              clearable
              :prefix-icon="SearchIcon"
              autocorrect="off"
              autocapitalize="none"
              spellcheck="false"
              @clear="handleSearch"
            />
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

    <!-- 工单数据表格 -->
    <div class="glass-panel table-panel">
      <div class="table-scroll" tabindex="0" role="region" aria-label="客服工单列表表格">
        <el-table
          v-loading="loading"
          :data="tableData"
          row-key="id"
          style="width: 100%"
          empty-text="暂无符合条件的客服工单"
        >
          <el-table-column prop="ticketNo" label="工单号" width="122" class-name="ticket-no-col" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mono-num ticket-no">{{ row.ticketNo }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="username" label="提交人" width="68" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-primary">{{ row.username || `用户 #${row.userId}` }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="orderNo" label="关联订单号" width="144" class-name="order-col" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="mono-num order-no-text">{{ row.orderNo || '-' }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="type" label="类型" width="92" align="center" class-name="type-col">
            <template #default="{ row }">
              <span class="type-pill" :class="getTypeClass(row.type)">
                {{ row.type || '其他' }}
              </span>
            </template>
          </el-table-column>

          <el-table-column prop="title" label="标题" min-width="144" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="ticket-title">{{ row.title }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="statusDesc" label="状态" width="94" align="center">
            <template #default="{ row }">
              <el-tag
                :type="getStatusTagType(row.status)"
                effect="plain"
                round
                size="small"
                class="status-tag"
                :class="`status-tag--${Number(row.status)}`"
              >
                <el-icon class="tag-icon" aria-hidden="true">
                  <Clock v-if="row.status === 0" />
                  <ChatDotRound v-else-if="row.status === 1" />
                  <CircleCheck v-else-if="row.status === 2" />
                  <Lock v-else />
                </el-icon>
                <span>{{ row.statusDesc || getStatusFallbackDesc(row.status) }}</span>
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="handlerNickname" label="处理人" width="98" show-overflow-tooltip>
            <template #default="{ row }">
              <span :class="row.handlerNickname ? 'text-primary' : 'text-muted'">
                {{ row.handlerNickname || '待分配' }}
              </span>
            </template>
          </el-table-column>

          <el-table-column prop="createTime" label="创建时间" width="134" class-name="time-col">
            <template #default="{ row }">
              <span class="mono-num time-cell">{{ formatDateTime(row.createTime) }}</span>
            </template>
          </el-table-column>

          <el-table-column
            label="状态机操作"
            width="184"
            align="center"
            fixed="right"
            class-name="actions-col"
          >
            <template #default="{ row }">
              <div class="row-actions">
                <!-- 严格状态机：0待处理 -> 受理 -->
                <el-button
                  v-if="row.status === 0"
                  size="small"
                  type="primary"
                  :icon="Check"
                  :loading="Boolean(actionLoadingMap[row.id])"
                  :aria-label="`受理工单 ${row.ticketNo}`"
                  @click="handleAccept(row)"
                >
                  受理
                </el-button>

                <!-- 严格状态机：1处理中 -> 回复解决 -->
                <el-button
                  v-else-if="row.status === 1"
                  size="small"
                  type="success"
                  :icon="ChatDotRound"
                  :aria-label="`回复并解决工单 ${row.ticketNo}`"
                  @click="openResolveDialog(row)"
                >
                  回复解决
                </el-button>

                <!-- 严格状态机：2已解决 -> 归档关闭 -->
                <el-button
                  v-else-if="row.status === 2"
                  size="small"
                  type="warning"
                  plain
                  :icon="CircleClose"
                  :loading="Boolean(actionLoadingMap[row.id])"
                  :aria-label="`归档关闭工单 ${row.ticketNo}`"
                  @click="handleCloseTicket(row)"
                >
                  归档关闭
                </el-button>

                <!-- 任意状态均可查看详情 -->
                <el-button
                  size="small"
                  plain
                  :icon="View"
                  :aria-label="`查看工单 ${row.ticketNo} 详情`"
                  @click="openDetailDrawer(row)"
                >
                  详情
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <footer class="table-footer">
        <span class="footer-summary">
          第 {{ pagination.pageNum }} 页 · 当前展示 {{ tableData.length }} / 共 {{ total }} 条工单
        </span>
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="fetchTickets"
        />
      </footer>
    </div>

    <!-- 回复解决玻璃弹窗 (status === 1 -> 2) -->
    <el-dialog
      v-model="resolveDialogVisible"
      title="回复并解决工单"
      width="560px"
      destroy-on-close
      :close-on-click-modal="false"
      @closed="resetResolveForm"
    >
      <div v-if="resolvingTicket" class="resolve-summary glass-card">
        <div class="resolve-summary-top">
          <span class="mono-num ticket-no">{{ resolvingTicket.ticketNo }}</span>
          <span class="type-pill" :class="getTypeClass(resolvingTicket.type)">
            {{ resolvingTicket.type }}
          </span>
        </div>
        <h3 class="resolve-title">{{ resolvingTicket.title }}</h3>
        <p class="resolve-content">{{ resolvingTicket.content }}</p>
      </div>

      <el-form
        ref="resolveFormRef"
        :model="resolveForm"
        :rules="resolveRules"
        label-position="top"
        class="resolve-form"
        @submit.prevent="handleResolveSubmit"
      >
        <el-form-item label="客服处理回复内容" prop="replyContent">
          <el-input
            v-model="resolveForm.replyContent"
            type="textarea"
            :rows="5"
            maxlength="2000"
            show-word-limit
            placeholder="请输入清晰的处理结果、退款/换货进度或解决方案..."
            resize="vertical"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button native-type="button" @click="resolveDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="resolving" @click="handleResolveSubmit">
            提交回复并标记已解决
          </el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 工单详情玻璃抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="客服工单详情"
      size="540px"
      destroy-on-close
    >
      <div v-if="currentTicket" v-loading="detailLoading" class="drawer-body">
        <!-- 顶部工单标识与状态 -->
        <div class="glass-card detail-hero">
          <div class="detail-hero-top">
            <span class="mono-num detail-ticket-no">{{ currentTicket.ticketNo }}</span>
            <div class="detail-badges">
              <span class="type-pill" :class="getTypeClass(currentTicket.type)">
                {{ currentTicket.type }}
              </span>
              <el-tag
                :type="getStatusTagType(currentTicket.status)"
                effect="plain"
                round
                class="status-tag"
                :class="`status-tag--${Number(currentTicket.status)}`"
              >
                {{ currentTicket.statusDesc || getStatusFallbackDesc(currentTicket.status) }}
              </el-tag>
            </div>
          </div>
          <h2 class="detail-title">{{ currentTicket.title }}</h2>
        </div>

        <!-- 4 步状态机进度条 -->
        <div class="glass-card detail-section">
          <h3 class="section-heading">状态机流转进度</h3>
          <el-steps
            :active="getStepActive(currentTicket.status)"
            finish-status="success"
            align-center
            class="ticket-steps"
          >
            <el-step title="待处理" description="已提交" />
            <el-step title="处理中" description="已受理" />
            <el-step title="已解决" description="已回复" />
            <el-step title="已关闭" description="已归档" />
          </el-steps>
        </div>

        <!-- 基础信息 -->
        <div class="glass-card detail-section">
          <h3 class="section-heading">基础信息</h3>
          <dl class="meta-grid">
            <div class="meta-item">
              <dt>提交人</dt>
              <dd>{{ currentTicket.username || `用户 #${currentTicket.userId}` }}</dd>
            </div>
            <div class="meta-item">
              <dt>关联订单号</dt>
              <dd class="mono-num">{{ currentTicket.orderNo || '未关联订单' }}</dd>
            </div>
            <div class="meta-item">
              <dt>当前处理人</dt>
              <dd>{{ currentTicket.handlerNickname || '待管理员受理' }}</dd>
            </div>
            <div class="meta-item">
              <dt>创建时间</dt>
              <dd class="mono-num">{{ formatDateTime(currentTicket.createTime) }}</dd>
            </div>
            <div class="meta-item">
              <dt>最近更新</dt>
              <dd class="mono-num">{{ formatDateTime(currentTicket.updateTime) }}</dd>
            </div>
          </dl>
        </div>

        <!-- 完整问题描述 -->
        <div class="glass-card detail-section">
          <h3 class="section-heading">完整问题描述</h3>
          <div class="content-box">{{ currentTicket.content || '无问题描述内容' }}</div>
        </div>

        <!-- 客服回复内容 -->
        <div class="glass-card detail-section">
          <h3 class="section-heading">客服回复内容</h3>
          <div
            v-if="currentTicket.replyContent"
            class="content-box content-box--reply"
          >
            {{ currentTicket.replyContent }}
          </div>
          <p v-else class="empty-reply">
            暂未填写回复内容{{ currentTicket.status === 1 ? '，可点击下方「回复解决」提交回复。' : '。' }}
          </p>
        </div>

        <!-- 抽屉内快捷状态机操作 -->
        <div v-if="currentTicket.status !== 3" class="drawer-actions">
          <el-button
            v-if="currentTicket.status === 0"
            type="primary"
            :icon="Check"
            :loading="Boolean(actionLoadingMap[currentTicket.id])"
            @click="handleAccept(currentTicket)"
          >
            立即受理工单
          </el-button>
          <el-button
            v-else-if="currentTicket.status === 1"
            type="success"
            :icon="ChatDotRound"
            @click="openResolveDialog(currentTicket)"
          >
            回复并解决
          </el-button>
          <el-button
            v-else-if="currentTicket.status === 2"
            type="warning"
            plain
            :icon="CircleClose"
            :loading="Boolean(actionLoadingMap[currentTicket.id])"
            @click="handleCloseTicket(currentTicket)"
          >
            归档关闭工单
          </el-button>
        </div>
      </div>
    </el-drawer>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ChatDotRound,
  Check,
  CircleCheck,
  CircleClose,
  Clock,
  Lock,
  Refresh,
  Search as SearchIcon,
  Service,
  View
} from '@element-plus/icons-vue'
import {
  adminAcceptTicket,
  adminCloseTicket,
  adminPageTickets,
  adminResolveTicket,
  getTicketDetail
} from '@/api/user'

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const actionLoadingMap = reactive({})

const filters = reactive({
  status: '',
  type: '',
  keyword: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10
})

// 回复解决弹窗
const resolveDialogVisible = ref(false)
const resolvingTicket = ref(null)
const resolving = ref(false)
const resolveFormRef = ref(null)
const resolveForm = reactive({
  replyContent: ''
})

const resolveRules = {
  replyContent: [
    { required: true, message: '请输入回复内容', trigger: 'blur' },
    {
      validator: (_, value, callback) => {
        if (!value || !String(value).trim()) {
          callback(new Error('回复内容不能为空白字符'))
        } else if (String(value).trim().length > 2000) {
          callback(new Error('回复内容不能超过 2000 个字符'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

// 详情抽屉
const drawerVisible = ref(false)
const detailLoading = ref(false)
const currentTicket = ref(null)

const formatDateTime = (val) => {
  if (!val) return '-'
  return String(val).replace('T', ' ').slice(0, 19)
}

const getStatusTagType = (status) => {
  switch (Number(status)) {
    case 0:
      return 'warning'
    case 1:
      return 'primary'
    case 2:
      return 'success'
    case 3:
      return 'info'
    default:
      return 'info'
  }
}

const getStatusFallbackDesc = (status) => {
  switch (Number(status)) {
    case 0:
      return '待处理'
    case 1:
      return '处理中'
    case 2:
      return '已解决'
    case 3:
      return '已关闭'
    default:
      return '未知'
  }
}

const getTypeClass = (type) => {
  if (type === '退换货') return 'type-pill--return'
  if (type === '投诉') return 'type-pill--complaint'
  return 'type-pill--consult'
}

const getStepActive = (status) => {
  const code = Number(status)
  if (Number.isNaN(code) || code < 0) return 0
  return code >= 3 ? 4 : code
}

const buildQueryParams = () => {
  const params = {
    pageNum: pagination.pageNum,
    pageSize: pagination.pageSize
  }
  if (filters.status !== '' && filters.status !== null && filters.status !== undefined) {
    params.status = filters.status
  }
  if (filters.type) params.type = filters.type
  const kw = filters.keyword.trim()
  if (kw) params.keyword = kw
  return params
}

const fetchTickets = async () => {
  loading.value = true
  try {
    const res = await adminPageTickets(buildQueryParams())
    const page = res.data || {}
    tableData.value = Array.isArray(page.records) ? page.records : []
    total.value = Number(page.total || 0)
  } finally {
    loading.value = false
  }
}

const syncTicketIfOpen = (updatedTicket) => {
  if (
    updatedTicket &&
    drawerVisible.value &&
    currentTicket.value &&
    String(currentTicket.value.id) === String(updatedTicket.id)
  ) {
    currentTicket.value = updatedTicket
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  fetchTickets()
}

const handleReset = () => {
  filters.status = ''
  filters.type = ''
  filters.keyword = ''
  pagination.pageNum = 1
  fetchTickets()
}

const handleSizeChange = () => {
  pagination.pageNum = 1
  fetchTickets()
}

const handleAccept = async (row) => {
  actionLoadingMap[row.id] = true
  try {
    const res = await adminAcceptTicket(row.id)
    ElMessage.success(`工单 ${row.ticketNo} 已受理，进入处理中状态`)
    syncTicketIfOpen(res.data)
    await fetchTickets()
  } finally {
    actionLoadingMap[row.id] = false
  }
}

const openResolveDialog = (row) => {
  resolvingTicket.value = row
  resolveForm.replyContent = row.replyContent || ''
  resolveDialogVisible.value = true
}

const resetResolveForm = () => {
  resolveForm.replyContent = ''
  resolvingTicket.value = null
  resolveFormRef.value?.clearValidate()
}

const handleResolveSubmit = async () => {
  if (!resolveFormRef.value || !resolvingTicket.value) return
  const valid = await resolveFormRef.value.validate().catch(() => false)
  if (!valid) return

  resolving.value = true
  const target = resolvingTicket.value
  try {
    const res = await adminResolveTicket(target.id, resolveForm.replyContent.trim())
    ElMessage.success(`工单 ${target.ticketNo} 已回复并标记为已解决`)
    resolveDialogVisible.value = false
    syncTicketIfOpen(res.data)
    await fetchTickets()
  } finally {
    resolving.value = false
  }
}

const handleCloseTicket = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定将已解决工单「${row.ticketNo}」归档关闭吗？关闭后状态将锁定为已关闭，不可再流转。`,
      '归档关闭工单确认',
      {
        type: 'warning',
        confirmButtonText: '确认归档关闭',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }

  actionLoadingMap[row.id] = true
  try {
    const res = await adminCloseTicket(row.id)
    ElMessage.success(`工单 ${row.ticketNo} 已归档关闭`)
    syncTicketIfOpen(res.data)
    await fetchTickets()
  } finally {
    actionLoadingMap[row.id] = false
  }
}

const openDetailDrawer = async (row) => {
  currentTicket.value = { ...row }
  drawerVisible.value = true
  detailLoading.value = true
  try {
    const res = await getTicketDetail(row.id)
    if (res.data) {
      currentTicket.value = res.data
    }
  } catch {
    // 若详情刷新异常，保留表格行已有快照以便管理员继续查阅
  } finally {
    detailLoading.value = false
  }
}

onMounted(() => {
  fetchTickets()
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
  gap: 12px;
  flex-wrap: wrap;
}

.glass-icon-box.page-icon-box {
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.95),
    0 4px 12px rgba(15, 23, 42, 0.05);
}

.glass-icon-box.page-icon-box--tickets {
  color: #B45309;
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

.filter-panel {
  padding: 20px 24px 8px;
  border-radius: 24px;
}

.filter-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px 16px;
}

.filter-item {
  margin-bottom: 12px;
}

.filter-item--grow {
  flex: 1 1 260px;
}

.filter-select {
  width: 165px;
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

.mono-num {
  font-variant-numeric: tabular-nums;
}

.ticket-no {
  font-weight: 600;
  font-size: 0.8rem;
  color: #1D4ED8;
}

.time-cell {
  color: var(--glass-text-secondary, #4B5563);
  font-size: 0.78rem;
  white-space: nowrap;
}

.ticket-title {
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
}

.text-primary {
  color: var(--glass-text-primary, #111827);
}

.text-secondary {
  color: var(--glass-text-secondary, #4B5563);
  font-size: 0.85rem;
}

.order-no-text {
  color: var(--glass-text-secondary, #4B5563);
  font-size: 0.78rem;
  white-space: nowrap;
}

.text-muted {
  color: var(--glass-text-muted, #6B7280);
  font-size: 0.85rem;
}

.type-pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 2px 9px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  border: 1px solid transparent;
  white-space: nowrap;
}

.type-pill--consult {
  background: rgba(29, 78, 216, 0.07);
  border-color: rgba(29, 78, 216, 0.18);
  color: #1D4ED8;
}

.type-pill--return {
  background: rgba(180, 83, 9, 0.08);
  border-color: rgba(180, 83, 9, 0.20);
  color: #B45309;
}

.type-pill--complaint {
  background: rgba(185, 28, 28, 0.07);
  border-color: rgba(185, 28, 28, 0.18);
  color: #B91C1C;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-weight: 600;
}

.el-tag.status-tag--0 {
  --el-tag-bg-color: rgba(180, 83, 9, 0.08);
  --el-tag-border-color: rgba(180, 83, 9, 0.20);
  --el-tag-text-color: #B45309;
  background: rgba(180, 83, 9, 0.08);
  border-color: rgba(180, 83, 9, 0.20);
  color: #B45309;
}

.el-tag.status-tag--1 {
  --el-tag-bg-color: rgba(29, 78, 216, 0.07);
  --el-tag-border-color: rgba(29, 78, 216, 0.18);
  --el-tag-text-color: #1D4ED8;
  background: rgba(29, 78, 216, 0.07);
  border-color: rgba(29, 78, 216, 0.18);
  color: #1D4ED8;
}

.el-tag.status-tag--2 {
  --el-tag-bg-color: rgba(4, 120, 87, 0.08);
  --el-tag-border-color: rgba(4, 120, 87, 0.20);
  --el-tag-text-color: #047857;
  background: rgba(4, 120, 87, 0.08);
  border-color: rgba(4, 120, 87, 0.20);
  color: #047857;
}

.el-tag.status-tag--3 {
  --el-tag-bg-color: rgba(15, 23, 42, 0.05);
  --el-tag-border-color: rgba(15, 23, 42, 0.12);
  --el-tag-text-color: #4B5563;
  background: rgba(15, 23, 42, 0.05);
  border-color: rgba(15, 23, 42, 0.12);
  color: #4B5563;
}

.tag-icon {
  vertical-align: middle;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  flex-wrap: nowrap;
}

.row-actions :deep(.el-button) {
  padding: 5px 8px;
  margin-left: 0;
}

.table-scroll :deep(.ticket-no-col .cell),
.table-scroll :deep(.order-col .cell) {
  padding-inline: 8px;
}

.table-scroll :deep(.type-col .cell) {
  padding-inline: 6px;
  overflow: visible;
  text-overflow: clip;
}

.table-scroll :deep(.time-col .cell) {
  padding-inline: 6px;
}

.table-scroll :deep(.actions-col .cell) {
  padding-inline: 8px;
  overflow: visible;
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

/* 回复弹窗 */
.glass-card.resolve-summary {
  padding: 16px 18px;
  border-radius: 16px;
  margin-bottom: 18px;
  background: rgba(248, 250, 252, 0.85);
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.92),
    0 2px 8px rgba(15, 23, 42, 0.03);
}

.glass-card.resolve-summary:hover,
.glass-card.detail-hero:hover,
.glass-card.detail-section:hover {
  transform: none;
  background: rgba(248, 250, 252, 0.92);
  border-color: rgba(15, 23, 42, 0.10);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.92),
    0 2px 8px rgba(15, 23, 42, 0.03);
}

.resolve-summary-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}

.resolve-title {
  margin: 0 0 6px;
  font-size: 0.95rem;
  font-weight: 700;
  color: #111827;
}

.resolve-content {
  margin: 0;
  font-size: 0.84rem;
  line-height: 1.55;
  color: #4B5563;
  white-space: pre-wrap;
  max-height: 120px;
  overflow-y: auto;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

/* 详情抽屉 */
.drawer-body {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding-bottom: 14px;
}

.glass-card.detail-hero {
  padding: 18px 20px;
  border-radius: 16px;
  background: rgba(248, 250, 252, 0.85);
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.92),
    0 2px 8px rgba(15, 23, 42, 0.03);
}

.detail-hero-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.detail-ticket-no {
  font-weight: 700;
  font-size: 0.88rem;
  color: #1D4ED8;
}

.detail-badges {
  display: flex;
  align-items: center;
  gap: 8px;
}

.detail-title {
  margin: 0;
  font-size: 1.125rem;
  font-weight: 700;
  color: #111827;
  letter-spacing: -0.02em;
  line-height: 1.45;
}

.glass-card.detail-section {
  padding: 18px 20px;
  border-radius: 16px;
  background: rgba(248, 250, 252, 0.85);
  border: 1px solid rgba(15, 23, 42, 0.08);
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.92),
    0 2px 8px rgba(15, 23, 42, 0.03);
}

.section-heading {
  margin: 0 0 14px;
  font-size: 0.88rem;
  font-weight: 700;
  color: #111827;
  letter-spacing: -0.01em;
}

.ticket-steps {
  padding: 6px 0 2px;
}

.ticket-steps :deep(.el-step__line) {
  background-color: rgba(15, 23, 42, 0.12);
}

.ticket-steps :deep(.el-step__icon) {
  background: #FFFFFF;
  border-color: rgba(15, 23, 42, 0.22);
  color: #6B7280;
}

.ticket-steps :deep(.el-step__head.is-process .el-step__icon) {
  background: #111827;
  border-color: #111827;
  color: #FFFFFF;
}

.ticket-steps :deep(.el-step__head.is-success .el-step__icon) {
  background: rgba(4, 120, 87, 0.08);
  border-color: #047857;
  color: #047857;
}

.ticket-steps :deep(.el-step__head.is-success .el-step__line) {
  background-color: #047857;
}

.ticket-steps :deep(.el-step__title) {
  font-size: 0.82rem;
  font-weight: 600;
  color: #6B7280;
}

.ticket-steps :deep(.el-step__title.is-process) {
  color: #111827;
  font-weight: 700;
}

.ticket-steps :deep(.el-step__title.is-success) {
  color: #047857;
}

.ticket-steps :deep(.el-step__description) {
  font-size: 0.74rem;
  color: #9CA3AF;
}

.ticket-steps :deep(.el-step__description.is-process) {
  color: #4B5563;
}

.ticket-steps :deep(.el-step__description.is-success) {
  color: #047857;
}

.meta-grid {
  margin: 0;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 18px;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.meta-item dt {
  font-size: 0.78rem;
  color: #6B7280;
}

.meta-item dd {
  margin: 0;
  font-size: 0.88rem;
  font-weight: 600;
  color: #111827;
  word-break: break-all;
}

.content-box {
  padding: 14px 16px;
  border-radius: 12px;
  background: #FFFFFF;
  border: 1px solid rgba(15, 23, 42, 0.08);
  color: #111827;
  font-size: 0.88rem;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}

.content-box--reply {
  background: rgba(4, 120, 87, 0.06);
  border-color: rgba(4, 120, 87, 0.18);
  color: #111827;
}

.empty-reply {
  margin: 0;
  font-size: 0.85rem;
  color: #6B7280;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 6px;
}
</style>
