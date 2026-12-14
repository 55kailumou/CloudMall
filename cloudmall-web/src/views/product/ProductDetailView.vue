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
    <section v-if="loading" class="glass-panel detail-hero">
      <el-skeleton animated :rows="8" />
    </section>

    <!-- 未找到或加载失败 -->
    <section v-else-if="!product" class="glass-panel empty-panel">
      <el-empty description="该商品已下架或不存在">
        <el-button type="primary" @click="goBackToMall">返回商城首页</el-button>
      </el-empty>
    </section>

    <!-- 商品详情主体 -->
    <template v-else>
      <section class="glass-panel detail-hero">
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
              <el-icon class="fallback-icon"><Goods /></el-icon>
              <span class="fallback-title">{{ product.name }}</span>
              <span class="fallback-sub">{{ product.categoryName || 'CloudMall 甄选商品' }}</span>
            </div>
          </div>
        </div>

        <div class="hero-info-col">
          <div class="info-tags">
            <span v-if="product.categoryName" class="glass-pill cat-tag">
              {{ product.categoryName }}
            </span>
            <el-tag
              :type="(product.stock ?? 0) > 0 ? 'success' : 'danger'"
              effect="light"
              round
            >
              {{ (product.stock ?? 0) > 0 ? (product.statusDesc || '现货在售') : '暂时缺货' }}
            </el-tag>
          </div>

          <h1 class="detail-title">{{ product.name }}</h1>
          <p class="detail-subtitle">{{ product.subtitle || '云端严选品质保障，微服务架构极速响应' }}</p>

          <div class="price-banner">
            <span class="price-label">CloudMall 商城价</span>
            <div class="price-value">
              <span class="price-currency">¥</span>
              <span class="price-amount">{{ formatPrice(product.price) }}</span>
            </div>
          </div>

          <!-- 库存 / 销量玻璃指标条 -->
          <div class="metrics-strip">
            <div class="glass-card metric-item">
              <span class="metric-label">实时库存</span>
              <strong class="metric-val" :class="{ 'is-empty': (product.stock ?? 0) <= 0 }">
                {{ product.stock ?? 0 }} 件
              </strong>
            </div>
            <div class="glass-card metric-item">
              <span class="metric-label">累计销量</span>
              <strong class="metric-val">{{ product.sales ?? 0 }} 件</strong>
            </div>
            <div class="glass-card metric-item">
              <span class="metric-label">商品编号</span>
              <strong class="metric-val">#{{ product.id }}</strong>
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
              class="cta-btn"
              :disabled="!product.stock || product.stock <= 0"
              @click="handleTradePlaceholder('加入购物车')"
            >
              <el-icon aria-hidden="true"><ShoppingCart /></el-icon>
              <span>加入购物车</span>
            </el-button>

            <el-button
              size="large"
              class="cta-btn secondary-cta"
              :disabled="!product.stock || product.stock <= 0"
              @click="handleTradePlaceholder('立即结算')"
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
      </section>

      <!-- 商品详情描述 -->
      <section class="glass-panel description-panel" aria-labelledby="desc-heading">
        <h2 id="desc-heading" class="section-title">商品详情介绍</h2>
        <div class="description-content">
          {{ product.description || '商家暂未补充更多文字详情，您可点击上方“提交售前咨询工单”联系在线客服了解更多参数与服务信息。' }}
        </div>

        <div class="service-guarantees">
          <div class="glass-card guarantee-item">
            <el-icon aria-hidden="true"><CircleCheck /></el-icon>
            <span>CloudMall 品质严选</span>
          </div>
          <div class="glass-card guarantee-item">
            <el-icon aria-hidden="true"><Van /></el-icon>
            <span>多地云仓极速发货</span>
          </div>
          <div class="glass-card guarantee-item">
            <el-icon aria-hidden="true"><Service /></el-icon>
            <span>专属工单全流程售后</span>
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
  ChatDotRound,
  CircleCheck,
  Goods,
  Service,
  ShoppingCart,
  Van,
  Wallet
} from '@element-plus/icons-vue'
import { getProductDetail } from '@/api/product'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const product = ref(null)
const imageBroken = ref(false)
const quantity = ref(1)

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

const handleTradePlaceholder = (actionName) => {
  ElMessage.info(`${actionName}（数量 ${quantity.value}）：购物车与下单交易由成员 B 微服务联调接入`)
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
  gap: 20px;
}

.detail-topbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 9px 18px;
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
  background: var(--glass-bg, rgba(255, 255, 255, 0.68));
  color: var(--glass-text-primary, #0f172a);
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s ease, color 0.2s ease;
}

