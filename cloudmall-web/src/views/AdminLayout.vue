<template>
  <el-container style="min-height: 100vh;">
    <el-aside width="220px" style="background: #1f2d3d;">
      <div class="logo">CloudMall 管理后台</div>
      <el-menu
        :default-active="activeMenu"
        background-color="#1f2d3d"
        text-color="#bfcbd9"
        active-text-color="#409eff"
        router
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据看板</span>
        </el-menu-item>
        <el-menu-item index="/admin/orders">
          <el-icon><List /></el-icon>
          <span>订单管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/coupons">
          <el-icon><Ticket /></el-icon>
          <span>优惠券管理</span>
        </el-menu-item>
        <!-- 成员 A 后台菜单预留：用户 / 分类 / 商品 / 工单 -->
      </el-menu>
      <div style="padding: 16px;">
        <el-button size="small" @click="$router.push('/')">返回商城首页</el-button>
      </div>
    </el-aside>
    <el-main style="background: #f0f2f5;">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const activeMenu = computed(() => route.path)
</script>

<style scoped>
.logo {
  color: #fff;
  font-size: 17px;
  font-weight: 600;
  padding: 20px 16px;
}
</style>
