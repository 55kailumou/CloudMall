<template>
  <div>
    <BuyerNav ref="navRef" />
    <div class="page">
      <el-card>
        <template #header>
          <div class="card-header">
            <strong>我的购物车</strong>
            <span class="hint">勾选商品后点击「去结算」进入结算确认页</span>
          </div>
        </template>

        <el-empty v-if="!loading && items.length === 0" description="购物车还是空的，去商城挑选商品吧">
          <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
        </el-empty>

        <el-table v-loading="loading" v-if="items.length > 0" :data="items" style="width: 100%;">
          <el-table-column width="52">
            <template #header>
              <el-checkbox :model-value="allChecked" @change="handleCheckAll" />
            </template>
            <template #default="{ row }">
              <el-checkbox :model-value="row.checked === 1" @change="(value) => handleCheckOne(row, value)" />
            </template>
          </el-table-column>
          <el-table-column label="商品" min-width="260">
            <template #default="{ row }">
              <div class="product-cell">
                <img v-if="row.productImage" :src="row.productImage" class="thumb" @error="(e) => (e.target.style.display = 'none')" />
                <div>
                  <div class="product-name">{{ row.productName || `商品 #${row.productId}` }}</div>
                  <el-tag v-if="!row.available" type="danger" size="small">已下架或库存不足</el-tag>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="单价" width="120">
            <template #default="{ row }">{{ formatMoney(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="数量" width="170">
            <template #default="{ row }">
              <el-input-number
                :model-value="row.quantity"
                :min="1"
                :max="row.stock && row.stock > 0 ? row.stock : 99"
                size="small"
                @change="(value) => handleQuantity(row, value)"
              />
            </template>
          </el-table-column>
          <el-table-column label="小计" width="120">
            <template #default="{ row }">
              <span class="amount">{{ formatMoney(row.subtotal) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button type="danger" text @click="handleRemove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div v-if="items.length > 0" class="cart-footer">
          <div class="summary">
            已选 <strong>{{ checkedItems.length }}</strong> 件，合计：
            <span class="amount total">{{ formatMoney(totalAmount) }}</span>
          </div>
          <el-button type="primary" size="large" :disabled="checkedItems.length === 0" @click="goCheckout">
            去结算
          </el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import BuyerNav from '@/components/BuyerNav.vue'
import { cartApi } from '@/api/order'
import { formatMoney } from '@/utils/format'

const router = useRouter()
const navRef = ref(null)
const loading = ref(false)
const items = ref([])

const checkedItems = computed(() => items.value.filter((item) => item.checked === 1))
const allChecked = computed(() => items.value.length > 0 && checkedItems.value.length === items.value.length)
const totalAmount = computed(() => checkedItems.value.reduce((sum, item) => sum + Number(item.subtotal || 0), 0))

async function loadCart() {
  loading.value = true
  try {
    const res = await cartApi.list()
    items.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function handleCheckOne(row, checked) {
  await cartApi.setChecked(row.id, checked)
  row.checked = checked ? 1 : 0
  navRef.value?.loadCartCount()
}

async function handleCheckAll(checked) {
  await cartApi.setAllChecked(checked)
  items.value.forEach((item) => {
    item.checked = checked ? 1 : 0
  })
}

async function handleQuantity(row, quantity) {
  if (!quantity) {
    return
  }
  try {
    const res = await cartApi.updateQuantity(row.id, quantity)
    Object.assign(row, res.data)
  } catch (e) {
    loadCart()
  }
}

async function handleRemove(row) {
  await ElMessageBox.confirm(`确认从购物车删除「${row.productName || '该商品'}」？`, '提示', { type: 'warning' })
  await cartApi.remove(row.id)
  ElMessage.success('已删除')
  await loadCart()
  navRef.value?.loadCartCount()
}

function goCheckout() {
  const ids = checkedItems.value.map((item) => item.id)
  router.push({ path: '/checkout', query: { cartItemIds: ids.join(',') } })
}

onMounted(loadCart)
</script>

<style scoped>
.page {
  max-width: 1180px;
  margin: 24px auto;
  padding: 0 16px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.hint {
  color: #909399;
  font-size: 13px;
}
.product-cell {
  display: flex;
  gap: 12px;
  align-items: center;
}
.thumb {
  width: 56px;
  height: 56px;
  border-radius: 6px;
  object-fit: cover;
  background: #f2f3f5;
}
.product-name {
  font-weight: 500;
  margin-bottom: 4px;
}
.amount {
  color: #f56c6c;
  font-weight: 600;
}
.cart-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}
.total {
  font-size: 20px;
}
</style>
