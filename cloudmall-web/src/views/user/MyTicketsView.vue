<template>
  <div class="glass-page-container tickets-page">
    <!-- 白瓷商务顶栏 -->
    <header class="glass-panel page-header">
      <div class="header-title-group">
        <span class="glass-icon-box glass-icon-box--indigo" aria-hidden="true">
          <el-icon :size="20"><Service /></el-icon>
        </span>
        <div>
          <h1 class="page-title">我的客服工单</h1>
          <p class="page-subtitle">
            全流程透明跟踪：待处理 → 处理中 → 已解决 → 已关闭（共 <strong>{{ total }}</strong> 条记录）
          </p>
        </div>
      </div>

      <el-button type="primary" size="large" class="glass-btn-primary" @click="openCreateDialog()">
        <el-icon aria-hidden="true"><Plus /></el-icon>
        <span>提交新工单</span>
      </el-button>
    </header>

    <!-- 极简黑白状态胶囊筛选条 -->
    <nav class="status-filter-bar" aria-label="工单状态筛选">
      <button
        v-for="tab in statusOptions"
        :key="String(tab.value)"
        type="button"
        class="glass-pill filter-pill"
        :class="{ 'is-active': query.status === tab.value }"
        :aria-pressed="query.status === tab.value"
        @click="selectStatus(tab.value)"
      >
        <span v-if="tab.dotClass" class="status-dot" :class="tab.dotClass" aria-hidden="true" />
        <span>{{ tab.label }}</span>
      </button>
    </nav>

    <!-- 骨架屏加载态 -->
    <section v-if="loading" class="glass-panel loading-panel">
      <el-skeleton animated :rows="6" />
    </section>

    <!-- 空状态 -->
    <section v-else-if="tickets.length === 0" class="glass-panel empty-panel">
      <el-empty description="当前筛选条件下暂无工单记录">
        <el-button type="primary" @click="openCreateDialog()">立即提交工单</el-button>
      </el-empty>
    </section>

    <!-- 白瓷工单卡片列表（gap: 20px） -->
    <section v-else class="ticket-list" aria-label="我的工单列表">
      <article v-for="item in tickets" :key="item.id" class="glass-card ticket-card">
        <div class="ticket-main">
          <div class="ticket-top-row">
            <span class="ticket-no">{{ item.ticketNo }}</span>
            <el-tag :type="getTypeTag(item.type)" round size="small">
              {{ item.type }}
            </el-tag>
            <span class="status-capsule" :class="getStatusClass(item.status)">
              {{ item.statusDesc || getStatusLabel(item.status) }}
            </span>
          </div>

          <h2 class="ticket-title">{{ item.title }}</h2>

          <div class="ticket-meta">
            <span>
              <el-icon aria-hidden="true"><Clock /></el-icon>
              提交时间：{{ formatTime(item.createTime) }}
            </span>
            <span v-if="item.orderNo">
              <el-icon aria-hidden="true"><Tickets /></el-icon>
              关联订单：{{ item.orderNo }}
            </span>
            <span v-if="item.handlerNickname">
              <el-icon aria-hidden="true"><Service /></el-icon>
              处理客服：{{ item.handlerNickname }}
            </span>
          </div>
        </div>

        <div class="ticket-actions">
          <el-button class="glass-btn-secondary" @click="openDetailDrawer(item)">
            <el-icon aria-hidden="true"><View /></el-icon>
            查看详情
          </el-button>
          <el-button
            v-if="item.status === 2"
            type="success"
            :loading="closingId === item.id"
            @click="handleCloseTicket(item)"
          >
            <el-icon aria-hidden="true"><CircleCheck /></el-icon>
            确认关闭
          </el-button>
        </div>
      </article>
    </section>

    <!-- 底部白瓷玻璃分页 -->
    <div v-if="total > 0" class="glass-panel pagination-panel">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[5, 10, 20]"
        background
        layout="total, sizes, prev, pager, next"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </div>

    <!-- 提交新工单白瓷玻璃弹窗 -->
    <el-dialog
      v-model="createDialogVisible"
      title="提交新客服工单"
      width="540px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <el-form
        ref="createFormRef"
        :model="createForm"
        :rules="createRules"
        label-position="top"
        @submit.prevent="handleCreateTicket"
      >
        <el-form-item label="工单类型" prop="type">
          <el-radio-group v-model="createForm.type" size="large">
            <el-radio-button value="咨询">咨询</el-radio-button>
            <el-radio-button value="退换货">退换货</el-radio-button>
            <el-radio-button value="投诉">投诉</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="工单标题" prop="title">
          <el-input
            v-model.trim="createForm.title"
            placeholder="简明扼要描述您的问题（最多100字）"
            maxlength="100"
            show-word-limit
            clearable
          />
        </el-form-item>

        <el-form-item label="关联订单号（选填）" prop="orderNo">
          <el-input
            v-model.trim="createForm.orderNo"
            placeholder="如涉及具体订单，可填写订单编号（选填）"
            maxlength="32"
            autocorrect="off"
            autocapitalize="none"
            spellcheck="false"
            clearable
          />
        </el-form-item>

        <el-form-item label="详细问题描述" prop="content">
          <el-input
            v-model.trim="createForm.content"
            type="textarea"
            :rows="5"
            placeholder="请详细说明您遇到的情况、期望处理方式等信息..."
            maxlength="2000"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreateTicket">
          提交工单
        </el-button>
      </template>
    </el-dialog>

    <!-- 纯净白瓷磨砂工单详情抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      title="工单详情与处理进度"
      size="520px"
      destroy-on-close
    >
      <div v-if="detailLoading" class="drawer-loading">
        <el-skeleton animated :rows="6" />
      </div>

      <div v-else-if="activeTicket" class="drawer-body">
        <div class="drawer-header-card">
          <div class="drawer-badges">
            <span class="ticket-no">{{ activeTicket.ticketNo }}</span>
            <el-tag :type="getTypeTag(activeTicket.type)" round size="small">
              {{ activeTicket.type }}
            </el-tag>
            <span class="status-capsule" :class="getStatusClass(activeTicket.status)">
              {{ activeTicket.statusDesc || getStatusLabel(activeTicket.status) }}
            </span>
          </div>
          <h3 class="drawer-ticket-title">{{ activeTicket.title }}</h3>
          <div class="drawer-submeta">
            <span>提交时间：{{ formatTime(activeTicket.createTime) }}</span>
            <span v-if="activeTicket.orderNo">关联订单：{{ activeTicket.orderNo }}</span>
          </div>
        </div>

        <!-- 清晰 4 步状态机进度条 -->
        <section class="progress-section" aria-label="工单处理进度">
          <h4 class="drawer-sec-title">状态流转进度</h4>
          <el-steps
            :active="getStepActive(activeTicket.status)"
            finish-status="success"
            align-center
            class="business-steps"
          >
            <el-step title="待处理" description="已提交工单" />
            <el-step title="处理中" description="客服已受理" />
            <el-step title="已解决" description="客服已回复" />
            <el-step title="已关闭" description="工单归档" />
          </el-steps>
        </section>

        <!-- 问题描述 -->
        <section class="content-box">
          <h4 class="drawer-sec-title">问题描述</h4>
          <p class="content-text">{{ activeTicket.content }}</p>
        </section>

        <!-- 客服回复 -->
        <section class="content-box reply-box">
          <div class="reply-head">
            <h4 class="drawer-sec-title">客服处理回复</h4>
            <span v-if="activeTicket.handlerNickname" class="handler-pill">
              处理人：{{ activeTicket.handlerNickname }}
            </span>
          </div>
          <p v-if="activeTicket.replyContent" class="content-text">
            {{ activeTicket.replyContent }}
          </p>
          <p v-else class="content-placeholder">
            {{ activeTicket.status === 0 ? '工单正在等待客服受理，请耐心等候。' : '客服正在跟进处理中，完成后将第一时间回复。' }}
          </p>
        </section>

        <!-- 仅当 status === 2（已解决）时显示确认关闭按钮 -->
        <div v-if="activeTicket.status === 2" class="drawer-footer-action">
          <p class="close-tip">客服已回复并标记为“已解决”，如问题已妥善处理，请点击下方按钮确认关闭工单。</p>
          <el-button
            type="success"
            size="large"
            class="close-btn"
            :loading="closingId === activeTicket.id"
            @click="handleCloseTicket(activeTicket)"
          >
            <el-icon aria-hidden="true"><CircleCheck /></el-icon>
            确认关闭工单
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  CircleCheck,
  Clock,
  Plus,
  Service,
  Tickets,
  View
} from '@element-plus/icons-vue'
import {
  closeMyTicket,
  createTicket,
  getTicketDetail,
  pageMyTickets
} from '@/api/user'

