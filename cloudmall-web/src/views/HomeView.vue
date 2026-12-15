<template>
  <div class="glass-page-container home-page">
    <!-- 极简白瓷商务 Hero 首屏 -->
    <section class="hero-stage" aria-labelledby="mall-hero-title">
      <div class="hero-header">
        <div class="hero-kicker-badge">
          <span class="kicker-dot" aria-hidden="true" />
          <span>CloudMall Enterprise · 微服务云购平台</span>
        </div>

        <h1 id="mall-hero-title" class="hero-title">
          <span class="hero-title-lead">纯粹视界，</span><span class="hero-title-accent">重塑云端精选购物体验</span>
        </h1>

        <p class="hero-subtitle">
          基于 Spring Cloud Alibaba 分布式微服务架构，实时汇聚品质好物、多维精准检索与全流程透明服务保障
        </p>

        <div class="hero-cta-row">
          <button
            type="button"
            class="glass-btn-primary hero-cta-btn"
            @click="scrollToCatalog"
          >
            <span>浏览全部商品</span>
            <el-icon aria-hidden="true"><ArrowDown /></el-icon>
          </button>

          <router-link
            :to="userStore.isLoggedIn ? '/profile' : '/login'"
            class="glass-btn-secondary hero-cta-btn"
          >
            <el-icon aria-hidden="true">
              <UserFilled v-if="userStore.isLoggedIn" />
              <Key v-else />
            </el-icon>
            <span>{{ userStore.isLoggedIn ? '进入个人中心' : '登录体验账号' }}</span>
          </router-link>
        </div>
      </div>

      <!-- 大尺寸 Liquid Glass 液态玻璃检索与实时状态控制台 -->
      <LiquidGlass
        class="console-lg-shell"
        :corner-radius="24"
        :displacement-scale="48"
        :aberration-intensity="1.6"
        :blur-amount="3"
        :elasticity="0.10"
        :hover-scale="1.008"
      >
        <div class="console-panel-inner">
          <!-- 3 枚极简白瓷指标卡 -->
          <div class="floating-metrics" aria-label="平台实时概览">
            <div class="metric-chip">
              <span class="glass-icon-box glass-icon-box--cyan" aria-hidden="true">
                <el-icon :size="20"><Goods /></el-icon>
              </span>
              <div class="metric-chip-copy">
                <span class="metric-chip-label">当前在售商品</span>
                <strong class="metric-chip-value" aria-live="polite">{{ total }} <small>件</small></strong>
              </div>
            </div>

            <div class="metric-chip">
              <span class="glass-icon-box glass-icon-box--indigo" aria-hidden="true">
                <el-icon :size="20"><CollectionTag /></el-icon>
              </span>
              <div class="metric-chip-copy">
                <span class="metric-chip-label">精选商品分类</span>
                <strong class="metric-chip-value">{{ categories.length }} <small>个频道</small></strong>
              </div>
            </div>

            <div class="metric-chip">
              <span class="glass-icon-box glass-icon-box--emerald" aria-hidden="true">
                <el-icon :size="20"><Connection /></el-icon>
              </span>
              <div class="metric-chip-copy">
                <span class="metric-chip-label">网关 + 微服务集群</span>
                <strong class="metric-chip-status">
                  <span class="status-dot-live" aria-hidden="true" />
                  实时在线
                </strong>
              </div>
            </div>
          </div>

          <div class="console-divider" aria-hidden="true" />

          <!-- 集成商品搜索、价格区间与排序控件 -->
          <div role="search" aria-label="商品搜索与筛选">
            <form class="search-form" @submit.prevent="handleSearch">
              <div class="search-field keyword-field">
                <label for="mall-keyword" class="field-label">商品关键词</label>
                <el-input
                  id="mall-keyword"
                  v-model.trim="query.keyword"
                  placeholder="搜索商品名称、副标题或卖点..."
                  clearable
                  size="large"
                  @clear="handleSearch"
                  @keydown.enter="onKeywordEnter"
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><SearchIcon /></el-icon>
                  </template>
                </el-input>
              </div>

              <div class="search-field price-field">
                <label for="mall-min-price" class="field-label">价格区间（元）</label>
                <div class="price-inputs">
                  <el-input
                    id="mall-min-price"
                    v-model="query.minPrice"
                    placeholder="最低价"
                    inputmode="decimal"
                    clearable
                    size="large"
                    aria-label="最低价格"
                  >
                    <template #prefix>¥</template>
                  </el-input>
                  <span class="price-sep" aria-hidden="true">—</span>
                  <el-input
                    id="mall-max-price"
                    v-model="query.maxPrice"
                    placeholder="最高价"
                    inputmode="decimal"
                    clearable
                    size="large"
                    aria-label="最高价格"
                  >
                    <template #prefix>¥</template>
                  </el-input>
                </div>
              </div>

              <div class="search-field sort-field">
                <label for="mall-sort" class="field-label">排序方式</label>
                <el-select
                  id="mall-sort"
                  v-model="query.sort"
                  size="large"
                  class="sort-select"
                  @change="handleSearch"
                >
                  <el-option label="综合推荐" value="default" />
                  <el-option label="销量优先" value="sales" />
                  <el-option label="价格升序" value="price_asc" />
                  <el-option label="价格降序" value="price_desc" />
                </el-select>
              </div>

              <div class="search-actions">
                <el-button type="primary" native-type="submit" size="large" :loading="loading">
                  <el-icon aria-hidden="true"><SearchIcon /></el-icon>
                  <span>筛选商品</span>
                </el-button>
                <el-button native-type="button" size="large" @click="handleReset">
                  重置
                </el-button>
              </div>
            </form>
          </div>
        </div>
      </LiquidGlass>
    </section>

    <!-- 精选商品区锚点与横向极简黑白分类胶囊条 -->
    <section id="mall-catalog" class="catalog-section" aria-label="商品精选与分类">
      <nav class="category-bar" aria-label="商品分类筛选">
        <button
          type="button"
          class="glass-pill category-pill"
          :class="{ 'is-active': query.categoryId === null }"
          :aria-pressed="query.categoryId === null"
          @click="selectCategory(null)"
        >
          全部商品
        </button>
        <button
          v-for="cat in categories"
          :key="cat.id"
          type="button"
          class="glass-pill category-pill"
          :class="{ 'is-active': query.categoryId === cat.id }"
          :aria-pressed="query.categoryId === cat.id"
          @click="selectCategory(cat.id)"
        >
          {{ cat.name }}
        </button>
      </nav>

      <!-- 骨架屏加载态 -->
      <div v-if="loading" class="product-grid" aria-label="正在加载商品列表">
        <div v-for="n in 8" :key="n" class="glass-card skeleton-card">
          <el-skeleton animated>
            <template #template>
              <el-skeleton-item variant="image" class="skeleton-img" />
              <div class="skeleton-body">
                <el-skeleton-item variant="h3" style="width: 72%; margin-bottom: 10px" />
                <el-skeleton-item variant="text" style="width: 92%; margin-bottom: 16px" />
                <div class="skeleton-footer">
                  <el-skeleton-item variant="text" style="width: 34%" />
                  <el-skeleton-item variant="text" style="width: 38%" />
                </div>
              </div>
            </template>
          </el-skeleton>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-else-if="products.length === 0" class="glass-panel empty-panel">
        <el-empty description="未找到符合条件的商品，试试调整关键词或价格区间吧">
          <el-button type="primary" @click="handleReset">查看全部商品</el-button>
        </el-empty>
      </div>

      <!-- 响应式白瓷玻璃商品卡片网格 -->
      <div v-else class="product-grid" aria-label="商品列表">
        <article v-for="item in products" :key="item.id" class="glass-card product-card">
          <router-link :to="`/product/${item.id}`" class="product-link">
            <div class="product-media">
              <img
                v-if="item.imageUrl && !brokenImageIds.has(item.id)"
                :src="item.imageUrl"
                :alt="item.name"
                loading="eager"
                decoding="async"
                class="product-img"
                @error="markImageBroken(item.id)"
              />
              <div
                v-else
                class="product-img-fallback"
                :style="{ background: getPlaceholderGradient(item.id) }"
                aria-hidden="true"
              >
                <span class="glass-icon-box glass-icon-box--neutral fallback-icon-box">
                  <el-icon :size="22"><Goods /></el-icon>
                </span>
                <span class="fallback-name">{{ item.categoryName || 'CloudMall 甄选' }}</span>
              </div>

              <span v-if="item.categoryName" class="category-badge">
                {{ item.categoryName }}
              </span>
              <span v-if="(item.stock ?? 0) <= 0" class="stock-overlay-badge">
                暂时缺货
              </span>
            </div>

            <div class="product-body">
              <h2 class="product-name">{{ item.name }}</h2>
              <p class="product-subtitle">{{ item.subtitle || '云端严选品质好物，支持售后保障' }}</p>

              <div class="product-meta">
                <div class="price-box">
                  <span class="price-symbol">¥</span>
                  <span class="price-num">{{ formatPrice(item.price) }}</span>
                </div>
                <div class="badge-group">
                  <span class="meta-pill">已售 {{ item.sales ?? 0 }}</span>
                  <span
                    class="meta-pill stock-pill"
                    :class="{ 'is-low': (item.stock ?? 0) <= 5 }"
                  >
                    库存 {{ item.stock ?? 0 }}
                  </span>
                </div>
              </div>
            </div>
          </router-link>
        </article>
      </div>
    </section>

    <!-- 底部白瓷玻璃分页栏 -->
    <div v-if="total > 0" class="glass-panel pagination-panel">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[8, 12, 16, 24]"
        background
        layout="total, sizes, prev, pager, next"
        @size-change="handleSizeChange"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ArrowDown,
  CollectionTag,
  Connection,
  Goods,
  Key,
  Search as SearchIcon,
  UserFilled
} from '@element-plus/icons-vue'
import LiquidGlass from '@/components/LiquidGlass.vue'
import { listCategories, searchProducts } from '@/api/product'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const categories = ref([])
const products = ref([])
const total = ref(0)
const loading = ref(false)
const brokenImageIds = reactive(new Set())

