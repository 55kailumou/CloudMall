<template>
  <div class="shop-shell">
    <a href="#shop-main-content" class="skip-link visually-hidden">跳过导航，直达主内容</a>

    <header class="shop-header-wrap">
      <div class="glass-page-container">
        <div class="shop-header glass-header-bar">
          <router-link to="/" class="shop-brand" aria-label="CloudMall 云购首页">
            <span class="shop-brand-mark" aria-hidden="true">
              <svg viewBox="0 0 28 28" width="20" height="20" fill="none">
                <path
                  d="M7.5 19.5a5 5 0 0 1 .9-9.9A6.6 6.6 0 0 1 21 11.7a4.2 4.2 0 0 1-.8 7.8H7.5z"
                  fill="currentColor"
                />
              </svg>
            </span>
            <span class="shop-brand-text">
              <strong class="shop-brand-name">CloudMall</strong>
              <span class="shop-brand-sub">云购商城</span>
            </span>
          </router-link>

          <nav class="shop-nav" aria-label="商城主导航">
            <ul class="shop-nav-list">
              <li v-for="item in navItems" :key="item.to">
                <router-link
                  :to="item.to"
                  class="glass-pill shop-nav-link"
                  :class="{ 'is-active': isNavActive(item) }"
                  :aria-current="isNavActive(item) ? 'page' : undefined"
                >
                  <el-icon aria-hidden="true" :size="15">
                    <component :is="item.icon" />
                  </el-icon>
                  <span>{{ item.label }}</span>
                </router-link>
              </li>
              <li>
                <el-tooltip content="购物车与订单交易微服务由成员 B 联调接入中" placement="bottom">
                  <button
                    type="button"
                    class="glass-pill shop-nav-reserved"
                    @click="handleReservedClick"
                  >
                    <el-icon aria-hidden="true" :size="15">
                      <ShoppingCart />
                    </el-icon>
                    <span>购物车 / 我的订单</span>
                    <span class="reserved-badge">联调中</span>
                  </button>
                </el-tooltip>
              </li>
            </ul>
          </nav>

          <div class="shop-actions">
            <template v-if="userStore.isLoggedIn">
              <router-link
                v-if="userStore.isAdmin"
                to="/admin/products"
                class="glass-pill shop-admin-btn"
              >
                <el-icon aria-hidden="true" :size="15">
                  <Setting />
                </el-icon>
                <span>管理后台</span>
              </router-link>

              <div class="user-capsule">
                <router-link to="/profile" class="user-capsule-identity">
                  <span class="user-avatar" aria-hidden="true">{{ userInitial }}</span>
                  <span class="user-name">{{ userStore.displayName }}</span>
                  <span
                    class="user-role-badge"
                    :class="userStore.isAdmin ? 'is-admin' : 'is-member'"
                  >
                    {{ userStore.isAdmin ? '管理员' : '会员' }}
                  </span>
                </router-link>
                <button
                  type="button"
                  class="user-logout-btn"
                  aria-label="退出登录"
                  @click="handleLogout"
                >
                  <el-icon aria-hidden="true" :size="14">
                    <SwitchButton />
                  </el-icon>
                  <span>退出</span>
                </button>
              </div>
            </template>

            <template v-else>
              <router-link to="/login" class="shop-login-btn">
                <el-icon aria-hidden="true" :size="15">
                  <User />
                </el-icon>
                <span>登录 / 注册</span>
              </router-link>
            </template>

            <button
              type="button"
              class="glass-pill shop-menu-toggle"
              :aria-expanded="mobileMenuOpen"
              aria-controls="shop-mobile-menu"
              aria-label="切换导航菜单"
              @click="mobileMenuOpen = !mobileMenuOpen"
            >
              <el-icon aria-hidden="true" :size="18">
                <Close v-if="mobileMenuOpen" />
                <Menu v-else />
              </el-icon>
            </button>
          </div>
        </div>

        <nav
          v-if="mobileMenuOpen"
          id="shop-mobile-menu"
          class="shop-mobile-nav glass-panel"
          aria-label="移动端商城导航"
        >
          <ul class="shop-mobile-list">
            <li v-for="item in navItems" :key="`mobile-${item.to}`">
              <router-link
                :to="item.to"
                class="glass-pill shop-mobile-link"
                :class="{ 'is-active': isNavActive(item) }"
                :aria-current="isNavActive(item) ? 'page' : undefined"
                @click="mobileMenuOpen = false"
              >
                <el-icon aria-hidden="true" :size="15">
                  <component :is="item.icon" />
                </el-icon>
                <span>{{ item.label }}</span>
              </router-link>
            </li>
            <li>
              <button
                type="button"
                class="glass-pill shop-mobile-link shop-nav-reserved"
                @click="handleReservedClick"
              >
                <el-icon aria-hidden="true" :size="15">
                  <ShoppingCart />
                </el-icon>
                <span>购物车 / 我的订单（成员 B 联调中）</span>
              </button>
            </li>
            <li v-if="userStore.isLoggedIn && userStore.isAdmin">
              <router-link
                to="/admin/products"
                class="glass-pill shop-mobile-link shop-admin-btn"
                @click="mobileMenuOpen = false"
              >
                <el-icon aria-hidden="true" :size="15">
                  <Setting />
                </el-icon>
                <span>进入管理后台</span>
              </router-link>
            </li>
          </ul>
        </nav>
      </div>
    </header>

    <main id="shop-main-content" class="shop-main" tabindex="-1">
      <router-view />
    </main>

    <footer class="shop-footer">
      <div class="glass-page-container">
        <div class="shop-footer-inner glass-panel">
          <p class="shop-footer-brand">
            <strong>CloudMall 云购</strong> · Spring Cloud Alibaba + Vue 3 玻璃拟态微服务电商平台
          </p>
          <p class="shop-footer-meta">
            成员 A：用户 / 认证 / 地址 / 工单 / 商品目录 · 成员 B：购物车 / 订单 / 优惠券（联调预留）
          </p>
        </div>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Close,
  Location,
  Menu,
  Service,
  Setting,
  Shop,
  ShoppingCart,
  SwitchButton,
  User
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const mobileMenuOpen = ref(false)

