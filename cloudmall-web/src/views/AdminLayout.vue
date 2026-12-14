<template>
  <div class="admin-shell">
    <a href="#admin-main-content" class="skip-link visually-hidden">跳过侧边栏，直达后台主内容</a>

    <div
      v-if="sidebarOpen"
      class="admin-backdrop"
      aria-hidden="true"
      @click="sidebarOpen = false"
    />

    <aside
      id="admin-sidebar"
      class="admin-sidebar glass-panel"
      :class="{ 'is-open': sidebarOpen }"
      aria-label="后台侧边栏"
    >
      <div class="sidebar-head">
        <router-link to="/admin/products" class="admin-brand">
          <span class="admin-brand-mark" aria-hidden="true">
            <svg viewBox="0 0 28 28" width="19" height="19" fill="none">
              <path
                d="M7.5 19.5a5 5 0 0 1 .9-9.9A6.6 6.6 0 0 1 21 11.7a4.2 4.2 0 0 1-.8 7.8H7.5z"
                fill="currentColor"
              />
            </svg>
          </span>
          <span class="admin-brand-text">
            <strong>CloudMall</strong>
            <span>运营管理控制台</span>
          </span>
        </router-link>

        <button
          type="button"
          class="sidebar-close-btn"
          aria-label="关闭侧边导航"
          @click="sidebarOpen = false"
        >
          <el-icon aria-hidden="true" :size="16"><Close /></el-icon>
        </button>
      </div>

      <nav class="sidebar-nav" aria-label="后台模块导航">
        <p class="nav-group-label">核心管理 · 成员 A</p>
        <ul class="nav-list">
          <li v-for="item in memberAMenus" :key="item.to">
            <router-link
              :to="item.to"
              class="admin-nav-item"
              :class="{ 'is-active': isMenuActive(item.to) }"
              :aria-current="isMenuActive(item.to) ? 'page' : undefined"
              @click="sidebarOpen = false"
            >
              <el-icon aria-hidden="true" :size="17">
                <component :is="item.icon" />
              </el-icon>
              <span>{{ item.label }}</span>
            </router-link>
          </li>
        </ul>

        <p class="nav-group-label">交易与分析 · 成员 B 预留</p>
        <ul class="nav-list">
          <li v-for="item in memberBReservedMenus" :key="item.label">
            <button
              type="button"
              class="admin-nav-item is-reserved"
              aria-disabled="true"
              @click="handleReservedModule(item.label)"
            >
              <el-icon aria-hidden="true" :size="17">
                <component :is="item.icon" />
              </el-icon>
              <span>{{ item.label }}</span>
              <span class="nav-reserved-tag">预留</span>
            </button>
          </li>
        </ul>
      </nav>

      <div class="sidebar-foot">
        <router-link to="/" class="glass-pill back-shop-btn">
          <el-icon aria-hidden="true" :size="15"><Shop /></el-icon>
          <span>返回前台商城</span>
        </router-link>
      </div>
    </aside>

    <div class="admin-content-col">
      <header class="admin-topbar glass-header-bar">
        <div class="topbar-left">
          <button
            type="button"
            class="glass-pill topbar-menu-btn"
            :aria-expanded="sidebarOpen"
            aria-controls="admin-sidebar"
            aria-label="打开侧边导航"
            @click="sidebarOpen = !sidebarOpen"
          >
            <el-icon aria-hidden="true" :size="18"><Menu /></el-icon>
          </button>

          <nav class="admin-breadcrumb" aria-label="当前位置">
            <span class="crumb-root">CloudMall 管理后台</span>
            <span class="crumb-sep" aria-hidden="true">/</span>
            <strong class="crumb-current">{{ currentModuleTitle }}</strong>
          </nav>
        </div>

        <div class="topbar-right">
          <router-link to="/" class="glass-pill topbar-shop-link">
            <el-icon aria-hidden="true" :size="14"><Shop /></el-icon>
            <span>前台首页</span>
          </router-link>

          <div class="admin-user-pill">
            <span class="admin-avatar" aria-hidden="true">{{ adminInitial }}</span>
            <span class="admin-name">{{ userStore.displayName }}</span>
            <span class="admin-role-tag">ADMIN</span>
          </div>

          <button type="button" class="glass-pill topbar-logout-btn" @click="handleLogout">
            <el-icon aria-hidden="true" :size="14"><SwitchButton /></el-icon>
            <span>退出</span>
          </button>
        </div>
      </header>

      <main id="admin-main-content" class="admin-main" tabindex="-1">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Close,
  DataAnalysis,
  Goods,
  Grid,
  List,
  Menu,
  Present,
  Service,
  Shop,
  SwitchButton,
  User
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const sidebarOpen = ref(false)

const memberAMenus = [
  { to: '/admin/products', label: '商品管理', icon: Goods },
  { to: '/admin/categories', label: '分类管理', icon: Grid },
  { to: '/admin/users', label: '用户管理', icon: User },
  { to: '/admin/tickets', label: '工单处理', icon: Service }
]

const memberBReservedMenus = [
  { label: '订单管理', icon: List },
  { label: '优惠券管理', icon: Present },
  { label: 'ECharts 数据看板', icon: DataAnalysis }
]

const currentModuleTitle = computed(() => route.meta?.title || '控制台概览')

const adminInitial = computed(() => {
  const name = userStore.displayName || 'A'
  return name.trim().slice(0, 1).toUpperCase()
})

function isMenuActive(path) {
  return route.path === path || route.path.startsWith(`${path}/`)
}

function handleReservedModule(label) {
  ElMessage.info(`「${label}」为成员 B 微服务预留模块，联调接入中`)
}