const query = reactive({
  pageNum: 1,
  pageSize: 12,
  categoryId: null,
  keyword: '',
  minPrice: '',
  maxPrice: '',
  sort: 'default'
})

const placeholderGradients = [
  'linear-gradient(145deg, #F8FAFC 0%, #EEF2F6 100%)',
  'linear-gradient(145deg, #F9FAFB 0%, #E5E7EB 100%)',
  'linear-gradient(145deg, #F4F6F9 0%, #E2E8F0 100%)',
  'linear-gradient(145deg, #FAFAFB 0%, #EBEFF4 100%)'
]

const getPlaceholderGradient = (id) => {
  const index = Math.abs(Number(id) || 0) % placeholderGradients.length
  return placeholderGradients[index]
}

const markImageBroken = (id) => {
  brokenImageIds.add(id)
}

const scrollToCatalog = () => {
  const target = document.getElementById('mall-catalog')
  if (target) {
    target.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}

const formatPrice = (val) => {
  const num = Number(val)
  if (Number.isNaN(num)) return '0.00'
  return num.toFixed(2)
}

const parseOptionalPrice = (raw) => {
  if (raw === '' || raw === null || raw === undefined) return undefined
  const num = Number(raw)
  if (Number.isNaN(num) || num < 0) return NaN
  return num
}

const fetchCategories = async () => {
  try {
    const res = await listCategories()
    categories.value = Array.isArray(res.data) ? res.data : []
  } catch {
    categories.value = []
  }
}

const fetchProducts = async () => {
  const minP = parseOptionalPrice(query.minPrice)
  const maxP = parseOptionalPrice(query.maxPrice)
  if (Number.isNaN(minP) || Number.isNaN(maxP)) {
    ElMessage.warning('请输入有效的非负数字价格')
    return
  }
  if (minP !== undefined && maxP !== undefined && minP > maxP) {
    ElMessage.warning('最低价不能高于最高价')
    return
  }

  loading.value = true
  try {
    const params = {
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      sort: query.sort
    }
    if (query.categoryId !== null) params.categoryId = query.categoryId
    if (query.keyword) params.keyword = query.keyword
    if (minP !== undefined) params.minPrice = minP
    if (maxP !== undefined) params.maxPrice = maxP

    const res = await searchProducts(params)
    const pageData = res.data || {}
    products.value = Array.isArray(pageData.records) ? pageData.records : []
    total.value = Number(pageData.total || 0)
  } catch {
    products.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const onKeywordEnter = (event) => {
  if (event.isComposing) return
  handleSearch()
}

const handleSearch = () => {
  query.pageNum = 1
  fetchProducts()
}

const handleReset = () => {
  query.pageNum = 1
  query.categoryId = null
  query.keyword = ''
  query.minPrice = ''
  query.maxPrice = ''
  query.sort = 'default'
  fetchProducts()
}

const selectCategory = (catId) => {
  query.categoryId = catId
  query.pageNum = 1
  fetchProducts()
}

const handleSizeChange = () => {
  query.pageNum = 1
  fetchProducts()
}

const handlePageChange = () => {
  fetchProducts()
}

onMounted(() => {
  fetchCategories()
  fetchProducts()
})
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 32px;
  padding-block-start: 12px;
}

/* ==================== 极简白瓷商务 Hero 首屏 ==================== */
.hero-stage {
  display: flex;
  flex-direction: column;
  gap: 28px;
}

.hero-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 18px;
  max-inline-size: 980px;
  margin-inline: auto;
  padding-block: 16px 4px;
}

.hero-kicker-badge {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 7px 18px;
  border-radius: 9999px;
  font-size: 0.8125rem;
  font-weight: 600;
  letter-spacing: 0.02em;
  color: var(--glass-text-secondary, #475569);
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.42) 0%, rgba(255, 255, 255, 0.16) 100%);
  border: 1px solid rgba(255, 255, 255, 0.72);
  -webkit-backdrop-filter: blur(6px) saturate(165%);
  backdrop-filter: blur(6px) saturate(165%);
  box-shadow:
    inset 0 1.5px 2px rgba(255, 255, 255, 0.94),
    inset -1px -1.5px 3px rgba(15, 23, 42, 0.08),
    0 6px 18px -6px rgba(15, 23, 42, 0.10);
  text-shadow: var(--glass-text-halo);
}

