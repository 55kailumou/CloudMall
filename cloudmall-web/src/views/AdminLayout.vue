<template>
  <el-container style="min-height: 100vh;">
    <el-aside width="220px" style="background: #1f2d3d; color: #fff; padding: 16px;">
      <h3 style="margin-top: 0;">CloudMall 管理后台</h3>
      <p style="font-size: 13px; color: #bfcbd9;">成员 A：用户 / 分类 / 商品 / 工单</p>
      <p style="font-size: 13px; color: #bfcbd9;">成员 B：订单 / 优惠券 / ECharts 看板</p>
      <el-button size="small" @click="$router.push('/')">返回商城首页</el-button>
    </el-aside>
    <el-main>
      <el-card>
        <router-view />
        <el-empty v-if="$route.path === '/admin'" description="请选择左侧管理模块（待成员 A/B 接入子路由）" />
      </el-card>
    </el-main>
  </el-container>
</template>

<script setup>
</script>
