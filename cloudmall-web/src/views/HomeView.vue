<template>
  <div style="padding: 32px; max-width: 960px; margin: 0 auto;">
    <el-card>
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <strong>CloudMall 云购微服务电商平台（前端底座已就绪）</strong>
          <div>
            <el-button type="primary" size="small" @click="$router.push('/login')">登录 / 注册</el-button>
            <el-button size="small" @click="$router.push('/admin')">管理后台</el-button>
          </div>
        </div>
      </template>
      <el-empty description="商城首页占位：待成员 A 接入商品分类与分页搜索接口" />
    </el-card>
  </div>
</template>

<script setup>
</script>