.kicker-dot {
  inline-size: 7px;
  block-size: 7px;
  border-radius: 9999px;
  background: #111827;
}

.hero-title {
  margin: 0;
  font-size: clamp(2.1rem, 3.5vw, 3.2rem);
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.03em;
  text-wrap: balance;
  color: var(--glass-text-primary, #111827);
}

.hero-title-lead {
  display: inline-block;
  white-space: nowrap;
  color: var(--glass-text-primary, #111827);
}

.hero-title-accent {
  display: inline-block;
  white-space: nowrap;
  background: linear-gradient(180deg, #111827 0%, #4B5563 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-subtitle {
  margin: 0;
  max-inline-size: 640px;
  font-size: clamp(0.95rem, 1.3vw, 1.0625rem);
  line-height: 1.7;
  color: var(--glass-text-secondary, #4B5563);
}

.hero-cta-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 14px;
  margin-block-start: 6px;
}

.hero-cta-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-block-size: 46px;
  padding: 0 26px;
  border-radius: 9999px;
  font-size: 0.9375rem;
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
}

/* ==================== Liquid Glass 检索与状态控制台 ==================== */
.console-lg-shell {
  display: block;
  inline-size: 100%;
}

.console-panel-inner {
  padding: 26px 28px 28px;
}

.floating-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 20px;
}

.metric-chip {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 15px 18px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.42) 0%, rgba(255, 255, 255, 0.18) 100%);
  border: 1px solid rgba(255, 255, 255, 0.66);
  box-shadow:
    inset 0 1.5px 2px rgba(255, 255, 255, 0.94),
    inset -1px -1.5px 3px rgba(15, 23, 42, 0.08),
    0 6px 18px -6px rgba(15, 23, 42, 0.08);
  transition:
    transform 340ms cubic-bezier(0.22, 1, 0.36, 1),
    background 300ms ease,
    box-shadow 340ms cubic-bezier(0.22, 1, 0.36, 1);
}

