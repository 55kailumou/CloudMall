<template>
  <div>
    <BuyerNav />
    <div class="page">
      <el-card>
        <template #header><strong>结算确认</strong></template>

        <el-alert
          v-if="addressFallback"
          type="warning"
          :closable="false"
          title="未能加载收货地址（地址服务可能未启动）"
          description="可手动填写地址ID后刷新预览；正式联调时由成员A的地址簿接口提供数据。"
          style="margin-bottom: 16px;"
        />

        <div class="section-title">收货地址</div>
        <div v-if="addresses.length > 0" class="address-list">
          <div
            v-for="address in addresses"
            :key="address.id"
            class="address-item"
            :class="{ active: address.id === addressId }"
            @click="selectAddress(address.id)"
          >
            <div><strong>{{ address.receiverName }}</strong> {{ address.receiverPhone }}</div>
            <div class="address-detail">{{ address.provinceCityArea }} {{ address.detailAddress }}</div>
          </div>
        </div>
        <div v-else class="manual-address">
          <el-input v-model="manualAddressId" placeholder="手动输入收货地址ID" style="width: 240px;" />
          <el-button @click="selectAddress(Number(manualAddressId))">使用该地址</el-button>
        </div>

        <div class="section-title">商品清单</div>
        <el-table v-loading="loading" :data="previewItems" style="width: 100%;">
          <el-table-column label="商品" min-width="240">
            <template #default="{ row }">{{ row.productName || `商品 #${row.productId}` }}</template>
          </el-table-column>
          <el-table-column label="单价" width="120">
            <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="数量" width="90">
            <template #default="{ row }">{{ row.quantity }}</template>
          </el-table-column>
          <el-table-column label="小计" width="120">
            <template #default="{ row }">{{ formatMoney(row.subtotal) }}</template>
          </el-table-column>
        </el-table>

        <div class="section-title">优惠券</div>
        <el-select v-model="selectedCouponRecordId" placeholder="不使用优惠券" clearable style="width: 360px;">
          <el-option
            v-for="coupon in usableCoupons"
            :key="coupon.id"
            :label="`${coupon.couponName}（满${coupon.thresholdAmount}减${coupon.discountAmount}）`"
            :value="coupon.id"
          />
        </el-select>
        <div v-if="usableCoupons.length === 0" class="hint" style="margin-top: 8px;">
          暂无可用优惠券，可前往「优惠券」中心领取
        </div>

        <div class="pay-summary">
          <div>商品总额：{{ formatMoney(totalAmount) }}</div>
          <div>优惠金额：-{{ formatMoney(discountAmount) }}</div>
          <div class="pay-amount">应付金额：<span>{{ formatMoney(payAmount) }}</span></div>
          <el-button type="primary" size="large" :loading="submitting" @click="submitOrder">提交订单</el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import BuyerNav from '@/components/BuyerNav.vue'
import request from '@/utils/request'
import { orderApi } from '@/api/order'
import { couponApi } from '@/api/operation'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const addressFallback = ref(false)
const addresses = ref([])
const addressId = ref(null)
const manualAddressId = ref('')
const previewItems = ref([])
const totalAmount = ref(0)
const myCoupons = ref([])
const selectedCouponRecordId = ref(null)

const cartItemIds = computed(() => {
  const raw = route.query.cartItemIds
  if (!raw) {
    return []
  }
  return String(raw).split(',').filter(Boolean).map(Number)
})

const usableCoupons = computed(() =>
  myCoupons.value.filter((coupon) => Number(coupon.thresholdAmount) <= Number(totalAmount.value))
)

const selectedCoupon = computed(() => myCoupons.value.find((c) => c.id === selectedCouponRecordId.value))

const discountAmount = computed(() => {
  const discount = Number(selectedCoupon.value?.discountAmount || 0)
  return Math.min(discount, Number(totalAmount.value))
})

const payAmount = computed(() => Math.max(Number(totalAmount.value) - discountAmount.value, 0))

async function loadAddresses() {
  try {
    const res = await request.get('/user/addresses')
    addresses.value = res.data || []
    addressFallback.value = addresses.value.length === 0
    if (addresses.value.length > 0) {
      addressId.value = addresses.value.find((a) => a.isDefault === 1)?.id || addresses.value[0].id
    }
  } catch (e) {
    addressFallback.value = true
  }
}

async function loadCoupons() {
  try {
    const res = await couponApi.mine(0)
    myCoupons.value = res.data || []
  } catch (e) {
    myCoupons.value = []
  }
}

async function loadPreview() {
  if (!addressId.value) {
    return
  }
  loading.value = true
  try {
    const res = await orderApi.preview(addressId.value, cartItemIds.value)
    previewItems.value = res.data?.items || []
    totalAmount.value = res.data?.totalAmount || 0
    if (selectedCouponRecordId.value && !usableCoupons.value.some((c) => c.id === selectedCouponRecordId.value)) {
      selectedCouponRecordId.value = null
    }
  } finally {
    loading.value = false
  }
}

function selectAddress(id) {
  if (!id) {
    return
  }
  addressId.value = id
  loadPreview()
}

async function submitOrder() {
  if (!addressId.value) {
    ElMessage.warning('请选择收货地址')
    return
  }
  submitting.value = true
  try {
    const res = await orderApi.create({
      addressId: addressId.value,
      couponRecordId: selectedCouponRecordId.value || undefined,
      cartItemIds: cartItemIds.value.length > 0 ? cartItemIds.value : undefined
    })
    ElMessage.success(`下单成功，订单号 ${res.data?.orderNo || ''}`)
    router.push('/orders')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadAddresses(), loadCoupons()])
  await loadPreview()
})
</script>

<style scoped>
.page {
  max-width: 1180px;
  margin: 24px auto;
  padding: 0 16px;
}
.section-title {
  font-weight: 600;
  margin: 20px 0 12px;
}
.address-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.address-item {
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 12px 16px;
  cursor: pointer;
  min-width: 260px;
  transition: all 0.2s;
}
.address-item.active {
  border-color: #409eff;
  background: #ecf5ff;
}
.address-detail {
  color: #606266;
  font-size: 13px;
  margin-top: 6px;
}
.manual-address {
  display: flex;
  gap: 12px;
}
.pay-summary {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: flex-end;
}
.pay-amount {
  font-size: 18px;
  font-weight: 600;
}
.pay-amount span {
  color: #f56c6c;
  font-size: 24px;
}
.hint {
  color: #909399;
  font-size: 13px;
}
</style>
