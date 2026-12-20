<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <strong>优惠券管理</strong>
        <el-button type="primary" @click="openCreate">新建优惠券</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="coupons" style="width: 100%;">
      <el-table-column label="ID" prop="id" width="70" />
      <el-table-column label="名称" prop="name" min-width="180" />
      <el-table-column label="门槛" width="110">
        <template #default="{ row }">满 {{ formatMoney(row.thresholdAmount) }}</template>
      </el-table-column>
      <el-table-column label="面额" width="110">
        <template #default="{ row }">{{ formatMoney(row.discountAmount) }}</template>
      </el-table-column>
      <el-table-column label="发放/总量" width="120">
        <template #default="{ row }">{{ row.totalCount - row.remainingCount }} / {{ row.totalCount }}</template>
      </el-table-column>
      <el-table-column label="有效期" min-width="280">
        <template #default="{ row }">{{ formatDateTime(row.startTime) }} ~ {{ formatDateTime(row.endTime) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="couponStatus(row).type">{{ couponStatus(row).text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button
            v-if="couponStatus(row).text === '进行中'"
            size="small"
            type="danger"
            text
            @click="handleChangeStatus(row, 0)"
          >
            停用
          </el-button>
          <el-button
            v-if="couponStatus(row).text === '已停用'"
            size="small"
            type="success"
            text
            @click="handleChangeStatus(row, 1)"
          >
            启用
          </el-button>
          <el-button size="small" text type="primary" @click="showRecords(row)">领取记录</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="total > query.pageSize"
      v-model:current-page="query.pageNum"
      :page-size="query.pageSize"
      :total="total"
      layout="prev, pager, next, total"
      style="margin-top: 16px; justify-content: center;"
      @current-change="loadCoupons"
    />

    <el-dialog v-model="createVisible" title="新建优惠券" width="520px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="名称"><el-input v-model="form.name" placeholder="如：新人满100减20" /></el-form-item>
        <el-form-item label="使用门槛">
          <el-input-number v-model="form.thresholdAmount" :min="0" :precision="2" :step="10" />
        </el-form-item>
        <el-form-item label="优惠面额">
          <el-input-number v-model="form.discountAmount" :min="0.01" :precision="2" :step="5" />
        </el-form-item>
        <el-form-item label="发放总量">
          <el-input-number v-model="form.totalCount" :min="1" :step="100" />
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCreate">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="recordsVisible" :title="`领取记录 - ${currentCoupon?.name || ''}`" size="640px">
      <el-table v-loading="recordsLoading" :data="records" style="width: 100%;">
        <el-table-column label="记录ID" prop="id" width="90" />
        <el-table-column label="用户ID" prop="userId" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="COUPON_RECORD_STATUS[row.status]?.type || 'info'">
              {{ row.statusDesc || COUPON_RECORD_STATUS[row.status]?.text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="关联订单" prop="orderNo" width="200" />
        <el-table-column label="领取时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.receiveTime) }}</template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-if="recordsTotal > recordsQuery.pageSize"
        v-model:current-page="recordsQuery.pageNum"
        :page-size="recordsQuery.pageSize"
        :total="recordsTotal"
        layout="prev, pager, next, total"
        style="margin-top: 16px; justify-content: center;"
        @current-change="loadRecords"
      />
    </el-drawer>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminCouponApi } from '@/api/operation'
import { COUPON_RECORD_STATUS, formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const submitting = ref(false)
const coupons = ref([])
const total = ref(0)
const createVisible = ref(false)
const recordsVisible = ref(false)
const recordsLoading = ref(false)
const records = ref([])
const recordsTotal = ref(0)
const currentCoupon = ref(null)

const query = reactive({ pageNum: 1, pageSize: 10 })
const recordsQuery = reactive({ pageNum: 1, pageSize: 10 })
const form = reactive({
  name: '',
  thresholdAmount: 0,
  discountAmount: 10,
  totalCount: 100,
  startTime: '',
  endTime: ''
})

function couponStatus(coupon) {
  if (coupon.status === 0) {
    return { text: '已停用', type: 'info' }
  }
  const now = Date.now()
  const start = coupon.startTime ? new Date(String(coupon.startTime).replace(' ', 'T')).getTime() : 0
  const end = coupon.endTime ? new Date(String(coupon.endTime).replace(' ', 'T')).getTime() : 0
  if (now < start) {
    return { text: '未开始', type: 'warning' }
  }
  if (now > end) {
    return { text: '已结束', type: 'danger' }
  }
  return { text: '进行中', type: 'success' }
}

async function loadCoupons() {
  loading.value = true
  try {
    const res = await adminCouponApi.page(query)
    coupons.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  const now = new Date()
  const end = new Date(now.getTime() + 30 * 24 * 3600 * 1000)
  Object.assign(form, {
    name: '',
    thresholdAmount: 0,
    discountAmount: 10,
    totalCount: 100,
    startTime: formatLocal(now),
    endTime: formatLocal(end)
  })
  createVisible.value = true
}

function formatLocal(date) {
  const pad = (value) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(
    date.getMinutes()
  )}:${pad(date.getSeconds())}`
}

async function handleCreate() {
  if (!form.name) {
    ElMessage.warning('请填写优惠券名称')
    return
  }
  submitting.value = true
  try {
    await adminCouponApi.create({ ...form })
    ElMessage.success('创建成功')
    createVisible.value = false
    loadCoupons()
  } finally {
    submitting.value = false
  }
}

async function handleChangeStatus(row, status) {
  await ElMessageBox.confirm(`确认将「${row.name}」${status === 1 ? '启用' : '停用'}？`, '提示', { type: 'warning' })
  await adminCouponApi.updateStatus(row.id, status)
  ElMessage.success('操作成功')
  loadCoupons()
}

async function showRecords(row) {
  currentCoupon.value = row
  recordsQuery.pageNum = 1
  recordsVisible.value = true
  await loadRecords()
}

async function loadRecords() {
  recordsLoading.value = true
  try {
    const res = await adminCouponApi.records(currentCoupon.value.id, recordsQuery)
    records.value = res.data?.records || []
    recordsTotal.value = res.data?.total || 0
  } finally {
    recordsLoading.value = false
  }
}

onMounted(loadCoupons)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
