<template>
  <div style="display: flex; justify-content: center; align-items: center; min-height: 100vh;">
    <el-card style="width: 400px;">
      <template #header>
        <strong>CloudMall 用户登录</strong>
      </template>
      <el-form label-width="72px" @keyup.enter="handleLogin">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="如 alice / admin" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="默认 123456" show-password />
        </el-form-item>
        <el-button type="primary" style="width: 100%;" :loading="loading" @click="handleLogin">登录</el-button>
        <div class="tip">测试账号：admin（管理员）/ alice / bob，密码均为 123456</div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const loading = ref(false)
const form = reactive({
  username: '',
  password: ''
})

async function handleLogin() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const res = await request.post('/user/auth/login', {
      username: form.username,
      password: form.password
    })
    userStore.setAuth(res.data.token, res.data.user)
    ElMessage.success(`欢迎回来，${res.data.user.nickname || res.data.user.username}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    if (redirect) {
      router.push(redirect)
    } else if (userStore.isAdmin) {
      router.push('/admin/dashboard')
    } else {
      router.push('/')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.tip {
  margin-top: 12px;
  color: #909399;
  font-size: 12px;
  text-align: center;
}
</style>
