<template>
  <div>
    <BuyerNav />
    <div class="page">
      <el-card>
        <template #header><strong>优惠券中心</strong></template>
        <el-tabs v-model="activeTab" @tab-change="handleTabChange">
          <el-tab-pane label="可领取" name="available">
            <el-empty v-if="!loading && available.length === 0" description="暂无可领取的优惠券" />
            <div class="coupon-grid">
              <div v-for="coupon in available" :key="coupon.id" class="coupon-card">
                <div class="coupon-left">
                  <div class="coupon-discount">{{ formatMoney(coupon.discountAmount) }}</div>
                  <div class="coupon-threshold">满 {{ formatMoney(coupon.thresholdAmount) }} 可用</div>
                </div>
                <div class="coupon-right">
                  <div class="coupon-name">{{ coupon.name }}</div>
                  <div class="muted">有效期：{{ formatDateTime(coupon.startTime) }} ~ {{ formatDateTime(coupon.endTime) }}</div>
                  <div class="muted">剩余 {{ coupon.remainingCount }} / {{ coupon.totalCount }}</div>
                  <el-button
                    type="primary"
                    size="small"
                    :disabled="coupon.received"
                    @click="handleReceive(coupon)"
                  >
                    {{ coupon.received ? '已领取' : '立即领取' }}
                  </el-button>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="我的优惠券" name="mine">
            <el-radio-group v-model="mineStatus" @change="loadMine">
              <el-radio-button :value="0">未使用</el-radio-button>
              <el-radio-button :value="1">已使用</el-radio-button>
              <el-radio-button :value="2">已过期</el-radio-button>
            </el-radio-group>
            <el-empty v-if="!loading && mine.length === 0" description="暂无优惠券" style="margin-top: 16px;" />
            <div class="coupon-grid" style="margin-top: 16px;">
              <div v-for="record in mine" :key="record.id" class="coupon-card">
                <div class="coupon-left">
                  <div class="coupon-discount">{{ formatMoney(record.discountAmount) }}</div>
                  <div class="coupon-threshold">满 {{ formatMoney(record.thresholdAmount) }} 可用</div>
                </div>
                <div class="coupon-right">
                  <div class="coupon-name">
                    <span>{{ record.couponName }}</span>
                    <el-tag :type="COUPON_RECORD_STATUS[record.status]?.type || 'info'" size="small">
                      {{ record.statusDesc }}
                    </el-tag>
                  </div>
                  <div class="muted">有效期：{{ formatDateTime(record.startTime) }} ~ {{ formatDateTime(record.endTime) }}</div>
                  <div class="muted">领取时间：{{ formatDateTime(record.receiveTime) }}</div>
                  <div v-if="record.orderNo" class="muted">使用订单：{{ record.orderNo }}</div>
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import BuyerNav from '@/components/BuyerNav.vue'
import { couponApi } from '@/api/operation'
import { COUPON_RECORD_STATUS, formatDateTime, formatMoney } from '@/utils/format'

const activeTab = ref('available')
const loading = ref(false)
const available = ref([])
const mine = ref([])
const mineStatus = ref(0)

async function loadAvailable() {
  loading.value = true
  try {
    const res = await couponApi.available()
    available.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function loadMine() {
  loading.value = true
  try {
    const res = await couponApi.mine(mineStatus.value)
    mine.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function handleReceive(coupon) {
  await couponApi.receive(coupon.id)
  ElMessage.success('领取成功')
  loadAvailable()
}

function handleTabChange(name) {
  if (name === 'available') {
    loadAvailable()
  } else {
    loadMine()
  }
}

onMounted(loadAvailable)
</script>

<style scoped>
.page {
  max-width: 1180px;
  margin: 24px auto;
  padding: 0 16px;
}
.coupon-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}
.coupon-card {
  display: flex;
  border: 1px solid #f2d1d1;
  border-radius: 8px;
  overflow: hidden;
}
.coupon-left {
  width: 130px;
  background: #fef0f0;
  color: #f56c6c;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 16px 0;
}
.coupon-discount {
  font-size: 22px;
  font-weight: 700;
}
.coupon-threshold {
  font-size: 12px;
  margin-top: 4px;
}
.coupon-right {
  flex: 1;
  padding: 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  justify-content: center;
}
.coupon-name {
  font-weight: 600;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}
.muted {
  color: #909399;
  font-size: 12px;
}
</style>
