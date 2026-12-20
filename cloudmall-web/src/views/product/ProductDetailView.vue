<template>
  <div class="glass-page-container detail-page">
    <!-- 顶部返回栏 -->
    <div class="detail-topbar">
      <button type="button" class="glass-pill back-btn" @click="goBackToMall">
        <el-icon aria-hidden="true"><ArrowLeft /></el-icon>
        <span>返回商城</span>
      </button>

      <nav v-if="product" class="breadcrumb-bar" aria-label="当前位置">
        <router-link to="/" class="crumb-link">商城首页</router-link>
        <span class="crumb-sep" aria-hidden="true">/</span>
        <span v-if="product.categoryName" class="crumb-text">{{ product.categoryName }}</span>
        <span v-if="product.categoryName" class="crumb-sep" aria-hidden="true">/</span>
        <span class="crumb-current" aria-current="page">{{ product.name }}</span>
      </nav>
    </div>

    <!-- 骨架屏加载态 -->
    <section v-if="loading" class="glass-panel detail-skeleton">
      <el-skeleton animated :rows="8" />
    </section>

    <!-- 未找到或加载失败 -->
    <section v-else-if="!product" class="glass-panel empty-panel">
      <el-empty description="该商品已下架或不存在">
        <el-button type="primary" @click="goBackToMall">返回商城首页</el-button>
      </el-empty>
    </section>

    <!-- 商品详情主体：Liquid Glass 液态玻璃核心展示卡 -->
    <template v-else>
      <LiquidGlass
        tag="section"
        class="detail-hero-lg"
        :corner-radius="24"
        :displacement-scale="46"
        :aberration-intensity="1.6"
        :blur-amount="3"
        :elasticity="0.08"
        :hover-scale="1.008"
      >
        <div class="detail-hero-grid">
          <div class="hero-media-col">
            <div class="media-frame">
              <img
                v-if="product.imageUrl && !imageBroken"
                :src="product.imageUrl"
                :alt="product.name"
                class="hero-img"
                @error="imageBroken = true"
              />
              <div v-else class="hero-img-fallback" aria-hidden="true">
                <span class="glass-icon-box glass-icon-box--neutral">
                  <el-icon :size="24"><Goods /></el-icon>
                </span>
                <span class="fallback-title">{{ product.name }}</span>
                <span class="fallback-sub">{{ product.categoryName || 'CloudMall 甄选商品' }}</span>
              </div>
            </div>
          </div>

          <div class="hero-info-col">
            <div class="info-tags">
              <span v-if="product.categoryName" class="cat-business-tag">
                {{ product.categoryName }}
              </span>
              <span
                class="stock-status-pill"
                :class="(product.stock ?? 0) > 0 ? 'is-available' : 'is-soldout'"
              >
                <span class="status-dot" aria-hidden="true" />
                {{ (product.stock ?? 0) > 0 ? (product.statusDesc || '现货在售') : '暂时缺货' }}
              </span>
            </div>

            <h1 class="detail-title">{{ product.name }}</h1>
            <p class="detail-subtitle">{{ product.subtitle || '云端严选品质保障，微服务架构极速响应' }}</p>

            <div class="price-banner">
              <div class="price-label-group">
                <span class="price-label">CloudMall 商城价</span>
                <span class="sku-id-text">商品编号 #{{ product.id }}</span>
              </div>
              <div class="price-value">
                <span class="price-currency">¥</span>
                <span class="price-amount">{{ formatPrice(product.price) }}</span>
              </div>
            </div>

            <!-- 库存 / 销量 / 服务保障 3 个带 44×44 白瓷玻璃图标方块的指标小卡 -->
            <div class="metrics-strip">
              <div class="glass-card metric-item">
                <span class="glass-icon-box glass-icon-box--cyan" aria-hidden="true">
                  <el-icon :size="20"><Box /></el-icon>
                </span>
                <div class="metric-copy">
                  <span class="metric-label">实时库存</span>
                  <strong class="metric-val" :class="{ 'is-empty': (product.stock ?? 0) <= 0 }">
                    {{ product.stock ?? 0 }} 件
                  </strong>
                </div>
              </div>

              <div class="glass-card metric-item">
                <span class="glass-icon-box glass-icon-box--indigo" aria-hidden="true">
                  <el-icon :size="20"><TrendCharts /></el-icon>
                </span>
                <div class="metric-copy">
                  <span class="metric-label">累计销量</span>
                  <strong class="metric-val">{{ product.sales ?? 0 }} 件</strong>
                </div>
              </div>

              <div class="glass-card metric-item">
                <span class="glass-icon-box glass-icon-box--emerald" aria-hidden="true">
                  <el-icon :size="20"><CircleCheck /></el-icon>
                </span>
                <div class="metric-copy">
                  <span class="metric-label">服务保障</span>
                  <strong class="metric-val">云仓直发</strong>
                </div>
              </div>
            </div>

            <!-- 购买数量选择 -->
            <div class="quantity-row">
              <label for="buy-quantity" class="quantity-label">购买数量</label>
              <el-input-number
                id="buy-quantity"
                v-model="quantity"
                :min="1"
                :max="Math.max(1, product.stock || 1)"
                :disabled="!product.stock || product.stock <= 0"
                size="large"
              />
              <span class="stock-hint">
                {{ (product.stock ?? 0) > 0 ? `最多可选 ${product.stock} 件` : '当前暂无库存' }}
              </span>
            </div>

            <!-- 操作按钮组 -->
            <div class="action-buttons">
              <el-button
                type="primary"
                size="large"
                class="cta-btn glass-btn-primary"
                :loading="addingCart"
                :disabled="!product.stock || product.stock <= 0 || buyingNow"
                @click="handleAddToCart"
              >
                <el-icon aria-hidden="true"><ShoppingCart /></el-icon>
                <span>加入购物车</span>
              </el-button>

              <el-button
                size="large"
                class="cta-btn glass-btn-secondary"
                :loading="buyingNow"
                :disabled="!product.stock || product.stock <= 0 || addingCart"
                @click="handleBuyNow"
              >
                <el-icon aria-hidden="true"><Wallet /></el-icon>
                <span>立即结算</span>
              </el-button>
            </div>

            <div class="consult-bar">
              <span class="consult-text">对商品规格、库存或配送有疑问？</span>
              <router-link
                :to="{ path: '/tickets', query: { consultProduct: product.name } }"
                class="glass-pill consult-link"
              >
                <el-icon aria-hidden="true"><ChatDotRound /></el-icon>
                <span>提交售前咨询工单</span>
              </router-link>
            </div>
          </div>
        </div>
      </LiquidGlass>

      <!-- 商品详情描述 -->
      <section class="glass-panel description-panel" aria-labelledby="desc-heading">
        <h2 id="desc-heading" class="section-title">商品详情介绍</h2>
        <div class="description-content">
          {{ product.description || '商家暂未补充更多文字详情，您可点击上方“提交售前咨询工单”联系在线客服了解更多参数与服务信息。' }}
        </div>

        <div class="service-guarantees">
          <div class="glass-card guarantee-item">
            <span class="glass-icon-box glass-icon-box--cyan" aria-hidden="true">
              <el-icon :size="20"><CircleCheck /></el-icon>
            </span>
            <div class="guarantee-copy">
              <strong>CloudMall 品质严选</strong>
              <span>官方正品直供与严格质检</span>
            </div>
          </div>

          <div class="glass-card guarantee-item">
            <span class="glass-icon-box glass-icon-box--indigo" aria-hidden="true">
              <el-icon :size="20"><Van /></el-icon>
            </span>
            <div class="guarantee-copy">
              <strong>多地云仓极速发货</strong>
              <span>智能调度就近配送次日达</span>
            </div>
          </div>

          <div class="glass-card guarantee-item">
            <span class="glass-icon-box glass-icon-box--emerald" aria-hidden="true">
              <el-icon :size="20"><Service /></el-icon>
            </span>
            <div class="guarantee-copy">
              <strong>专属工单全流程售后</strong>
              <span>在线客服响应与状态透明追踪</span>
            </div>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  Box,
  ChatDotRound,
  CircleCheck,
  Goods,
  Service,
  ShoppingCart,
  TrendCharts,
  Van,
  Wallet
} from '@element-plus/icons-vue'
import LiquidGlass from '@/components/LiquidGlass.vue'
import { cartApi } from '@/api/order'
import { getProductDetail } from '@/api/product'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const product = ref(null)
const imageBroken = ref(false)
const quantity = ref(1)
const addingCart = ref(false)
const buyingNow = ref(false)

