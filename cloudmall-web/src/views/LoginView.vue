<template>
  <div style="display: flex; justify-content: center; align-items: center; min-height: 100vh;">
    <el-card style="width: 400px;">
      <template #header>
        <strong>CloudMall 用户登录</strong>
      </template>
      <el-form label-width="72px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="如 alice / admin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="默认 123456" show-password />
        </el-form-item>
        <el-button type="primary" style="width: 100%;" @click="handlePlaceholderLogin">登录（待接入接口）</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'

const form = reactive({
  username: '',
  password: ''
})

const handlePlaceholderLogin = () => {
  ElMessage.info('登录占位页：待成员 A 实现 /api/user/auth/login 后接入')
}
</script>
