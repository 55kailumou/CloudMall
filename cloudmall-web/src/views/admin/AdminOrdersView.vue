<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <strong>订单管理</strong>
        <div class="filters">
          <el-input v-model="query.orderNo" placeholder="订单号" clearable style="width: 200px;" />
          <el-select v-model="query.status" placeholder="订单状态" clearable style="width: 150px;">
            <el-option v-for="(item, key) in ORDER_STATUS" :key="key" :label="item.text" :value="Number(key)" />
          </el-select>
          <el-button type="primary" @click="loadOrders">查询</el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="orders" style="width: 100%;">
      <el-table-column label="订单号" prop="orderNo" width="210" />
      <el-table-column label="用户ID" prop="userId" width="90" />
      <el-table-column label="收货人" width="160">
        <template #default="{ row }">{{ row.receiverSnapshot?.receiverName }}</template>
      </el-table-column>
      <el-table-column label="商品" min-width="200">
        <template #default="{ row }">
          <div class="items-preview">
            <span v-for="(item, index) in (row.items || []).slice(0, 2)" :key="index" class="item-name">
              {{ item.productName || `商品#${item.productId}` }}
            </span>
            <span v-if="(row.items || []).length > 2" class="muted">等 {{ row.items.length }} 件</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="实付" width="110">
        <template #default="{ row }">{{ formatMoney(row.payAmount) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="ORDER_STATUS[row.status]?.type || 'info'">{{ row.statusDesc || ORDER_STATUS[row.status]?.text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="下单时间" width="170">
        <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" v-if="row.status === 1" @click="handleShip(row)">发货</el-button>
          <el-button size="small" type="danger" v-if="row.status === 0" @click="handleCancel(row)">取消</el-button>
          <el-button size="small" text type="primary" @click="showDetail(row)">详情</el-button>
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
      @current-change="loadOrders"
    />

    <el-dialog v-model="detailVisible" title="订单详情" width="660px">
      <template v-if="currentOrder">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="用户ID">{{ currentOrder.userId }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ currentOrder.statusDesc }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ formatDateTime(currentOrder.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ formatDateTime(currentOrder.payTime) }}</el-descriptions-item>
          <el-descriptions-item label="发货时间">{{ formatDateTime(currentOrder.deliverTime) }}</el-descriptions-item>
          <el-descriptions-item label="收货人">
            {{ currentOrder.receiverSnapshot?.receiverName }} {{ currentOrder.receiverSnapshot?.receiverPhone }}
          </el-descriptions-item>
          <el-descriptions-item label="实付金额">{{ formatMoney(currentOrder.payAmount) }}</el-descriptions-item>
          <el-descriptions-item label="收货地址" :span="2">
            {{ currentOrder.receiverSnapshot?.provinceCityArea }} {{ currentOrder.receiverSnapshot?.detailAddress }}
          </el-descriptions-item>
        </el-descriptions>
        <el-table :data="currentOrder.items || []" style="margin-top: 16px;" size="small">
          <el-table-column label="商品" min-width="200">
            <template #default="{ row }">{{ row.productName || `商品#${row.productId}` }}</template>
          </el-table-column>
          <el-table-column label="单价" width="100">
            <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="数量" prop="quantity" width="80" />
          <el-table-column label="小计" width="110">
            <template #default="{ row }">{{ formatMoney(row.subtotal) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminOrderApi } from '@/api/order'
import { ORDER_STATUS, formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const orders = ref([])
const total = ref(0)
const detailVisible = ref(false)
const currentOrder = ref(null)

const query = reactive({ pageNum: 1, pageSize: 10, orderNo: '', status: undefined })

async function loadOrders() {
  loading.value = true
  try {
    const res = await adminOrderApi.page({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      orderNo: query.orderNo || undefined,
      status: query.status
    })
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function handleShip(row) {
  await ElMessageBox.confirm(`确认为订单 ${row.orderNo} 发货？`, '发货确认', { type: 'info' })
  await adminOrderApi.ship(row.orderNo)
  ElMessage.success('发货成功')
  loadOrders()
}

async function handleCancel(row) {
  await ElMessageBox.confirm('确认取消该订单？将返还库存与优惠券。', '取消订单', { type: 'warning' })
  await adminOrderApi.cancel(row.orderNo)
  ElMessage.success('订单已取消')
  loadOrders()
}

async function showDetail(row) {
  const res = await adminOrderApi.detail(row.orderNo)
  currentOrder.value = res.data
  detailVisible.value = true
}

onMounted(loadOrders)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filters {
  display: flex;
  gap: 8px;
}
.items-preview {
  display: flex;
  flex-direction: column;
  font-size: 13px;
}
.item-name {
  color: #606266;
}
.muted {
  color: #909399;
}
</style>
