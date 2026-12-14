<template>
  <div class="glass-page-container profile-page">
    <!-- OpenFeign 容错降级提示横幅 -->
    <div
      v-if="overview && overview.degraded === true"
      class="degraded-banner"
      role="status"
      aria-live="polite"
    >
      <el-icon class="degraded-icon" aria-hidden="true"><WarningFilled /></el-icon>
      <div class="degraded-copy">
        <strong class="degraded-title">跨服务容错降级提示</strong>
        <p class="degraded-desc">
          订单或营销微服务暂未联机，系统已通过 OpenFeign 容错降级返回默认值，核心个人中心功能正常可用
        </p>
      </div>
    </div>

    <!-- 骨架屏加载态 -->
    <section v-if="loading" class="glass-panel profile-skeleton">
      <el-skeleton animated :rows="6" />
    </section>

    <template v-else-if="overview">
      <!-- 顶部个人资料玻璃卡 -->
      <section class="glass-panel profile-hero" aria-labelledby="profile-heading">
        <div class="profile-identity">
          <div class="avatar-badge" aria-hidden="true">
            {{ avatarInitial }}
          </div>

          <div class="identity-info">
            <div class="name-row">
              <h1 id="profile-heading" class="profile-nickname">
                {{ profileUser.nickname || profileUser.username || 'CloudMall 用户' }}
              </h1>
              <span
                class="role-badge"
                :class="profileUser.role === 'ADMIN' ? 'is-admin' : 'is-user'"
              >
                {{ profileUser.role === 'ADMIN' ? '平台管理员' : '认证买家' }}
              </span>
              <span class="status-badge">
                {{ profileUser.status === 1 ? '账号正常' : '已受限' }}
              </span>
            </div>

            <div class="meta-row">
              <span class="meta-item">
                <el-icon aria-hidden="true"><User /></el-icon>
                <span>用户名：<strong>{{ profileUser.username || '-' }}</strong></span>
              </span>

              <span class="meta-item">
                <el-icon aria-hidden="true"><Iphone /></el-icon>
                <span>手机号：<strong>{{ profileUser.phone || '未绑定' }}</strong></span>
                <span v-if="profileUser.phone" class="privacy-pill">
                  <el-icon aria-hidden="true"><Lock /></el-icon>
                  已隐私脱敏
                </span>
              </span>

              <span v-if="profileUser.createTime" class="meta-item">
                <el-icon aria-hidden="true"><Calendar /></el-icon>
                <span>注册时间：{{ formatTime(profileUser.createTime) }}</span>
              </span>
            </div>
          </div>
        </div>

        <div class="profile-actions">
          <el-button type="primary" size="large" @click="openEditDialog">
            <el-icon aria-hidden="true"><Edit /></el-icon>
            <span>编辑资料 / 修改密码</span>
          </el-button>
          <el-button
            v-if="profileUser.role === 'ADMIN'"
            size="large"
            @click="$router.push('/admin/products')"
          >
            <el-icon aria-hidden="true"><Setting /></el-icon>
            <span>进入管理后台</span>
          </el-button>
        </div>
      </section>

      <!-- 跨服务概览玻璃统计网格 -->
      <section class="overview-section" aria-labelledby="overview-heading">
        <div class="section-header">
          <div>
            <h2 id="overview-heading" class="section-title">个人中心跨服务聚合概览</h2>
            <p class="section-subtitle">
              实时汇总用户服务、工单系统，以及通过 OpenFeign 聚合的订单与营销服务指标
            </p>
          </div>
          <button
            type="button"
            class="glass-pill refresh-btn"
            :disabled="loading"
            @click="fetchOverview"
          >
            <el-icon aria-hidden="true"><Refresh /></el-icon>
            <span>刷新数据</span>
          </button>
        </div>

        <div class="stats-grid">
          <router-link to="/addresses" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <div class="stat-top">
                <span class="stat-icon-box tone-blue" aria-hidden="true">
                  <el-icon><Location /></el-icon>
                </span>
                <span class="source-pill">用户服务</span>
              </div>
              <div class="stat-number">{{ overview.addressCount ?? 0 }}</div>
              <div class="stat-bottom">
                <span class="stat-name">收货地址</span>
                <span class="stat-cta">管理地址 →</span>
              </div>
            </article>
          </router-link>

          <router-link to="/tickets" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <div class="stat-top">
                <span class="stat-icon-box tone-cyan" aria-hidden="true">
                  <el-icon><Service /></el-icon>
                </span>
                <span class="source-pill">客服工单</span>
              </div>
              <div class="stat-number">{{ overview.openTicketCount ?? 0 }}</div>
              <div class="stat-bottom">
                <span class="stat-name">进行中工单</span>
                <span class="stat-cta">查看工单 →</span>
              </div>
            </article>
          </router-link>

          <article class="glass-card stat-card">
            <div class="stat-top">
              <span class="stat-icon-box tone-amber" aria-hidden="true">
                <el-icon><Wallet /></el-icon>
              </span>
              <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                {{ overview.degraded ? '订单服务 · 降级' : '订单服务' }}
              </span>
            </div>
            <div class="stat-number">{{ overview.unpaidOrderCount ?? 0 }}</div>
            <div class="stat-bottom">
              <span class="stat-name">待支付订单</span>
              <span class="stat-hint">Feign 跨服务聚合</span>
            </div>
          </article>

          <article class="glass-card stat-card">
            <div class="stat-top">
              <span class="stat-icon-box tone-indigo" aria-hidden="true">
                <el-icon><Box /></el-icon>
              </span>
              <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                {{ overview.degraded ? '订单服务 · 降级' : '订单服务' }}
              </span>
            </div>
            <div class="stat-number">{{ overview.toReceiveOrderCount ?? 0 }}</div>
            <div class="stat-bottom">
              <span class="stat-name">待收货订单</span>
              <span class="stat-hint">Feign 跨服务聚合</span>
            </div>
          </article>

          <article class="glass-card stat-card">
            <div class="stat-top">
              <span class="stat-icon-box tone-emerald" aria-hidden="true">
                <el-icon><Document /></el-icon>
              </span>
              <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                {{ overview.degraded ? '订单服务 · 降级' : '订单服务' }}
              </span>
            </div>
            <div class="stat-number">{{ overview.totalOrderCount ?? 0 }}</div>
            <div class="stat-bottom">
              <span class="stat-name">累计订单</span>
              <span class="stat-hint">历史交易汇总</span>
            </div>
          </article>

          <article class="glass-card stat-card">
            <div class="stat-top">
              <span class="stat-icon-box tone-rose" aria-hidden="true">
                <el-icon><Ticket /></el-icon>
              </span>
              <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                {{ overview.degraded ? '营销服务 · 降级' : '营销服务' }}
              </span>
            </div>
            <div class="stat-number">{{ overview.availableCouponCount ?? 0 }}</div>
            <div class="stat-bottom">
              <span class="stat-name">可用优惠券</span>
              <span class="stat-hint">营销活动资产</span>
            </div>
          </article>
        </div>
      </section>
    </template>

    <!-- 编辑资料 / 修改密码玻璃弹窗 -->
    <el-dialog
      v-model="editDialogVisible"
      title="编辑个人资料与登录密码"
      width="500px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <el-form
        ref="editFormRef"
        :model="editForm"
        :rules="editRules"
        label-position="top"
        @submit.prevent="handleSaveProfile"
      >
        <el-form-item label="用户昵称" prop="nickname">
          <el-input
            v-model.trim="editForm.nickname"
            placeholder="请输入展示昵称"
            maxlength="50"
            autocomplete="name"
            clearable
          />
        </el-form-item>

        <el-form-item label="更换手机号（选填，留空则保持原号码不变）" prop="phone">
          <el-input
            v-model.trim="editForm.phone"
            :placeholder="`当前：${profileUser.phone || '未绑定'}，如需修改请输入11位手机号`"
            maxlength="11"
            inputmode="tel"
            autocomplete="tel"
            clearable
          />
        </el-form-item>

        <el-divider content-position="left">修改登录密码（可选）</el-divider>

        <el-form-item label="原密码" prop="oldPassword">
          <el-input
            v-model="editForm.oldPassword"
            type="password"
            placeholder="仅在修改密码时需要填写原密码"
            autocomplete="current-password"
            show-password
          />
        </el-form-item>

        <el-form-item label="新密码（6~32位）" prop="newPassword">
          <el-input
            v-model="editForm.newPassword"
            type="password"
            placeholder="留空则不修改登录密码"
            autocomplete="new-password"
            maxlength="32"
            show-password
          />
        </el-form-item>

        <el-form-item label="确认新密码" prop="confirmNewPassword">
          <el-input
            v-model="editForm.confirmNewPassword"
            type="password"
            placeholder="请再次输入新密码"
            autocomplete="new-password"
            maxlength="32"
            show-password
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSaveProfile">
          保存修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Box,
  Calendar,
  Document,
  Edit,
  Iphone,
  Location,
  Lock,
  Refresh,
  Service,
  Setting,
  Ticket,
  User,
  Wallet,
  WarningFilled
} from '@element-plus/icons-vue'
import { getProfileOverview, updateProfile } from '@/api/user'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = ref(false)
const saving = ref(false)
const overview = ref(null)
const editDialogVisible = ref(false)
const editFormRef = ref(null)

