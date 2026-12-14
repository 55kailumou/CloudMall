<template>
  <div>
    <BuyerNav />
    <div class="page">
      <el-card>
        <template #header><strong>我的订单</strong></template>

        <el-tabs v-model="activeStatus" @tab-change="loadOrders">
          <el-tab-pane label="全部" name="all" />
          <el-tab-pane label="待支付" name="0" />
          <el-tab-pane label="已支付待发货" name="1" />
          <el-tab-pane label="已发货" name="2" />
          <el-tab-pane label="已完成" name="3" />
          <el-tab-pane label="已取消" name="4" />
        </el-tabs>

        <el-empty v-if="!loading && orders.length === 0" description="暂无订单" />

        <div v-loading="loading">
          <div v-for="order in orders" :key="order.orderNo" class="order-card">
            <div class="order-head">
              <div>
                <span class="order-no">订单号：{{ order.orderNo }}</span>
                <span class="order-time">下单时间：{{ formatDateTime(order.createTime) }}</span>
              </div>
              <el-tag :type="statusTag(order.status).type">{{ statusTag(order.status).text }}</el-tag>
            </div>
            <div class="order-body">
              <div class="order-items">
                <div v-for="(item, index) in order.items" :key="index" class="order-item">
                  <img
                    v-if="item.productImage"
                    :src="item.productImage"
                    class="thumb"
                    @error="(e) => (e.target.style.display = 'none')"
                  />
                  <div class="item-info">
                    <div>{{ item.productName || `商品 #${item.productId}` }}</div>
                    <div class="muted">{{ formatMoney(item.unitPrice) }} × {{ item.quantity }}</div>
                  </div>
                  <div class="item-subtotal">{{ formatMoney(item.subtotal) }}</div>
                </div>
              </div>
              <div class="order-side">
                <div class="muted">商品总额：{{ formatMoney(order.totalAmount) }}</div>
                <div class="muted">优惠：-{{ formatMoney(order.discountAmount) }}</div>
                <div class="pay-amount">实付：{{ formatMoney(order.payAmount) }}</div>
                <div class="actions">
                  <el-button v-if="order.status === 0" type="primary" size="small" @click="handlePay(order)">
                    立即支付
                  </el-button>
                  <el-button v-if="order.status === 0" size="small" @click="handleCancel(order)">取消订单</el-button>
                  <el-button v-if="order.status === 2" type="success" size="small" @click="handleReceive(order)">
                    确认收货
                  </el-button>
                  <el-button size="small" text type="primary" @click="showDetail(order)">详情</el-button>
                </div>
              </div>
            </div>
            <div v-if="order.status === 0 && order.expireTime" class="expire-tip">
              请在 {{ formatDateTime(order.expireTime) }} 前完成支付，超时系统将自动取消订单
            </div>
          </div>
        </div>

        <el-pagination
          v-if="total > pageSize"
          v-model:current-page="pageNum"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next, total"
          style="margin-top: 16px; justify-content: center;"
          @current-change="loadOrders"
        />
      </el-card>

      <el-dialog v-model="detailVisible" title="订单详情" width="640px">
        <template v-if="currentOrder">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="statusTag(currentOrder.status).type">{{ statusTag(currentOrder.status).text }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="收货人">{{ currentOrder.receiverSnapshot?.receiverName }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ currentOrder.receiverSnapshot?.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="收货地址" :span="2">
              {{ currentOrder.receiverSnapshot?.provinceCityArea }} {{ currentOrder.receiverSnapshot?.detailAddress }}
            </el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ formatDateTime(currentOrder.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="支付时间">{{ formatDateTime(currentOrder.payTime) }}</el-descriptions-item>
            <el-descriptions-item label="商品总额">{{ formatMoney(currentOrder.totalAmount) }}</el-descriptions-item>
            <el-descriptions-item label="优惠金额">{{ formatMoney(currentOrder.discountAmount) }}</el-descriptions-item>
            <el-descriptions-item label="实付金额" :span="2">
              <span class="pay-amount">{{ formatMoney(currentOrder.payAmount) }}</span>
            </el-descriptions-item>
          </el-descriptions>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import BuyerNav from '@/components/BuyerNav.vue'
import { orderApi } from '@/api/order'
import { ORDER_STATUS, formatDateTime, formatMoney } from '@/utils/format'

const loading = ref(false)
const orders = ref([])
const activeStatus = ref('all')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)
const detailVisible = ref(false)
const currentOrder = ref(null)

function statusTag(status) {
  return ORDER_STATUS[status] || { text: `状态${status}`, type: 'info' }
}

async function loadOrders() {
  loading.value = true
  try {
    const res = await orderApi.page({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      status: activeStatus.value === 'all' ? undefined : Number(activeStatus.value)
    })
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function handlePay(order) {
  const amount = formatMoney(order.payAmount)
  await ElMessageBox.confirm(`确认支付 ${amount}？本系统为模拟支付，点击确认即完成支付。`, '模拟支付', {
    type: 'info'
  })
  await orderApi.pay(order.orderNo)
  ElMessage.success('支付成功')
  loadOrders()
}

async function handleCancel(order) {
  await ElMessageBox.confirm('确认取消该订单？取消后将返还库存与优惠券。', '取消订单', { type: 'warning' })
  await orderApi.cancel(order.orderNo)
  ElMessage.success('订单已取消')
  loadOrders()
}

async function handleReceive(order) {
  await ElMessageBox.confirm('确认已收到商品？', '确认收货', { type: 'info' })
  await orderApi.receive(order.orderNo)
  ElMessage.success('已确认收货')
  loadOrders()
}

async function showDetail(order) {
  const res = await orderApi.detail(order.orderNo)
  currentOrder.value = res.data
  detailVisible.value = true
}

onMounted(loadOrders)
</script>

<style scoped>
.page {
  max-width: 1180px;
  margin: 24px auto;
  padding: 0 16px;
}
.order-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  margin-bottom: 16px;
  overflow: hidden;
}
.order-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #fafafa;
}
.order-no {
  font-weight: 600;
  margin-right: 16px;
}
.order-time {
  color: #909399;
  font-size: 13px;
}
.order-body {
  display: flex;
  padding: 16px;
  gap: 16px;
}
.order-items {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.order-item {
  display: flex;
  align-items: center;
  gap: 12px;
}
.thumb {
  width: 48px;
  height: 48px;
  border-radius: 6px;
  object-fit: cover;
  background: #f2f3f5;
}
.item-info {
  flex: 1;
}
.item-subtotal {
  color: #303133;
}
.order-side {
  width: 220px;
  border-left: 1px solid #ebeef5;
  padding-left: 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  justify-content: center;
  text-align: right;
}
.pay-amount {
  color: #f56c6c;
  font-size: 18px;
  font-weight: 600;
}
.muted {
  color: #909399;
  font-size: 13px;
}
.actions {
  margin-top: 8px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}
.expire-tip {
  padding: 8px 16px;
  background: #fdf6ec;
  color: #e6a23c;
  font-size: 13px;
}
</style>