const navItems = [
  { to: '/', label: '商城首页', icon: Shop, matchPrefix: '/product/' },
  { to: '/profile', label: '个人中心', icon: User },
  { to: '/addresses', label: '地址簿', icon: Location },
  { to: '/tickets', label: '我的工单', icon: Service }
]

const userInitial = computed(() => {
  const name = userStore.displayName || 'U'
  return name.trim().slice(0, 1).toUpperCase()
})

function isNavActive(item) {
  if (item.to === '/') {
    return route.path === '/' || (item.matchPrefix && route.path.startsWith(item.matchPrefix))
  }
  return route.path === item.to || route.path.startsWith(`${item.to}/`)
}

function handleReservedClick() {
  ElMessage.info('购物车 / 我的订单模块正在由成员 B 联调中，敬请期待')
}

function handleLogout() {
  userStore.logout()
  mobileMenuOpen.value = false
  ElMessage.success('已安全退出登录')
  if (route.matched.some((record) => record.meta?.requiresAuth)) {
    router.push('/')
  }
}

watch(
  () => route.fullPath,
  () => {
    mobileMenuOpen.value = false
  }
)
</script>

<style scoped>
.shop-shell {
  display: flex;
  flex-direction: column;
  min-height: 100dvh;
}

.shop-header-wrap {
  position: sticky;
  top: 0;
  z-index: 100;
  padding-block: 12px 6px;
}

.shop-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  min-block-size: 64px;
  padding: 8px 16px;
  border-radius: 20px;
}

.shop-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--glass-text-primary);
  flex-shrink: 0;
}

.shop-brand-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: 13px;
  background: var(--glass-accent-gradient);
  color: #ffffff;
  box-shadow: 0 8px 18px rgba(37, 99, 235, 0.28);
}