const editForm = reactive({
  nickname: '',
  phone: '',
  oldPassword: '',
  newPassword: '',
  confirmNewPassword: ''
})

const profileUser = computed(() => overview.value?.user || userStore.userInfo || {})

const avatarInitial = computed(() => {
  const source = profileUser.value.nickname || profileUser.value.username || 'U'
  return String(source).trim().charAt(0).toUpperCase()
})

const validatePhone = (_rule, value, callback) => {
  if (!value) {
    callback()
    return
  }
  if (!/^1\d{10}$/.test(value)) {
    callback(new Error('请输入有效的 11 位大陆手机号'))
    return
  }
  callback()
}

const validateOldPassword = (_rule, value, callback) => {
  if (editForm.newPassword && !value) {
    callback(new Error('修改密码时必须输入原密码'))
    return
  }
  callback()
}

const validateNewPassword = (_rule, value, callback) => {
  if (!value) {
    callback()
    return
  }
  if (value.length < 6 || value.length > 32) {
    callback(new Error('新密码长度需在 6~32 个字符之间'))
    return
  }
  callback()
}

const validateConfirmNewPassword = (_rule, value, callback) => {
  if (!editForm.newPassword) {
    callback()
    return
  }
  if (value !== editForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
    return
  }
  callback()
}

