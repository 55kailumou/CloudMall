<template>
  <div class="glass-page-container home-page">
    <!-- 顶部玻璃态 Hero 搜索面板 -->
    <section class="glass-panel hero-panel" aria-labelledby="mall-hero-title">
      <div class="hero-top">
        <div>
          <span class="glass-pill hero-kicker">CloudMall · 精选云端好物</span>
          <h1 id="mall-hero-title" class="hero-title">发现品质好物，轻享冰川视界</h1>
          <p class="hero-subtitle">支持关键词检索、价格区间过滤、分类胶囊切换与多维度排序</p>
        </div>
        <div class="hero-stat-chip" aria-live="polite">
          <span class="stat-label">当前在售商品</span>
          <strong class="stat-value">{{ total }}</strong>
        </div>
      </div>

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
    </section>

    <!-- 横向玻璃分类胶囊条 -->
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
    <section v-if="loading" class="product-grid" aria-label="正在加载商品列表">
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
    </section>

    <!-- 空状态 -->
    <section v-else-if="products.length === 0" class="glass-panel empty-panel">
      <el-empty description="未找到符合条件的商品，试试调整关键词或价格区间吧">
        <el-button type="primary" @click="handleReset">查看全部商品</el-button>
      </el-empty>
    </section>

    <!-- 响应式商品玻璃卡片网格 -->
    <section v-else class="product-grid" aria-label="商品列表">
      <article v-for="item in products" :key="item.id" class="glass-card product-card">
        <router-link :to="`/product/${item.id}`" class="product-link">
          <div class="product-media">
            <img
              v-if="item.imageUrl && !brokenImageIds.has(item.id)"
              :src="item.imageUrl"
              :alt="item.name"
              loading="lazy"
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
              <el-icon class="fallback-icon"><Goods /></el-icon>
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
                  class="meta-pill"
                  :class="{ 'is-low': (item.stock ?? 0) <= 5 }"
                >
                  库存 {{ item.stock ?? 0 }}
                </span>
              </div>
            </div>
          </div>
        </router-link>
      </article>
    </section>

    <!-- 底部玻璃分页栏 -->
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
import { Goods, Search as SearchIcon } from '@element-plus/icons-vue'
import { listCategories, searchProducts } from '@/api/product'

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
  'linear-gradient(135deg, #dbeafe 0%, #cffafe 55%, #e0e7ff 100%)',
  'linear-gradient(135deg, #e0f2fe 0%, #d1fae5 55%, #e0e7ff 100%)',
  'linear-gradient(135deg, #ede9fe 0%, #dbeafe 55%, #ccfbf1 100%)',
  'linear-gradient(135deg, #cffafe 0%, #e0f2fe 55%, #fae8ff 100%)'
]

const getPlaceholderGradient = (id) => {
  const index = Math.abs(Number(id) || 0) % placeholderGradients.length
  return placeholderGradients[index]
}

const markImageBroken = (id) => {
  brokenImageIds.add(id)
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
  gap: 20px;
}

.hero-panel {
  padding: 26px 28px;
  border-radius: 24px;
}

.hero-top {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-block-end: 20px;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  padding: 5px 14px;
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--glass-accent, #2563eb);
  margin-block-end: 10px;
}