.back-btn:hover {
  transform: translateY(-1px);
  color: var(--glass-accent, #2563eb);
}

.back-btn:focus-visible,
.consult-link:focus-visible,
.crumb-link:focus-visible {
  outline: 2px solid var(--glass-accent, #2563eb);
  outline-offset: 2px;
}

.breadcrumb-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.crumb-link {
  color: var(--glass-accent, #2563eb);
  text-decoration: none;
  font-weight: 500;
}

.crumb-current {
  color: var(--glass-text-primary, #0f172a);
  font-weight: 600;
}

.detail-hero {
  padding: 28px;
  border-radius: 24px;
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr);
  gap: 32px;
  align-items: start;
}

.media-frame {
  aspect-ratio: 4 / 3;
  inline-size: 100%;
  border-radius: 20px;
  overflow: clip;
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.82));
  background: rgba(255, 255, 255, 0.55);
  box-shadow: 0 12px 28px rgba(31, 45, 90, 0.08);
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
  gap: 10px;
  padding: 24px;
  text-align: center;
  background: linear-gradient(135deg, #dbeafe 0%, #cffafe 50%, #e0e7ff 100%);
  color: #1e3a8a;
}

.fallback-icon {
  font-size: 3.25rem;
  opacity: 0.72;
}

.fallback-title {
  font-size: 1.125rem;
  font-weight: 700;
}

.fallback-sub {
  font-size: 0.875rem;
  opacity: 0.75;
}

.hero-info-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-inline-size: 0;
}

.info-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.cat-tag {
  padding: 5px 14px;
  font-size: 0.8125rem;
  font-weight: 700;
  color: var(--glass-accent, #2563eb);
}

.detail-title {
  margin: 0;
  font-size: clamp(1.375rem, 2.2vw, 1.875rem);
  font-weight: 800;
  line-height: 1.3;
  color: var(--glass-text-primary, #0f172a);
}

.detail-subtitle {
  margin: 0;
  font-size: 0.9375rem;
  line-height: 1.6;
  color: var(--glass-text-secondary, #475569);
}

.price-banner {
  padding: 16px 20px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(255, 241, 242, 0.82) 0%, rgba(255, 255, 255, 0.74) 100%);
  border: 1px solid rgba(251, 113, 133, 0.28);
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
}

.price-label {
  font-size: 0.875rem;
  font-weight: 600;
  color: #9f1239;
}

.price-value {
  color: var(--glass-price, #e11d48);
  font-weight: 800;
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
}

.price-currency {
  font-size: 1.125rem;
}

.price-amount {
  font-size: 2rem;
  letter-spacing: -0.02em;
}

.metrics-strip {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.metric-item {
  padding: 12px 14px;
  border-radius: 14px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric-label {
  font-size: 0.75rem;
  color: var(--glass-text-secondary, #475569);
}

.metric-val {
  font-size: 1rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
}

.metric-val.is-empty {
  color: var(--glass-price, #e11d48);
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
  color: var(--glass-text-primary, #0f172a);
}

.stock-hint {
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #475569);
}

.action-buttons {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-block-start: 4px;
}

.cta-btn {
  flex: 1 1 160px;
  min-block-size: 46px;
  border-radius: 14px;
  font-size: 0.9375rem;
  font-weight: 700;
}

.secondary-cta {
  background: rgba(255, 255, 255, 0.78);
  border-color: rgba(37, 99, 235, 0.35);
  color: var(--glass-accent, #2563eb);
}

.secondary-cta:hover {
  background: rgba(255, 255, 255, 0.96);
}

.consult-bar {
  margin-block-start: 4px;
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.56);
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.consult-text {
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.consult-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 14px;
  text-decoration: none;
  color: var(--glass-accent, #2563eb);
  font-size: 0.875rem;
  font-weight: 600;
}

.description-panel {
  padding: 26px 28px;
  border-radius: 24px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.section-title {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
}

.description-content {
  font-size: 0.9375rem;
  line-height: 1.85;
  color: var(--glass-text-secondary, #475569);
  white-space: pre-line;
}

.service-guarantees {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
  padding-block-start: 10px;
  border-block-start: 1px solid rgba(148, 163, 184, 0.24);
}

.guarantee-item {
  padding: 12px 16px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--glass-text-primary, #0f172a);
}

.guarantee-item :deep(.el-icon) {
  color: var(--glass-accent, #2563eb);
  font-size: 1.125rem;
}

.empty-panel {
  padding: 48px 24px;
  border-radius: 22px;
}

@media (max-width: 860px) {
  .detail-hero {
    grid-template-columns: 1fr;
    padding: 20px;
    gap: 22px;
  }
}

@media (max-width: 520px) {
  .metrics-strip {
    grid-template-columns: 1fr;
  }
}

@media (prefers-reduced-motion: reduce) {
  .back-btn {
    transition: none;
  }
}
</style>