const editRules = {
  nickname: [
    { required: true, message: '昵称不能为空', trigger: 'blur' },
    { max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' }
  ],
  phone: [{ validator: validatePhone, trigger: 'blur' }],
  oldPassword: [{ validator: validateOldPassword, trigger: 'blur' }],
  newPassword: [{ validator: validateNewPassword, trigger: 'blur' }],
  confirmNewPassword: [{ validator: validateConfirmNewPassword, trigger: 'blur' }]
}

const formatTime = (raw) => {
  if (!raw) return '-'
  return String(raw).replace('T', ' ').slice(0, 19)
}

const fetchOverview = async () => {
  loading.value = true
  try {
    const res = await getProfileOverview()
    overview.value = res.data || null
    if (res.data?.user && userStore.token) {
      userStore.setAuth(userStore.token, res.data.user)
    }
  } catch {
    // 错误已由 axios 响应拦截器提示
  } finally {
    loading.value = false
  }
}

const openEditDialog = () => {
  editForm.nickname = profileUser.value.nickname || ''
  editForm.phone = ''
  editForm.oldPassword = ''
  editForm.newPassword = ''
  editForm.confirmNewPassword = ''
  editDialogVisible.value = true
}

const handleSaveProfile = async () => {
  if (!editFormRef.value || saving.value) return
  try {
    await editFormRef.value.validate()
  } catch {
    return
  }

  saving.value = true
  try {
    const payload = {
      nickname: editForm.nickname
    }
    // 仅当用户主动输入新手机号时才传 phone，避免用空串覆盖或把脱敏手机号传回后端
    if (editForm.phone) {
      payload.phone = editForm.phone
    }
    if (editForm.newPassword) {
      payload.oldPassword = editForm.oldPassword
      payload.newPassword = editForm.newPassword
    }

    const res = await updateProfile(payload)
    if (res.data && userStore.token) {
      userStore.setAuth(userStore.token, res.data)
    }
    ElMessage.success('个人资料已更新')
    editDialogVisible.value = false
    await fetchOverview()
  } catch {
    // 错误已由 axios 响应拦截器提示
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  fetchOverview()
})
</script>

<style scoped>
.profile-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.degraded-banner {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 16px 20px;
  border-radius: 18px;
  background: rgba(254, 243, 199, 0.76);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
  border: 1px solid rgba(245, 158, 11, 0.45);
  box-shadow: 0 10px 28px rgba(217, 119, 6, 0.12);
  color: #92400e;
}

.degraded-icon {
  font-size: 1.5rem;
  color: #d97706;
  margin-block-start: 2px;
  flex-shrink: 0;
}

.degraded-copy {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.degraded-title {
  font-size: 0.9375rem;
  font-weight: 700;
  color: #78350f;
}

.degraded-desc {
  margin: 0;
  font-size: 0.875rem;
  line-height: 1.55;
  color: #92400e;
}

.profile-skeleton {
  padding: 28px;
  border-radius: 24px;
}

.profile-hero {
  padding: 28px;
  border-radius: 24px;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 22px;
}

.profile-identity {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 20px;
  min-inline-size: 0;
}

.avatar-badge {
  inline-size: 72px;
  block-size: 72px;
  border-radius: 22px;
  background: var(--glass-accent-gradient, linear-gradient(135deg, #2563eb 0%, #06b6d4 100%));
  color: #ffffff;
  font-size: 1.875rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 12px 26px rgba(37, 99, 235, 0.28);
}

.identity-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-inline-size: 0;
}

.name-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.profile-nickname {
  margin: 0;
  font-size: 1.625rem;
  font-weight: 800;
  color: var(--glass-text-primary, #0f172a);
}

.role-badge {
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 700;
}

.role-badge.is-user {
  background: rgba(37, 99, 235, 0.14);
  color: #1d4ed8;
}

.role-badge.is-admin {
  background: linear-gradient(135deg, rgba(37, 99, 235, 0.18), rgba(6, 182, 212, 0.24));
  color: #0e7490;
}

.status-badge {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(16, 185, 129, 0.14);
  color: #047857;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 22px;
  align-items: center;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.meta-item strong {
  color: var(--glass-text-primary, #0f172a);
}

.privacy-pill {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(16, 185, 129, 0.12);
  color: #047857;
}

.profile-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.overview-section {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-end;
  gap: 12px;
}

.section-title {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--glass-text-primary, #0f172a);
}

.section-subtitle {
  margin: 4px 0 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.refresh-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
  background: var(--glass-bg, rgba(255, 255, 255, 0.68));
  color: var(--glass-text-primary, #0f172a);
  font-size: 0.8125rem;
  font-weight: 600;
  cursor: pointer;
}

.refresh-btn:hover {
  color: var(--glass-accent, #2563eb);
}

.refresh-btn:focus-visible,
.stat-link-wrap:focus-visible {
  outline: 2px solid var(--glass-accent, #2563eb);
  outline-offset: 2px;
  border-radius: 20px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 18px;
}

.stat-link-wrap {
  text-decoration: none;
  color: inherit;
  display: block;
}

.stat-card {
  padding: 20px 22px;
  border-radius: 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  block-size: 100%;
  box-sizing: border-box;
}

.stat-card.is-interactive {
  cursor: pointer;
  border-color: rgba(37, 99, 235, 0.25);
}

.stat-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.stat-icon-box {
  inline-size: 42px;
  block-size: 42px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  font-size: 1.25rem;
}

.tone-blue {
  background: rgba(37, 99, 235, 0.14);
  color: #2563eb;
}

.tone-cyan {
  background: rgba(6, 182, 212, 0.16);
  color: #0891b2;
}

.tone-amber {
  background: rgba(245, 158, 11, 0.16);
  color: #d97706;
}

.tone-indigo {
  background: rgba(99, 102, 241, 0.16);
  color: #4f46e5;
}

.tone-emerald {
  background: rgba(16, 185, 129, 0.16);
  color: #059669;
}

.tone-rose {
  background: rgba(225, 29, 72, 0.14);
  color: #e11d48;
}

.source-pill {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #475569);
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid rgba(148, 163, 184, 0.28);
}

.source-pill.is-degraded {
  color: #b45309;
  background: rgba(254, 243, 199, 0.82);
  border-color: rgba(245, 158, 11, 0.35);
}

.stat-number {
  font-size: 2.125rem;
  font-weight: 800;
  line-height: 1.1;
  color: var(--glass-text-primary, #0f172a);
  letter-spacing: -0.02em;
}

.stat-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.stat-name {
  font-size: 0.9375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
}

.stat-cta {
  font-size: 0.8125rem;
  font-weight: 700;
  color: var(--glass-accent, #2563eb);
}

.stat-hint {
  font-size: 0.75rem;
  color: var(--glass-text-secondary, #475569);
}

@media (max-width: 640px) {
  .profile-hero {
    padding: 20px 18px;
  }
}
</style>