const route = useRoute()
const router = useRouter()

const statusOptions = [
  { label: '全部工单', value: null, dotClass: '' },
  { label: '待处理', value: 0, dotClass: 'dot-pending' },
  { label: '处理中', value: 1, dotClass: 'dot-processing' },
  { label: '已解决', value: 2, dotClass: 'dot-resolved' },
  { label: '已关闭', value: 3, dotClass: 'dot-closed' }
]

const loading = ref(false)
const creating = ref(false)
const detailLoading = ref(false)
const closingId = ref(null)
const tickets = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  status: null
})

const createDialogVisible = ref(false)
const createFormRef = ref(null)
const createForm = reactive({
  type: '咨询',
  title: '',
  orderNo: '',
  content: ''
})

const createRules = {
  type: [{ required: true, message: '请选择工单类型', trigger: 'change' }],
  title: [
    { required: true, message: '请输入工单标题', trigger: 'blur' },
    { max: 100, message: '标题长度不能超过 100 个字符', trigger: 'blur' }
  ],
  orderNo: [
    { max: 32, message: '关联订单号长度不能超过 32 个字符', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请填写详细问题描述', trigger: 'blur' },
    { max: 2000, message: '问题描述不能超过 2000 个字符', trigger: 'blur' }
  ]
}

const drawerVisible = ref(false)
const activeTicket = ref(null)

const formatTime = (raw) => {
  if (!raw) return '-'
  return String(raw).replace('T', ' ').slice(0, 19)
}

const getTypeTag = (type) => {
  if (type === '退换货') return 'warning'
  if (type === '投诉') return 'danger'
  return 'primary'
}

const getStatusLabel = (status) => {
  const map = { 0: '待处理', 1: '处理中', 2: '已解决', 3: '已关闭' }
  return map[status] ?? '未知状态'
}

const getStatusClass = (status) => {
  const map = {
    0: 'status-pending',
    1: 'status-processing',
    2: 'status-resolved',
    3: 'status-closed'
  }
  return map[status] || 'status-closed'
}

const getStepActive = (status) => {
  if (status === 3) return 4
  if (status === 2) return 2
  if (status === 1) return 1
  return 0
}

const fetchTickets = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize
    }
    if (query.status !== null) {
      params.status = query.status
    }
    const res = await pageMyTickets(params)
    const pageData = res.data || {}
    tickets.value = Array.isArray(pageData.records) ? pageData.records : []
    total.value = Number(pageData.total || 0)
  } catch {
    tickets.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const selectStatus = (statusVal) => {
  query.status = statusVal
  query.pageNum = 1
  fetchTickets()
}

const handleSizeChange = () => {
  query.pageNum = 1
  fetchTickets()
}

const handlePageChange = () => {
  fetchTickets()
}

const openCreateDialog = (presetTitle = '') => {
  createForm.type = '咨询'
  createForm.title = presetTitle
  createForm.orderNo = ''
  createForm.content = ''
  createDialogVisible.value = true
}

const handleCreateTicket = async () => {
  if (!createFormRef.value || creating.value) return
  try {
    await createFormRef.value.validate()
  } catch {
    return
  }

  creating.value = true
  try {
    const payload = {
      type: createForm.type,
      title: createForm.title,
      content: createForm.content,
      orderNo: createForm.orderNo || undefined
    }
    await createTicket(payload)
    ElMessage.success('工单提交成功，客服将尽快为您受理')
    createDialogVisible.value = false
    query.pageNum = 1
    await fetchTickets()
  } catch {
    // 错误已由拦截器统一提示
  } finally {
    creating.value = false
  }
}

const openDetailDrawer = async (row) => {
  activeTicket.value = row
  drawerVisible.value = true
  detailLoading.value = true
  try {
    const res = await getTicketDetail(row.id)
    if (res.data) {
      activeTicket.value = res.data
    }
  } catch {
    // 若详情接口失败，保留列表项基础展示
  } finally {
    detailLoading.value = false
  }
}

const handleCloseTicket = async (ticket) => {
  if (ticket.status !== 2) return
  try {
    await ElMessageBox.confirm(
      `确认将工单「${ticket.ticketNo}」标记为已关闭吗？关闭后工单将归档完结。`,
      '确认关闭工单',
      {
        type: 'info',
        confirmButtonText: '确认关闭',
        cancelButtonText: '再等等'
      }
    )
  } catch {
    return
  }

  closingId.value = ticket.id
  try {
    const res = await closeMyTicket(ticket.id)
    ElMessage.success('工单已确认关闭')
    if (activeTicket.value?.id === ticket.id && res.data) {
      activeTicket.value = res.data
    }
    await fetchTickets()
  } catch {
    // 错误已由拦截器统一提示
  } finally {
    closingId.value = null
  }
}

onMounted(() => {
  fetchTickets()
  const consultProduct = route.query.consultProduct
  if (typeof consultProduct === 'string' && consultProduct.trim()) {
    openCreateDialog(`售前咨询：${consultProduct.trim()}`)
    router.replace({ path: '/tickets' })
  }
})
</script>

<style scoped>
.tickets-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.page-header {
  padding: 24px 28px;
  border-radius: 24px;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
}

.header-title-group {
  display: flex;
  align-items: center;
  gap: 16px;
}

.page-title {
  margin: 0;
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.page-subtitle {
  margin: 4px 0 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.page-subtitle strong {
  color: var(--glass-text-primary, #111827);
  font-variant-numeric: tabular-nums;
}

.status-filter-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.filter-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 20px;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
}

.filter-pill:focus-visible {
  outline: 2px solid var(--glass-accent, #111827);
  outline-offset: 2px;
}

.status-dot {
  inline-size: 7px;
  block-size: 7px;
  border-radius: 9999px;
}

.dot-pending {
  background: #D97706;
}

.dot-processing {
  background: #1D4ED8;
}

.dot-resolved {
  background: #059669;
}

.dot-closed {
  background: #6B7280;
}

.filter-pill.is-active .status-dot {
  background: #FFFFFF;
}

.loading-panel,
.empty-panel {
  padding: 40px 24px;
  border-radius: 24px;
}

.ticket-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.ticket-card {
  padding: 22px 26px;
  border-radius: 16px;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 18px;
}

.ticket-main {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1 1 360px;
  min-inline-size: 0;
}

.ticket-top-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.ticket-no {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 0.8125rem;
  font-weight: 600;
  color: #374151;
  padding: 3px 10px;
  border-radius: 8px;
  background: rgba(15, 23, 42, 0.045);
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.status-capsule {
  padding: 3px 11px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 700;
}

.status-pending {
  background: rgba(245, 158, 11, 0.09);
  border: 1px solid rgba(180, 83, 9, 0.22);
  color: #92400E;
}

.status-processing {
  background: rgba(29, 78, 216, 0.07);
  border: 1px solid rgba(29, 78, 216, 0.20);
  color: #1E40AF;
}

.status-resolved {
  background: rgba(4, 120, 87, 0.08);
  border: 1px solid rgba(4, 120, 87, 0.20);
  color: #047857;
}

.status-closed {
  background: rgba(15, 23, 42, 0.05);
  border: 1px solid rgba(15, 23, 42, 0.10);
  color: #4B5563;
}

.ticket-title {
  margin: 0;
  font-size: 1.0625rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--glass-text-primary, #111827);
  word-break: break-word;
}

.ticket-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #4B5563);
}

.ticket-meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.ticket-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.pagination-panel {
  padding: 18px 22px;
  border-radius: 24px;
  display: flex;
  justify-content: center;
}

/* ==================== 纯净白瓷磨砂工单详情抽屉 ==================== */
.drawer-loading {
  padding: 16px 4px;
}

.drawer-body {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.drawer-header-card {
  padding: 20px;
  border-radius: 16px;
  background: rgba(248, 250, 252, 0.86);
  border: 1px solid var(--glass-border, rgba(15, 23, 42, 0.08));
  box-shadow: inset 0 1px 0 #FFFFFF;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.drawer-badges {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.drawer-ticket-title {
  margin: 0;
  font-size: 1.125rem;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--glass-text-primary, #111827);
}

.drawer-submeta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #4B5563);
}

.progress-section,
.content-box {
  padding: 20px;
  border-radius: 16px;
  background: rgba(248, 250, 252, 0.86);
  border: 1px solid var(--glass-border, rgba(15, 23, 42, 0.08));
  box-shadow: inset 0 1px 0 #FFFFFF;
}

.drawer-sec-title {
  margin: 0 0 14px;
  font-size: 0.9375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #111827);
}

.business-steps :deep(.el-step__title) {
  color: var(--glass-text-primary, #111827);
  font-size: 0.8125rem;
  font-weight: 600;
}

.business-steps :deep(.el-step__title.is-wait) {
  color: var(--glass-text-muted, #6B7280);
}

.business-steps :deep(.el-step__title.is-process) {
  color: var(--glass-text-primary, #111827);
  font-weight: 700;
}

.business-steps :deep(.el-step__title.is-success) {
  color: #047857;
}

.business-steps :deep(.el-step__description) {
  color: var(--glass-text-muted, #6B7280);
  font-size: 0.75rem;
}

.business-steps :deep(.el-step__line) {
  background-color: rgba(15, 23, 42, 0.12);
}

.business-steps :deep(.el-step__icon) {
  background: #FFFFFF;
  border-color: rgba(15, 23, 42, 0.22);
  color: #4B5563;
}

.business-steps :deep(.el-step__head.is-process .el-step__icon) {
  border-color: #111827;
  color: #111827;
  background: #FFFFFF;
  box-shadow: 0 0 0 3px rgba(17, 24, 39, 0.08);
}

.business-steps :deep(.el-step__head.is-success .el-step__icon) {
  border-color: #047857;
  color: #047857;
  background: #FFFFFF;
}

.reply-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-block-end: 12px;
}

.reply-head .drawer-sec-title {
  margin: 0;
}

.handler-pill {
  padding: 3px 11px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(29, 78, 216, 0.07);
  border: 1px solid rgba(29, 78, 216, 0.18);
  color: #1E40AF;
}

.content-text {
  margin: 0;
  font-size: 0.9375rem;
  line-height: 1.75;
  color: var(--glass-text-primary, #111827);
  white-space: pre-line;
  word-break: break-word;
}

.content-placeholder {
  margin: 0;
  font-size: 0.875rem;
  color: var(--glass-text-muted, #6B7280);
  font-style: italic;
}

.drawer-footer-action {
  padding: 20px;
  border-radius: 16px;
  background: rgba(4, 120, 87, 0.06);
  border: 1px solid rgba(4, 120, 87, 0.20);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.close-tip {
  margin: 0;
  font-size: 0.875rem;
  color: #065F46;
  line-height: 1.55;
}

.close-btn {
  inline-size: 100%;
  border-radius: 12px;
  font-weight: 700;
}

@media (max-width: 600px) {
  .page-header,
  .ticket-card {
    padding: 18px;
  }
}
</style>