function handleLogout() {
  userStore.logout()
  ElMessage.success('管理员已安全退出登录')
  router.push('/login')
}

function handleKeydown(event) {
  if (event.key === 'Escape' && sidebarOpen.value) {
    sidebarOpen.value = false
  }
}

watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  }
)

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100dvh;
  padding: 14px;
  gap: 16px;
}

.admin-sidebar {
  position: sticky;
  top: 14px;
  align-self: flex-start;
  width: 248px;
  min-height: calc(100dvh - 28px);
  display: flex;
  flex-direction: column;
  padding: 18px 14px;
  flex-shrink: 0;
  z-index: 120;
}

.sidebar-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 6px 16px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.18);
}

.admin-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--glass-text-primary);
}

.admin-brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 13px;
  background: var(--glass-accent-gradient);
  color: #ffffff;
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.28);
}

.admin-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.admin-brand-text strong {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.admin-brand-text span {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--glass-text-secondary);
}

.sidebar-close-btn {
  display: none;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  border: 1px solid var(--glass-border);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.72);
  color: var(--glass-text-secondary);
  cursor: pointer;
}

.sidebar-nav {
  flex: 1;
  padding-block: 14px;
  overflow-y: auto;
}

.nav-group-label {
  margin: 14px 10px 8px;
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--glass-text-secondary);
}

.nav-group-label:first-child {
  margin-top: 2px;
}

.nav-list {
  display: grid;
  gap: 6px;
  list-style: none;
  margin: 0;
  padding: 0;
}

.admin-nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-block-size: 42px;
  padding: 10px 14px;
  border-radius: 14px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--glass-text-primary);
  font-size: 14px;
  font-weight: 500;
  text-decoration: none;
  cursor: pointer;
  transition: background-color 0.2s ease, border-color 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.admin-nav-item:hover:not(.is-active):not(.is-reserved) {
  background: rgba(255, 255, 255, 0.72);
  border-color: rgba(255, 255, 255, 0.9);
  color: var(--glass-accent);
}

.admin-nav-item.is-active,
.admin-nav-item[aria-current='page'] {
  background: var(--glass-accent-gradient);
  color: #ffffff;
  font-weight: 600;
  box-shadow: 0 10px 24px rgba(37, 99, 235, 0.26);
}

.admin-nav-item.is-active::before,
.admin-nav-item[aria-current='page']::before {
  content: '';
  position: absolute;
  left: -6px;
  top: 24%;
  bottom: 24%;
  width: 4px;
  border-radius: 9999px;
  background: var(--glass-accent);
}

.admin-nav-item.is-reserved {
  color: #64748b;
  opacity: 0.78;
  border: 1px dashed rgba(148, 163, 184, 0.34);
  background: rgba(255, 255, 255, 0.34);
}

.admin-nav-item.is-reserved:hover {
  opacity: 0.95;
  background: rgba(255, 255, 255, 0.56);
}

.nav-reserved-tag {
  margin-left: auto;
  font-size: 11px;
  font-weight: 600;
  padding: 2px 7px;
  border-radius: 9999px;
  background: rgba(100, 116, 139, 0.14);
  color: #475569;
}

.sidebar-foot {
  padding-top: 14px;
  border-top: 1px solid rgba(148, 163, 184, 0.18);
}

.back-shop-btn {
  width: 100%;
  font-size: 13.5px;
}

.admin-content-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.admin-topbar {
  position: sticky;
  top: 14px;
  z-index: 90;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-block-size: 62px;
  padding: 10px 18px;
  border-radius: 18px;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.topbar-menu-btn {
  display: none;
  padding: 6px 10px;
  cursor: pointer;
}

.admin-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  min-width: 0;
}

.crumb-root {
  color: var(--glass-text-secondary);
  white-space: nowrap;
}

.crumb-sep {
  color: #94a3b8;
}

.crumb-current {
  color: var(--glass-text-primary);
  font-weight: 700;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.topbar-shop-link,
.topbar-logout-btn {
  min-block-size: 34px;
  padding: 5px 12px;
  font-size: 13px;
  cursor: pointer;
}

.topbar-logout-btn:hover {
  color: #be123c;
  border-color: rgba(225, 29, 72, 0.28);
  background: rgba(254, 226, 226, 0.72);
}

.admin-user-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px 4px 5px;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.76);
  border: 1px solid var(--glass-border);
}

.admin-avatar {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--glass-accent-gradient);
  color: #ffffff;
  font-size: 13px;
  font-weight: 700;
}

.admin-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--glass-text-primary);
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.admin-role-tag {
  font-size: 10.5px;
  font-weight: 700;
  letter-spacing: 0.04em;
  padding: 2px 7px;
  border-radius: 9999px;
  background: rgba(37, 99, 235, 0.14);
  color: #1d4ed8;
}

.admin-main {
  flex: 1;
  min-width: 0;
  padding-bottom: 20px;
}

.admin-backdrop {
  position: fixed;
  inset: 0;
  z-index: 110;
  background: rgba(15, 23, 42, 0.24);
  -webkit-backdrop-filter: blur(4px);
  backdrop-filter: blur(4px);
}

@media (max-width: 960px) {
  .admin-shell {
    padding: 10px;
  }

  .admin-sidebar {
    position: fixed;
    top: 10px;
    left: 10px;
    bottom: 10px;
    min-height: auto;
    transform: translateX(-115%);
    transition: transform 0.24s ease;
  }

  .admin-sidebar.is-open {
    transform: translateX(0);
  }

  .sidebar-close-btn,
  .topbar-menu-btn {
    display: inline-flex;
  }

  .crumb-root,
  .crumb-sep,
  .topbar-shop-link {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .admin-sidebar {
    transition: none;
  }
}
</style>
