<template>
  <div class="glass-page-container profile-page">
    <!-- OpenFeign 浅琥珀商务玻璃容错降级提示条 -->
    <div
      v-if="overview && overview.degraded === true"
      class="degraded-banner"
      role="status"
      aria-live="polite"
    >
      <span class="glass-icon-box glass-icon-box--amber" aria-hidden="true">
        <el-icon :size="20"><WarningFilled /></el-icon>
      </span>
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
      <!-- 顶部白瓷液态玻璃个人资料卡 -->
      <LiquidGlass
        tag="section"
        aria-labelledby="profile-heading"
        class="profile-hero-lg"
        :corner-radius="24"
        :displacement-scale="46"
        :aberration-intensity="1.6"
        :blur-amount="3"
        :elasticity="0.08"
        :hover-scale="1.008"
      >
        <div class="profile-hero-inner">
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
                  <span class="status-dot" aria-hidden="true" />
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
                  <span>手机号：<strong class="meta-phone">{{ profileUser.phone || '未绑定' }}</strong></span>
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
            <el-button type="primary" size="large" class="glass-btn-primary" @click="openEditDialog">
              <el-icon aria-hidden="true"><Edit /></el-icon>
              <span>编辑资料 / 修改密码</span>
            </el-button>
            <el-button
              v-if="profileUser.role === 'ADMIN'"
              size="large"
              class="glass-btn-secondary"
              @click="$router.push('/admin/products')"
            >
              <el-icon aria-hidden="true"><Setting /></el-icon>
              <span>进入管理后台</span>
            </el-button>
          </div>
        </div>
      </LiquidGlass>

      <!-- 跨服务概览白瓷商务统计网格（6 张卡片，gap: 24px） -->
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
              <span class="glass-icon-box glass-icon-box--cyan stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Location /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">收货地址簿</span>
                  <span class="source-pill">用户服务</span>
                </div>
                <div class="stat-number">{{ overview.addressCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">管理地址 →</span>
                </div>
              </div>
            </article>
          </router-link>

          <router-link to="/tickets" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <span class="glass-icon-box glass-icon-box--indigo stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Service /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">进行中工单</span>
                  <span class="source-pill">客服工单</span>
                </div>
                <div class="stat-number">{{ overview.openTicketCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">查看工单 →</span>
                </div>
              </div>
            </article>
          </router-link>

          <router-link to="/orders" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <span class="glass-icon-box glass-icon-box--amber stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Wallet /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">待支付订单</span>
                  <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                    {{ overview.degraded ? '订单 · 降级' : '订单服务' }}
                  </span>
                </div>
                <div class="stat-number">{{ overview.unpaidOrderCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">查看订单 →</span>
                  <span class="stat-hint">Feign 跨服务聚合</span>
                </div>
              </div>
            </article>
          </router-link>

          <router-link to="/orders" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <span class="glass-icon-box glass-icon-box--cyan stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Box /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">待收货订单</span>
                  <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                    {{ overview.degraded ? '订单 · 降级' : '订单服务' }}
                  </span>
                </div>
                <div class="stat-number">{{ overview.toReceiveOrderCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">查看订单 →</span>
                  <span class="stat-hint">Feign 跨服务聚合</span>
                </div>
              </div>
            </article>
          </router-link>

          <router-link to="/orders" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <span class="glass-icon-box glass-icon-box--emerald stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Document /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">累计订单</span>
                  <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                    {{ overview.degraded ? '订单 · 降级' : '订单服务' }}
                  </span>
                </div>
                <div class="stat-number">{{ overview.totalOrderCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">查看订单 →</span>
                  <span class="stat-hint">历史交易汇总</span>
                </div>
              </div>
            </article>
          </router-link>

          <router-link to="/coupons" class="stat-link-wrap">
            <article class="glass-card stat-card is-interactive">
              <span class="glass-icon-box glass-icon-box--neutral stat-icon-left" aria-hidden="true">
                <el-icon :size="20"><Ticket /></el-icon>
              </span>
              <div class="stat-content">
                <div class="stat-top">
                  <span class="stat-name">可用优惠券</span>
                  <span class="source-pill" :class="{ 'is-degraded': overview.degraded }">
                    {{ overview.degraded ? '营销 · 降级' : '营销服务' }}
                  </span>
                </div>
                <div class="stat-number">{{ overview.availableCouponCount ?? 0 }}</div>
                <div class="stat-bottom">
                  <span class="stat-cta">去领券 / 查看 →</span>
                  <span class="stat-hint">营销活动资产</span>
                </div>
              </div>
            </article>
          </router-link>
        </div>
      </section>
    </template>

    <!-- 编辑资料 / 修改密码白瓷玻璃弹窗 -->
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
import LiquidGlass from '@/components/LiquidGlass.vue'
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
  gap: 28px;
}

/* ==================== 浅琥珀商务玻璃容错降级提示条 ==================== */
.degraded-banner {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 22px;
  border-radius: 18px;
  background: rgba(245, 158, 11, 0.08);
  -webkit-backdrop-filter: blur(16px) saturate(140%);
  backdrop-filter: blur(16px) saturate(140%);
  border: 1px solid rgba(180, 83, 9, 0.22);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.72), 0 6px 20px -6px rgba(180, 83, 9, 0.08);
  color: #92400E;
}

.degraded-copy {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.degraded-title {
  font-size: 0.9375rem;
  font-weight: 700;
  color: #92400E;
}

.degraded-desc {
  margin: 0;
  font-size: 0.875rem;
  line-height: 1.55;
  color: #92400E;
  opacity: 0.9;
}

.profile-skeleton {
  padding: 28px;
  border-radius: 24px;
}

/* ==================== 顶部白瓷液态玻璃个人资料卡 ==================== */
.profile-hero-lg {
  display: block;
  inline-size: 100%;
}

.profile-hero-inner {
  padding: 30px 32px;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
}

.profile-identity {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 22px;
  min-inline-size: 0;
}

.avatar-badge {
  inline-size: 72px;
  block-size: 72px;
  border-radius: 20px;
  background: var(--glass-accent-gradient, linear-gradient(180deg, #1F2937 0%, #111827 100%));
  border: 1px solid rgba(15, 23, 42, 0.14);
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
  font-size: 1.875rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.20), 0 12px 26px -8px rgba(15, 23, 42, 0.28);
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
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.role-badge {
  padding: 4px 12px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 700;
}

.role-badge.is-user {
  background: rgba(15, 23, 42, 0.05);
  border: 1px solid rgba(15, 23, 42, 0.12);
  color: #374151;
}

.role-badge.is-admin {
  background: #111827;
  border: 1px solid #111827;
  color: #FFFFFF;
  text-shadow: var(--glass-text-halo-dark);
}

.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 11px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(4, 120, 87, 0.08);
  border: 1px solid rgba(4, 120, 87, 0.20);
  color: #047857;
}

.status-dot {
  inline-size: 6px;
  block-size: 6px;
  border-radius: 9999px;
  background: #059669;
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 22px;
  align-items: center;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.meta-item strong {
  color: var(--glass-text-primary, #111827);
}

.meta-phone {
  font-variant-numeric: tabular-nums;
}

.privacy-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px 10px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  background: rgba(4, 120, 87, 0.08);
  border: 1px solid rgba(4, 120, 87, 0.20);
  color: #047857;
}

.profile-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

/* ==================== 跨服务聚合概览网格 ==================== */
.overview-section {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-end;
  gap: 14px;
}

.section-title {
  margin: 0;
  font-size: 1.3125rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--glass-text-primary, #111827);
}

.section-subtitle {
  margin: 5px 0 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #4B5563);
}

.refresh-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 18px;
  font-size: 0.8125rem;
  font-weight: 600;
  cursor: pointer;
}

.refresh-btn:focus-visible,
.stat-link-wrap:focus-visible {
  outline: 2px solid var(--glass-accent, #111827);
  outline-offset: 2px;
  border-radius: 16px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(290px, 1fr));
  gap: 24px;
}

.stat-link-wrap {
  text-decoration: none;
  color: inherit;
  display: block;
}

.stat-card {
  padding: 22px;
  border-radius: 16px;
  display: flex;
  align-items: flex-start;
  gap: 18px;
  block-size: 100%;
  box-sizing: border-box;
}

.stat-card.is-interactive {
  cursor: pointer;
  border-color: rgba(15, 23, 42, 0.11);
}

.stat-card.is-interactive:hover {
  border-color: rgba(15, 23, 42, 0.24);
}

.stat-icon-left {
  margin-block-start: 2px;
}

.stat-content {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
  min-inline-size: 0;
}

.stat-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.stat-name {
  font-size: 0.9375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #111827);
}

.source-pill {
  padding: 3px 10px;
  border-radius: 9999px;
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #4B5563);
  background: rgba(15, 23, 42, 0.045);
  border: 1px solid rgba(15, 23, 42, 0.08);
  white-space: nowrap;
}

.source-pill.is-degraded {
  color: #92400E;
  background: rgba(245, 158, 11, 0.09);
  border-color: rgba(180, 83, 9, 0.22);
}

.stat-number {
  font-size: 2.125rem;
  font-weight: 800;
  line-height: 1.1;
  font-variant-numeric: tabular-nums;
  color: var(--glass-text-primary, #111827);
  letter-spacing: -0.025em;
}

.stat-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.stat-cta {
  font-size: 0.8125rem;
  font-weight: 700;
  color: var(--glass-text-primary, #111827);
}

.stat-hint {
  font-size: 0.75rem;
  color: var(--glass-text-muted, #6B7280);
}

@media (max-width: 640px) {
  .profile-hero-inner {
    padding: 22px 18px;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