const formatPrice = (val) => {
  const num = Number(val)
  if (Number.isNaN(num)) return '0.00'
  return num.toFixed(2)
}

const fetchDetail = async (id) => {
  if (!id) return
  loading.value = true
  imageBroken.value = false
  quantity.value = 1
  try {
    const res = await getProductDetail(id)
    product.value = res.data || null
  } catch {
    product.value = null
  } finally {
    loading.value = false
  }
}

const goBackToMall = () => {
  router.push('/')
}

const handleAddToCart = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.info('请先登录后再加入购物车')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!product.value) return
  addingCart.value = true
  try {
    await cartApi.add({ productId: product.value.id, quantity: quantity.value })
    window.dispatchEvent(new CustomEvent('cloudmall:cart-updated'))
    ElMessage.success('已加入购物车')
  } catch {
    // 错误已由 axios 响应拦截器统一提示
  } finally {
    addingCart.value = false
  }
}

const handleBuyNow = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.info('请先登录后再结算')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (!product.value) return
  buyingNow.value = true
  try {
    await cartApi.add({ productId: product.value.id, quantity: quantity.value })
    window.dispatchEvent(new CustomEvent('cloudmall:cart-updated'))
    const listRes = await cartApi.list()
    const items = Array.isArray(listRes.data) ? listRes.data : []
    const matched = items.find((item) => Number(item.productId) === Number(product.value.id))
    if (matched?.id) {
      await router.push({ path: '/checkout', query: { cartItemIds: String(matched.id) } })
    } else {
      await router.push('/cart')
    }
  } catch {
    // 错误已由 axios 响应拦截器统一提示
  } finally {
    buyingNow.value = false
  }
}