.hero-title {
  margin: 0;
  font-size: clamp(1.5rem, 2.4vw, 2rem);
  font-weight: 800;
  color: var(--glass-text-primary, #0f172a);
  letter-spacing: -0.02em;
}

.hero-subtitle {
  margin: 6px 0 0;
  font-size: 0.9375rem;
  color: var(--glass-text-secondary, #475569);
}

.hero-stat-chip {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  padding: 10px 18px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
}

.stat-label {
  font-size: 0.75rem;
  color: var(--glass-text-secondary, #475569);
}

.stat-value {
  font-size: 1.5rem;
  font-weight: 800;
  color: var(--glass-accent, #2563eb);
  line-height: 1.2;
}

.search-form {
  display: grid;
  grid-template-columns: minmax(220px, 1.8fr) minmax(210px, 1.3fr) minmax(150px, 0.9fr) auto;
  gap: 14px;
  align-items: end;
}

.search-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-inline-size: 0;
}

.field-label {
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #475569);
}

.price-inputs {
  display: flex;
  align-items: center;
  gap: 8px;
}

.price-sep {
  color: var(--glass-text-secondary, #475569);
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

.category-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.category-pill {
  padding: 9px 18px;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--glass-text-primary, #0f172a);
  cursor: pointer;
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
  background: var(--glass-bg, rgba(255, 255, 255, 0.64));
  transition: transform 0.2s ease, background 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.category-pill:hover {
  transform: translateY(-1px);
  background: var(--glass-bg-strong, rgba(255, 255, 255, 0.85));
}

.category-pill.is-active {
  background: var(--glass-accent-gradient, linear-gradient(135deg, #2563eb 0%, #06b6d4 100%));
  color: #ffffff;
  border-color: transparent;
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.26);
}

.category-pill:focus-visible,
.product-link:focus-visible {
  outline: 2px solid var(--glass-accent, #2563eb);
  outline-offset: 2px;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

.product-card {
  border-radius: 20px;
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
  background: rgba(241, 245, 249, 0.7);
}

.product-img {
  display: block;
  inline-size: 100%;
  block-size: 100%;
  object-fit: cover;
  transition: transform 0.35s ease;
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
  gap: 8px;
  color: #1e40af;
  padding: 16px;
  text-align: center;
}

.fallback-icon {
  font-size: 2.25rem;
  opacity: 0.75;
}

.fallback-name {
  font-size: 0.875rem;
  font-weight: 700;
  opacity: 0.85;
}

.category-badge {
  position: absolute;
  inset-block-start: 12px;
  inset-inline-start: 12px;
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.08);
}

.stock-overlay-badge {
  position: absolute;
  inset-block-end: 12px;
  inset-inline-end: 12px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 700;
  background: rgba(225, 29, 72, 0.88);
  color: #ffffff;
}

.product-body {
  padding: 16px 18px 18px;
  display: flex;
  flex-direction: column;
  flex: 1;
  gap: 8px;
  min-inline-size: 0;
}

.product-name {
  margin: 0;
  font-size: 1.03125rem;
  font-weight: 700;
  line-height: 1.4;
  color: var(--glass-text-primary, #0f172a);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: clip;
}

.product-subtitle {
  margin: 0;
  font-size: 0.8125rem;
  line-height: 1.45;
  color: var(--glass-text-secondary, #475569);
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
  padding-block-start: 10px;
  border-block-start: 1px solid rgba(148, 163, 184, 0.22);
}

.price-box {
  color: var(--glass-price, #e11d48);
  font-weight: 800;
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
}

.price-symbol {
  font-size: 0.875rem;
}

.price-num {
  font-size: 1.3125rem;
  letter-spacing: -0.02em;
}

.badge-group {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.meta-pill {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #475569);
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(148, 163, 184, 0.28);
}

.meta-pill.is-low {
  color: #b45309;
  background: rgba(254, 243, 199, 0.78);
  border-color: rgba(245, 158, 11, 0.35);
}

.skeleton-card {
  border-radius: 20px;
  overflow: clip;
}

.skeleton-img {
  inline-size: 100%;
  block-size: 195px;
}

.skeleton-body {
  padding: 16px;
}

.skeleton-footer {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.empty-panel {
  padding: 48px 24px;
  border-radius: 22px;
}

.pagination-panel {
  padding: 16px 20px;
  border-radius: 18px;
  display: flex;
  justify-content: center;
}

@media (max-width: 960px) {
  .search-form {
    grid-template-columns: 1fr 1fr;
  }

  .search-actions {
    grid-column: 1 / -1;
    justify-content: flex-end;
  }
}

@media (max-width: 600px) {
  .hero-panel {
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
  .category-pill,
  .product-img {
    transition: none;
  }
}
</style>
