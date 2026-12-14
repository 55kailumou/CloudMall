<template>
  <div class="buyer-nav">
    <div class="nav-inner">
      <div class="nav-logo" @click="$router.push('/')">CloudMall</div>
      <el-menu mode="horizontal" :ellipsis="false" :default-active="activePath" router class="nav-menu">
        <el-menu-item index="/">商城首页</el-menu-item>
        <el-menu-item index="/cart">购物车</el-menu-item>
        <el-menu-item index="/orders">我的订单</el-menu-item>
        <el-menu-item index="/coupons">优惠券</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/admin">管理后台</el-menu-item>
      </el-menu>
      <div class="nav-right">
        <el-badge :value="cartCount" :hidden="cartCount === 0" class="cart-badge">
          <el-button text @click="$router.push('/cart')">购物车</el-button>
        </el-badge>
        <template v-if="userStore.isLoggedIn">
          <el-dropdown>
            <span class="user-name">{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="$router.push('/orders')">我的订单</el-dropdown-item>
                <el-dropdown-item @click="$router.push('/coupons')">我的优惠券</el-dropdown-item>
                <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <el-button v-else type="primary" size="small" @click="$router.push('/login')">登录 / 注册</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { cartApi } from '@/api/order'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartCount = ref(0)

const activePath = computed(() => route.path)

async function loadCartCount() {
  if (!userStore.isLoggedIn) {
    cartCount.value = 0
    return
  }
  try {
    const res = await cartApi.count()
    cartCount.value = res.data || 0
  } catch (e) {
    cartCount.value = 0
  }
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}

onMounted(loadCartCount)
defineExpose({ loadCartCount })
</script>

<style scoped>
.buyer-nav {
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  position: sticky;
  top: 0;
  z-index: 100;
}
.nav-inner {
  max-width: 1180px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 16px;
  height: 60px;
  padding: 0 16px;
}
.nav-logo {
  font-size: 20px;
  font-weight: 700;
  color: #409eff;
  cursor: pointer;
}
.nav-menu {
  border-bottom: none;
  flex: 1;
}
.nav-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-name {
  cursor: pointer;
  color: #303133;
}
.cart-badge :deep(.el-badge__content) {
  top: 6px;
}
</style>