.metric-chip:hover {
  transform: translateY(-2px) scale(1.02);
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.58) 0%, rgba(255, 255, 255, 0.28) 100%);
  box-shadow:
    inset 0 2px 3px #FFFFFF,
    inset -1px -1.5px 3px rgba(15, 23, 42, 0.10),
    0 12px 26px -8px rgba(15, 23, 42, 0.13);
}

.metric-chip:active {
  transform: scale(0.99);
}

.metric-chip-copy {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-inline-size: 0;
}

.metric-chip-label {
  font-size: 0.75rem;
  font-weight: 500;
  color: var(--glass-text-muted, #6B7280);
}

.metric-chip-value {
  font-size: 1.375rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  line-height: 1.2;
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-primary, #111827);
}

.metric-chip-value small {
  font-size: 0.8125rem;
  font-weight: 500;
  color: var(--glass-text-secondary, #4B5563);
}

.metric-chip-status {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 1.0625rem;
  font-weight: 700;
  color: #047857;
}

.status-dot-live {
  inline-size: 8px;
  block-size: 8px;
  border-radius: 9999px;
  background: #059669;
  box-shadow: 0 0 0 3px rgba(5, 150, 105, 0.16);
}

.console-divider {
  block-size: 1px;
  margin-block: 22px;
  background: linear-gradient(90deg, transparent, rgba(15, 23, 42, 0.09), transparent);
}

.search-form {
  display: grid;
  grid-template-columns: minmax(220px, 1.8fr) minmax(210px, 1.3fr) minmax(150px, 0.9fr) auto;
  gap: 16px;
  align-items: end;
}

.search-field {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-inline-size: 0;
}

.field-label {
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
}

.price-inputs {
  display: flex;
  align-items: center;
  gap: 8px;
}

.price-sep {
  color: var(--glass-text-muted, #6B7280);
  flex-shrink: 0;
}

.sort-select {
  inline-size: 100%;
}

.search-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

/* ==================== 分类栏与白瓷商品卡片网格 ==================== */
.catalog-section {
  display: flex;
  flex-direction: column;
  gap: 24px;
  scroll-margin-top: 96px;
}

.category-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
}

.category-pill {
  padding: 9px 20px;
  font-size: 0.875rem;
  font-weight: 600;
  cursor: pointer;
}

.category-pill:focus-visible,
.product-link:focus-visible,
.hero-cta-btn:focus-visible {
  outline: 2px solid var(--glass-accent, #111827);
  outline-offset: 2px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(268px, 1fr));
  gap: 24px;
}

.product-card {
  border-radius: 16px;
  overflow: clip;
  display: flex;
  flex-direction: column;
}

.product-link {
  display: flex;
  flex-direction: column;
  block-size: 100%;
  text-decoration: none;
  color: inherit;
}

.product-media {
  position: relative;
  aspect-ratio: 4 / 3;
  inline-size: 100%;
  overflow: clip;
  background: #F1F5F9;
  border-block-end: 1px solid rgba(15, 23, 42, 0.06);
}

.product-img {
  display: block;
  inline-size: 100%;
  block-size: 100%;
  object-fit: cover;
  transition: transform 350ms cubic-bezier(0.22, 1, 0.36, 1);
}

.product-card:hover .product-img {
  transform: scale(1.04);
}

.product-img-fallback {
  inline-size: 100%;
  block-size: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 20px;
  text-align: center;
}

.fallback-name {
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
}

.category-badge {
  position: absolute;
  inset-block-start: 12px;
  inset-inline-start: 12px;
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-text-primary, #0F172A);
  text-shadow: var(--glass-text-halo);
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.62) 0%, rgba(255, 255, 255, 0.34) 100%);
  -webkit-backdrop-filter: blur(6px) saturate(165%);
  backdrop-filter: blur(6px) saturate(165%);
  border: 1px solid rgba(255, 255, 255, 0.76);
  box-shadow: inset 0 1.5px 2px rgba(255, 255, 255, 0.95), 0 4px 12px -4px rgba(15, 23, 42, 0.14);
}