watch(
  () => route.params.id,
  (newId) => {
    if (newId) fetchDetail(newId)
  }
)

onMounted(() => {
  fetchDetail(route.params.id)
})
</script>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 28px;
}

.detail-topbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 9px 18px;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
}

.back-btn:focus-visible,
.consult-link:focus-visible,
.crumb-link:focus-visible {
  outline: 2px solid var(--glass-accent, #111827);
  outline-offset: 2px;
}

.breadcrumb-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 0.875rem;
  color: var(--glass-text-muted, #6B7280);
}

.crumb-link {
  color: var(--glass-text-secondary, #4B5563);
  text-decoration: none;
  font-weight: 500;
}

.crumb-link:hover {
  color: var(--glass-text-primary, #111827);
  text-decoration: underline;
}

.crumb-current {
  color: var(--glass-text-primary, #111827);
  font-weight: 600;
}

.detail-skeleton {
  padding: 32px;
  border-radius: 24px;
}

.detail-hero-lg {
  display: block;
  inline-size: 100%;
}

.detail-hero-grid {
  padding: 32px;
  display: grid;
  grid-template-columns: minmax(0, 1.02fr) minmax(0, 1fr);
  gap: 34px;
  align-items: start;
}

.media-frame {
  position: relative;
  aspect-ratio: 4 / 3;
  inline-size: 100%;
  border-radius: 18px;
  overflow: clip;
  border: 1px solid rgba(15, 23, 42, 0.08);
  background: #F1F5F9;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.9), 0 14px 32px -12px rgba(15, 23, 42, 0.14);
}

.hero-img {
  display: block;
  inline-size: 100%;
  block-size: 100%;
  object-fit: cover;
}

.hero-img-fallback {
  inline-size: 100%;
  block-size: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 24px;
  text-align: center;
  background: linear-gradient(145deg, #F8FAFC 0%, #E5E7EB 100%);
  color: var(--glass-text-primary, #111827);
}

.fallback-title {
  font-size: 1.125rem;
  font-weight: 700;
}

.fallback-sub {
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.hero-info-col {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-inline-size: 0;
}

.info-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.cat-business-tag {
  padding: 5px 14px;
  border-radius: 9999px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
  background: rgba(15, 23, 42, 0.05);
  border: 1px solid rgba(15, 23, 42, 0.10);
}

.stock-status-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 5px 13px;
  border-radius: 9999px;
  font-size: 0.8125rem;
  font-weight: 600;
}

.stock-status-pill.is-available {
  color: #047857;
  background: rgba(4, 120, 87, 0.08);
  border: 1px solid rgba(4, 120, 87, 0.20);
}

.stock-status-pill.is-soldout {
  color: #B91C1C;
  background: rgba(185, 28, 28, 0.08);
  border: 1px solid rgba(185, 28, 28, 0.20);
}

.status-dot {
  inline-size: 7px;
  block-size: 7px;
  border-radius: 9999px;
  background: currentColor;
}

.detail-title {
  margin: 0;
  font-size: clamp(1.5rem, 2.4vw, 2rem);
  font-weight: 700;
  line-height: 1.28;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.detail-subtitle {
  margin: 0;
  font-size: 0.9375rem;
  line-height: 1.65;
  color: var(--glass-text-secondary, #4B5563);
}

.price-banner {
  padding: 18px 22px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.46) 0%, rgba(255, 255, 255, 0.20) 100%);
  border: 1px solid rgba(255, 255, 255, 0.68);
  box-shadow:
    inset 0 1.5px 2px rgba(255, 255, 255, 0.95),
    inset -1px -1.5px 3px rgba(15, 23, 42, 0.08),
    0 6px 18px -6px rgba(15, 23, 42, 0.07);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.price-label-group {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.price-label {
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
}

.sku-id-text {
  font-size: 0.75rem;
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-muted, #6B7280);
}

.price-value {
  color: var(--glass-price, #111827);
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  display: inline-flex;
  align-items: baseline;
  gap: 3px;
}

.price-currency {
  font-size: 1.25rem;
}

.price-amount {
  font-size: 2.25rem;
  letter-spacing: -0.03em;
  line-height: 1;
}

.metrics-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.metric-item {
  padding: 14px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.metric-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-inline-size: 0;
}

.metric-label {
  font-size: 0.75rem;
  color: var(--glass-text-muted, #6B7280);
}

.metric-val {
  font-size: 0.9375rem;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-primary, #111827);
  white-space: nowrap;
}

.metric-val.is-empty {
  color: #B91C1C;
}

.quantity-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  padding-block: 4px;
}

.quantity-label {
  font-size: 0.9375rem;
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
}

.stock-hint {
  font-size: 0.8125rem;
  color: var(--glass-text-muted, #6B7280);
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-block-start: 2px;
}

.cta-btn {
  flex: 1 1 170px;
  min-block-size: 48px;
  border-radius: 14px;
  font-size: 0.9375rem;
  font-weight: 700;
}

.consult-bar {
  margin-block-start: 4px;
  padding: 14px 18px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.40) 0%, rgba(255, 255, 255, 0.16) 100%);
  border: 1px solid rgba(255, 255, 255, 0.66);
  box-shadow: inset 0 1.5px 2px rgba(255, 255, 255, 0.92);
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.consult-text {
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.consult-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  text-decoration: none;
  color: var(--glass-text-primary, #111827);
  font-size: 0.875rem;
  font-weight: 600;
}

.description-panel {
  padding: 28px 32px;
  border-radius: 24px;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.section-title {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.description-content {
  font-size: 0.9375rem;
  line-height: 1.85;
  color: var(--glass-text-secondary, #4B5563);
  white-space: pre-line;
}

.service-guarantees {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
  gap: 24px;
  padding-block-start: 18px;
  border-block-start: 1px solid rgba(15, 23, 42, 0.08);
}

.guarantee-item {
  padding: 16px 18px;
  border-radius: 16px;
  display: flex;
  align-items: center;
  gap: 14px;
}

.guarantee-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.guarantee-copy strong {
  font-size: 0.9375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #111827);
}

.guarantee-copy span {
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #4B5563);
}

.empty-panel {
  padding: 52px 24px;
  border-radius: 24px;
}

@media (max-width: 980px) {
  .metrics-strip {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 860px) {
  .detail-hero-grid {
    grid-template-columns: 1fr;
    padding: 22px;
    gap: 24px;
  }

  .description-panel {
    padding: 22px;
  }
}
</style>