.shop-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.shop-brand-name {
  font-size: 16px;
  font-weight: 800;
  letter-spacing: -0.02em;
  background: linear-gradient(135deg, #0f172a 15%, #1d4ed8 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.shop-brand-sub {
  font-size: 11px;
  font-weight: 600;
  color: var(--glass-text-secondary);
  letter-spacing: 0.04em;
}

.shop-nav {
  flex: 1;
  display: flex;
  justify-content: center;
  min-width: 0;
}

.shop-nav-list {
  display: flex;
  align-items: center;
  gap: 6px;
  list-style: none;
  margin: 0;
  padding: 0;
}

.shop-nav-link {
  padding: 6px 14px;
  font-size: 13.5px;
  white-space: nowrap;
}

.shop-nav-reserved {
  padding: 6px 12px;
  font-size: 13px;
  color: var(--glass-text-secondary);
  border-style: dashed;
  border-color: rgba(100, 116, 139, 0.34);
  background: rgba(255, 255, 255, 0.44);
  cursor: pointer;
  white-space: nowrap;
}

.shop-nav-reserved:hover {
  color: var(--glass-accent);
  border-color: rgba(37, 99, 235, 0.4);
  background: rgba(255, 255, 255, 0.78);
}

.reserved-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 9999px;
  background: rgba(37, 99, 235, 0.1);
  color: #1d4ed8;
}

.shop-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.shop-admin-btn {
  padding: 6px 13px;
  font-size: 13px;
  font-weight: 600;
  color: #1d4ed8;
  background: rgba(219, 234, 254, 0.74);
  border-color: rgba(37, 99, 235, 0.28);
  white-space: nowrap;
}

.shop-admin-btn:hover {
  background: rgba(219, 234, 254, 0.96);
  border-color: rgba(37, 99, 235, 0.5);
}

.user-capsule {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 6px 4px 5px;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid var(--glass-border);
  box-shadow: 0 4px 14px rgba(31, 45, 90, 0.06);
}

.user-capsule-identity {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 2px 8px 2px 2px;
  border-radius: 9999px;
  text-decoration: none;
  color: var(--glass-text-primary);
}

.user-capsule-identity:hover .user-name {
  color: var(--glass-accent);
}

.user-avatar {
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

.user-name {
  max-width: 96px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 600;
}

.user-role-badge {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 9999px;
}

.user-role-badge.is-admin {
  background: rgba(37, 99, 235, 0.13);
  color: #1d4ed8;
}

.user-role-badge.is-member {
  background: rgba(5, 150, 105, 0.12);
  color: #047857;
}

.user-logout-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-block-size: 30px;
  padding: 4px 10px;
  border: 1px solid transparent;
  border-radius: 9999px;
  background: rgba(241, 245, 249, 0.85);
  color: var(--glass-text-secondary);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.2s ease, color 0.2s ease, border-color 0.2s ease;
}

.user-logout-btn:hover {
  background: rgba(254, 226, 226, 0.85);
  color: #be123c;
  border-color: rgba(225, 29, 72, 0.2);
}

.shop-login-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-block-size: 38px;
  padding: 8px 18px;
  border-radius: 9999px;
  background: var(--glass-accent-gradient);
  color: #ffffff;
  font-size: 13.5px;
  font-weight: 600;
  text-decoration: none;
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.28);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.shop-login-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 26px rgba(37, 99, 235, 0.36);
}

.shop-menu-toggle {
  display: none;
  padding: 6px 10px;
  cursor: pointer;
}

.shop-mobile-nav {
  margin-top: 8px;
  padding: 12px;
}

.shop-mobile-list {
  display: grid;
  gap: 8px;
  list-style: none;
  margin: 0;
  padding: 0;
}

.shop-mobile-link {
  width: 100%;
  justify-content: flex-start;
  padding: 10px 14px;
}

.shop-main {
  flex: 1;
  padding-block: 14px 36px;
}

.shop-footer {
  padding-block: 8px 24px;
}

.shop-footer-inner {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px 16px;
  padding: 14px 22px;
  border-radius: 16px;
}

.shop-footer-brand,
.shop-footer-meta {
  margin: 0;
  font-size: 12.5px;
  color: var(--glass-text-secondary);
}

.shop-footer-brand strong {
  color: var(--glass-text-primary);
}

@media (max-width: 1120px) {
  .shop-nav {
    display: none;
  }

  .shop-admin-btn {
    display: none;
  }

  .shop-menu-toggle {
    display: inline-flex;
  }
}

@media (max-width: 560px) {
  .shop-brand-sub,
  .user-role-badge {
    display: none;
  }

  .shop-header {
    padding: 8px 12px;
  }
}
</style>
