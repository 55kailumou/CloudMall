<template>
  <main class="login-page">
    <div class="login-shell">
      <div class="login-top-nav">
        <router-link to="/" class="glass-pill back-home-link">
          <el-icon aria-hidden="true"><ArrowLeft /></el-icon>
          <span>返回 CloudMall 商城</span>
        </router-link>
      </div>

      <LiquidGlass
        tag="section"
        aria-labelledby="auth-heading"
        class="login-card-lg"
        :corner-radius="24"
        :displacement-scale="50"
        :aberration-intensity="1.6"
        :blur-amount="3"
        :elasticity="0.10"
        :hover-scale="1.01"
      >
        <div class="login-card-inner">
          <header class="auth-header">
            <div class="brand-icon-box" aria-hidden="true">
              <el-icon :size="22"><ShoppingBag /></el-icon>
            </div>
            <div>
              <h1 id="auth-heading" class="auth-title">CloudMall 云购</h1>
              <p class="auth-subtitle">简约白瓷商务 · 云原生微服务电商平台</p>
            </div>
          </header>

          <div class="auth-tabs" role="tablist" aria-label="登录或注册切换">
            <button
              id="tab-login"
              type="button"
              role="tab"
              :aria-selected="activeTab === 'login'"
              aria-controls="panel-login"
              class="auth-tab-btn"
              :class="{ 'is-active': activeTab === 'login' }"
              @click="switchTab('login')"
            >
              账号登录
            </button>
            <button
              id="tab-register"
              type="button"
              role="tab"
              :aria-selected="activeTab === 'register'"
              aria-controls="panel-register"
              class="auth-tab-btn"
              :class="{ 'is-active': activeTab === 'register' }"
              @click="switchTab('register')"
            >
              新用户注册
            </button>
          </div>

          <!-- 登录面板 -->
          <div
            v-show="activeTab === 'login'"
            id="panel-login"
            role="tabpanel"
            aria-labelledby="tab-login"
            class="auth-panel"
          >
            <el-form
              ref="loginFormRef"
              :model="loginForm"
              :rules="loginRules"
              label-position="top"
              class="auth-form"
              @submit.prevent="handleLogin"
            >
              <el-form-item label="用户名" prop="username">
                <el-input
                  v-model.trim="loginForm.username"
                  name="username"
                  placeholder="请输入用户名（如 alice 或 admin）"
                  autocomplete="username"
                  autocorrect="off"
                  autocapitalize="none"
                  spellcheck="false"
                  size="large"
                  clearable
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><User /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-form-item label="登录密码" prop="password">
                <el-input
                  v-model="loginForm.password"
                  name="password"
                  type="password"
                  placeholder="请输入登录密码"
                  autocomplete="current-password"
                  show-password
                  size="large"
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><Lock /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-button
                type="primary"
                native-type="submit"
                size="large"
                :loading="loginLoading"
                class="submit-btn glass-btn-primary"
              >
                立即登录
              </el-button>
            </el-form>

            <div class="demo-accounts" aria-label="答辩体验账号快捷填充">
              <div class="demo-title">
                <el-icon aria-hidden="true"><MagicStick /></el-icon>
                <span>答辩演示 · 体验账号一键填充</span>
              </div>
              <div class="demo-pills">
                <button
                  type="button"
                  class="glass-pill demo-pill-btn"
                  @click="fillDemoAccount('alice', '123456', '买家')"
                >
                  <span class="demo-role buyer">买家</span>
                  <span class="demo-cred">alice / 123456</span>
                </button>
                <button
                  type="button"
                  class="glass-pill demo-pill-btn"
                  @click="fillDemoAccount('admin', '123456', '管理员')"
                >
                  <span class="demo-role admin">管理员</span>
                  <span class="demo-cred">admin / 123456</span>
                </button>
              </div>
            </div>
          </div>

          <!-- 注册面板 -->
          <div
            v-show="activeTab === 'register'"
            id="panel-register"
            role="tabpanel"
            aria-labelledby="tab-register"
            class="auth-panel"
          >
            <el-form
              ref="registerFormRef"
              :model="registerForm"
              :rules="registerRules"
              label-position="top"
              class="auth-form"
              @submit.prevent="handleRegister"
            >
              <el-form-item label="用户名（3~30个字符）" prop="username">
                <el-input
                  v-model.trim="registerForm.username"
                  name="registerUsername"
                  placeholder="请设置登录用户名"
                  autocomplete="username"
                  autocorrect="off"
                  autocapitalize="none"
                  spellcheck="false"
                  maxlength="30"
                  size="large"
                  clearable
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><User /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-form-item label="用户昵称" prop="nickname">
                <el-input
                  v-model.trim="registerForm.nickname"
                  name="nickname"
                  placeholder="请输入展示昵称"
                  autocomplete="name"
                  maxlength="50"
                  size="large"
                  clearable
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><UserFilled /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-form-item label="手机号码（选填，11位大陆手机号）" prop="phone">
                <el-input
                  v-model.trim="registerForm.phone"
                  name="phone"
                  placeholder="例如 13800138000（系统将自动隐私脱敏展示）"
                  autocomplete="tel"
                  inputmode="tel"
                  maxlength="11"
                  size="large"
                  clearable
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><Iphone /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-form-item label="登录密码（6~32位）" prop="password">
                <el-input
                  v-model="registerForm.password"
                  name="newPassword"
                  type="password"
                  placeholder="请设置 6~32 位登录密码"
                  autocomplete="new-password"
                  maxlength="32"
                  show-password
                  size="large"
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><Lock /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-form-item label="确认密码" prop="confirmPassword">
                <el-input
                  v-model="registerForm.confirmPassword"
                  name="confirmPassword"
                  type="password"
                  placeholder="请再次输入密码以确认"
                  autocomplete="new-password"
                  maxlength="32"
                  show-password
                  size="large"
                >
                  <template #prefix>
                    <el-icon aria-hidden="true"><Key /></el-icon>
                  </template>
                </el-input>
              </el-form-item>

              <el-button
                type="primary"
                native-type="submit"
                size="large"
                :loading="registerLoading"
                class="submit-btn glass-btn-primary"
              >
                创建 CloudMall 账号
              </el-button>
            </el-form>
          </div>
        </div>
      </LiquidGlass>
    </div>
  </main>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  Iphone,
  Key,
  Lock,
  MagicStick,
  ShoppingBag,
  User,
  UserFilled
} from '@element-plus/icons-vue'
import LiquidGlass from '@/components/LiquidGlass.vue'
import { login, register } from '@/api/user'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const loginFormRef = ref(null)
const registerFormRef = ref(null)
const loginLoading = ref(false)
const registerLoading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const registerForm = reactive({
  username: '',
  nickname: '',
  phone: '',
  password: '',
  confirmPassword: ''
})

const loginRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' }
  ]
}

const validatePhone = (_rule, value, callback) => {
  if (!value) {
    callback()
    return
  }
  if (!/^1\d{10}$/.test(value)) {
    callback(new Error('手机号格式不正确，请输入11位数字'))
    return
  }
  callback()
}

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
    return
  }
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 30, message: '用户名长度需在 3~30 个字符之间', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入用户昵称', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' }
  ],
  phone: [
    { validator: validatePhone, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请设置登录密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6~32 个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const switchTab = (tab) => {
  activeTab.value = tab
}

const fillDemoAccount = (username, password, roleLabel) => {
  activeTab.value = 'login'
  loginForm.username = username
  loginForm.password = password
  loginFormRef.value?.clearValidate()
  ElMessage.info(`已填充${roleLabel}体验账号：${username}`)
}

const resolveRedirect = (user) => {
  const raw = route.query.redirect
  if (typeof raw === 'string' && raw.startsWith('/') && !raw.startsWith('//') && raw !== '/login') {
    return raw
  }
  if (user?.role === 'ADMIN') {
    return '/admin/dashboard'
  }
  return '/'
}

const handleLogin = async () => {
  if (!loginFormRef.value || loginLoading.value) return
  try {
    await loginFormRef.value.validate()
  } catch {
    return
  }

  loginLoading.value = true
  try {
    const res = await login({
      username: loginForm.username,
      password: loginForm.password
    })
    const { token, user } = res.data || {}
    if (!token || !user) {
      ElMessage.error('登录响应异常，请稍后重试')
      return
    }
    userStore.setAuth(token, user)
    if (user.role === 'ADMIN') {
      ElMessage.success(`欢迎管理员 ${user.nickname || user.username}，已进入管理后台`)
    } else {
      ElMessage.success(`欢迎回来，${user.nickname || user.username}`)
    }
    await router.replace(resolveRedirect(user))
  } catch {
    // 错误已由 axios 响应拦截器统一提示
  } finally {
    loginLoading.value = false
  }
}

const handleRegister = async () => {
  if (!registerFormRef.value || registerLoading.value) return
  try {
    await registerFormRef.value.validate()
  } catch {
    return
  }

  registerLoading.value = true
  try {
    const payload = {
      username: registerForm.username,
      password: registerForm.password,
      nickname: registerForm.nickname,
      phone: registerForm.phone || ''
    }
    await register(payload)
    const createdUsername = registerForm.username
    ElMessage.success('注册成功！已为您切回登录页并回填用户名')
    registerFormRef.value.resetFields()
    loginForm.username = createdUsername
    loginForm.password = ''
    activeTab.value = 'login'
  } catch {
    // 错误已由 axios 响应拦截器统一提示
  } finally {
    registerLoading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-block-size: 100dvh;
  display: grid;
  place-items: center;
  padding: 32px 16px;
}

.login-shell {
  inline-size: 100%;
  max-inline-size: 468px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.login-top-nav {
  display: flex;
  justify-content: flex-start;
}

.back-home-link {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  font-size: 0.875rem;
  font-weight: 500;
  text-decoration: none;
}

.login-card-lg {
  display: block;
  inline-size: 100%;
}

.login-card-inner {
  padding: 34px 32px 30px;
}

.auth-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-block-end: 26px;
}

.brand-icon-box {
  inline-size: 44px;
  block-size: 44px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: var(--glass-accent-gradient, linear-gradient(180deg, #1F2937 0%, #111827 100%));
  border: 1px solid rgba(15, 23, 42, 0.14);
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.18), 0 8px 20px -6px rgba(15, 23, 42, 0.28);
}

.auth-title {
  margin: 0;
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.auth-subtitle {
  margin: 4px 0 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.auth-tabs {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 6px;
  padding: 5px;
  border-radius: 14px;
  background: rgba(15, 23, 42, 0.045);
  border: 1px solid var(--glass-border, rgba(15, 23, 42, 0.08));
  margin-block-end: 24px;
}

.auth-tab-btn {
  border: none;
  background: transparent;
  padding: 10px 12px;
  border-radius: 10px;
  font-size: 0.9375rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
  cursor: pointer;
  transition: background-color 220ms ease, color 220ms ease, box-shadow 220ms ease;
}

.auth-tab-btn:hover {
  color: var(--glass-text-primary, #111827);
  background: rgba(255, 255, 255, 0.65);
}

.auth-tab-btn.is-active {
  background: var(--glass-accent-gradient, linear-gradient(180deg, #1F2937 0%, #111827 100%));
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
  box-shadow: 0 4px 14px -4px rgba(15, 23, 42, 0.30);
}

.auth-tab-btn:focus-visible,
.demo-pill-btn:focus-visible,
.back-home-link:focus-visible {
  outline: 2px solid var(--glass-accent, #111827);
  outline-offset: 2px;
}

.auth-form :deep(.el-form-item__label) {
  color: var(--glass-text-primary, #111827);
  font-weight: 600;
  padding-block-end: 6px;
}

.submit-btn {
  inline-size: 100%;
  margin-block-start: 10px;
  min-block-size: 46px;
  font-size: 1rem;
  font-weight: 600;
  border-radius: 12px;
}

.demo-accounts {
  margin-block-start: 24px;
  padding-block-start: 20px;
  border-block-start: 1px solid rgba(15, 23, 42, 0.08);
}

.demo-title {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
  margin-block-end: 12px;
}

.demo-title :deep(.el-icon) {
  color: var(--glass-text-primary, #111827);
}

.demo-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.demo-pill-btn {
  flex: 1 1 175px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 9px 14px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-text-primary, #111827);
  cursor: pointer;
}

.demo-cred {
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-primary, #111827);
}

.demo-role {
  padding: 2px 9px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 700;
}

.demo-role.buyer {
  background: rgba(15, 23, 42, 0.06);
  border: 1px solid rgba(15, 23, 42, 0.14);
  color: #111827;
}

.demo-role.admin {
  background: #111827;
  border: 1px solid #111827;
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
}

@media (max-width: 480px) {
  .login-card-inner {
    padding: 24px 18px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .auth-tab-btn {
    transition: none;
  }
}
</style>