.stock-overlay-badge {
  position: absolute;
  inset-block-end: 12px;
  inset-inline-end: 12px;
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(185, 28, 28, 0.90);
  border: 1px solid rgba(255, 255, 255, 0.24);
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
  -webkit-backdrop-filter: blur(6px);
  backdrop-filter: blur(6px);
}

.product-body {
  padding: 18px 20px 20px;
  display: flex;
  flex-direction: column;
  flex: 1;
  gap: 10px;
  min-inline-size: 0;
}

.product-name {
  margin: 0;
  font-size: 1.0625rem;
  font-weight: 700;
  line-height: 1.4;
  letter-spacing: -0.02em;
  color: var(--glass-text-primary, #111827);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: clip;
}

.product-subtitle {
  margin: 0;
  font-size: 0.8125rem;
  line-height: 1.55;
  color: var(--glass-text-secondary, #4B5563);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: clip;
  flex: 1;
}

.product-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
  margin-block-start: 6px;
  padding-block-start: 12px;
  border-block-start: 1px solid rgba(15, 23, 42, 0.07);
}

.price-box {
  color: var(--glass-price, #111827);
  font-weight: 800;
  font-variant-numeric: tabular-nums;
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
}

.price-symbol {
  font-size: 0.875rem;
  font-weight: 700;
}

.price-num {
  font-size: 1.375rem;
  letter-spacing: -0.025em;
}

.badge-group {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.meta-pill {
  padding: 3px 9px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-secondary, #4B5563);
  background: rgba(15, 23, 42, 0.04);
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.meta-pill.stock-pill {
  color: #374151;
  background: rgba(255, 255, 255, 0.76);
  border-color: rgba(15, 23, 42, 0.10);
}

.meta-pill.stock-pill.is-low {
  color: #92400E;
  background: rgba(245, 158, 11, 0.09);
  border-color: rgba(180, 83, 9, 0.22);
}

.skeleton-card {
  border-radius: 16px;
  overflow: clip;
}

.skeleton-img {
  inline-size: 100%;
  block-size: 195px;
}

.skeleton-body {
  padding: 18px;
}

.skeleton-footer {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.empty-panel {
  padding: 52px 24px;
  border-radius: 24px;
}

.pagination-panel {
  padding: 18px 22px;
  border-radius: 24px;
  display: flex;
  justify-content: center;
}

@media (max-width: 960px) {
  .floating-metrics {
    grid-template-columns: 1fr;
    gap: 14px;
  }

  .search-form {
    grid-template-columns: 1fr 1fr;
  }

  .search-actions {
    grid-column: 1 / -1;
    justify-content: flex-end;
  }
}

@media (max-width: 600px) {
  .hero-title-lead,
  .hero-title-accent {
    white-space: normal;
  }

  .console-panel-inner {
    padding: 20px 16px;
  }

  .search-form {
    grid-template-columns: 1fr;
  }

  .search-actions {
    justify-content: stretch;
  }

  .search-actions :deep(.el-button) {
    flex: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .metric-chip,
  .product-img {
    transition: none;
  }
}
</style>
