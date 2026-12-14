<template>
  <section class="admin-page" aria-labelledby="admin-users-heading">
    <!-- 顶部玻璃标题栏 -->
    <header class="glass-header-bar page-header">
      <div class="header-main">
        <div class="header-title-row">
          <h1 id="admin-users-heading" class="page-title">用户管理</h1>
          <span class="glass-pill count-pill">共 {{ total }} 位用户</span>
        </div>
        <p class="page-subtitle">
          检索平台注册账号、脱敏联系方式与角色权限，支持安全启停账号状态
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="fetchUsers" :loading="loading">
          刷新列表
        </el-button>
      </div>
    </header>

    <!-- 顶部玻璃筛选条 -->
    <div role="search" class="glass-panel filter-panel" aria-label="用户筛选条件">
      <el-form
        :model="filters"
        class="filter-form"
        @submit.prevent="handleSearch"
      >
        <div class="filter-grid">
          <el-form-item label="关键词" class="filter-item filter-item--grow">
            <el-input
              v-model="filters.keyword"
              placeholder="搜索用户名 / 昵称 / 手机号"
              clearable
              :prefix-icon="SearchIcon"
              autocorrect="off"
              autocapitalize="none"
              spellcheck="false"
              @clear="handleSearch"
            />
          </el-form-item>

          <el-form-item label="角色" class="filter-item">
            <el-select
              v-model="filters.role"
              placeholder="全部角色"
              clearable
              class="filter-select"
            >
              <el-option label="全部角色" value="" />
              <el-option label="普通用户 (USER)" value="USER" />
              <el-option label="管理员 (ADMIN)" value="ADMIN" />
            </el-select>
          </el-form-item>

          <el-form-item label="状态" class="filter-item">
            <el-select
              v-model="filters.status"
              placeholder="全部状态"
              clearable
              class="filter-select"
            >
              <el-option label="全部状态" value="" />
              <el-option label="正常 (1)" :value="1" />
              <el-option label="禁用 (0)" :value="0" />
            </el-select>
          </el-form-item>

          <div class="filter-buttons">
            <el-button type="primary" native-type="submit" :icon="SearchIcon">
              查询
            </el-button>
            <el-button native-type="button" :icon="Refresh" @click="handleReset">
              重置
            </el-button>
          </div>
        </div>
      </el-form>
    </div>

    <!-- 磨砂玻璃数据表格 -->
    <div class="glass-panel table-panel">
      <div class="table-scroll" tabindex="0" role="region" aria-label="用户列表表格">
        <el-table
          v-loading="loading"
          :data="tableData"
          row-key="id"
          style="width: 100%"
          empty-text="暂无匹配的用户数据"
        >
          <el-table-column prop="id" label="ID" width="84" align="center">
            <template #default="{ row }">
              <span class="mono-num">#{{ row.id }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="username" label="用户名" min-width="150">
            <template #default="{ row }">
              <div class="user-cell">
                <span
                  class="user-avatar"
                  :class="{ 'user-avatar--admin': row.role === 'ADMIN' }"
                  aria-hidden="true"
                >
                  {{ getInitial(row.nickname || row.username) }}
                </span>
                <div class="user-identity">
                  <span class="user-username">{{ row.username }}</span>
                  <span v-if="isCurrentAdmin(row)" class="self-badge">当前账号</span>
                </div>
              </div>
            </template>
          </el-table-column>

          <el-table-column prop="nickname" label="昵称" min-width="130">
            <template #default="{ row }">
              <span class="text-primary">{{ row.nickname || '未设置' }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="phone" label="脱敏手机号" min-width="145">
            <template #default="{ row }">
              <span class="mono-num phone-text">{{ row.phone || '未绑定' }}</span>
            </template>
          </el-table-column>

          <el-table-column prop="role" label="角色" width="130" align="center">
            <template #default="{ row }">
              <el-tag
                :type="row.role === 'ADMIN' ? 'danger' : 'primary'"
                effect="light"
                round
                class="role-tag"
              >
                <el-icon class="tag-icon" aria-hidden="true">
                  <Lock v-if="row.role === 'ADMIN'" />
                  <User v-else />
                </el-icon>
                <span>{{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
              </el-tag>
            </template>
          </el-table-column>

          <el-table-column prop="status" label="账号状态" width="160" align="center">
            <template #default="{ row }">
              <el-tooltip
                :disabled="!isCurrentAdmin(row)"
                content="不能禁用当前登录管理员自身"
                placement="top"
              >
                <div class="status-switch-wrap">
                  <el-switch
                    v-model="row.status"
                    :active-value="1"
                    :inactive-value="0"
                    :disabled="isCurrentAdmin(row)"
                    :loading="Boolean(statusLoadingMap[row.id])"
                    :before-change="() => handleToggleStatus(row)"
                    :aria-label="`切换用户 ${row.username} 状态`"
                  />
                  <span
                    class="status-label"
                    :class="row.status === 1 ? 'status-label--ok' : 'status-label--off'"
                  >
                    {{ row.status === 1 ? '正常' : '禁用' }}
                  </span>
                </div>
              </el-tooltip>
            </template>
          </el-table-column>

          <el-table-column prop="createTime" label="注册时间" min-width="175">
            <template #default="{ row }">
              <span class="mono-num time-text">{{ formatDateTime(row.createTime) }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <footer class="table-footer">
        <span class="footer-summary">
          第 {{ pagination.pageNum }} 页 · 当前展示 {{ tableData.length }} / 共 {{ total }} 条
        </span>
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          background
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="fetchUsers"
        />
      </footer>
    </div>
  </section>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Lock, Refresh, Search as SearchIcon, User } from '@element-plus/icons-vue'
import { adminPageUsers, adminUpdateUserStatus } from '@/api/user'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const loading = ref(false)
const tableData = ref([])
const total = ref(0)
const statusLoadingMap = reactive({})

const filters = reactive({
  keyword: '',
  role: '',
  status: ''
})

const pagination = reactive({
  pageNum: 1,
  pageSize: 10
})

const isCurrentAdmin = (row) => {
  const currentId = userStore.userInfo?.id
  return currentId != null && row?.id != null && String(row.id) === String(currentId)
}

const getInitial = (name) => {
  if (!name) return '?'
  return String(name).trim().charAt(0).toUpperCase()
}

const formatDateTime = (val) => {
  if (!val) return '-'
  return String(val).replace('T', ' ').slice(0, 19)
}

const buildQueryParams = () => {
  const params = {
    pageNum: pagination.pageNum,
    pageSize: pagination.pageSize
  }
  const kw = filters.keyword.trim()
  if (kw) params.keyword = kw
  if (filters.role) params.role = filters.role
  if (filters.status !== '' && filters.status !== null && filters.status !== undefined) {
    params.status = filters.status
  }
  return params
}

const fetchUsers = async () => {
  loading.value = true
  try {
    const res = await adminPageUsers(buildQueryParams())
    const page = res.data || {}
    tableData.value = Array.isArray(page.records) ? page.records : []
    total.value = Number(page.total || 0)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.pageNum = 1
  fetchUsers()
}

const handleReset = () => {
  filters.keyword = ''
  filters.role = ''
  filters.status = ''
  pagination.pageNum = 1
  fetchUsers()
}

const handleSizeChange = () => {
  pagination.pageNum = 1
  fetchUsers()
}

const handleToggleStatus = async (row) => {
  if (isCurrentAdmin(row)) {
    ElMessage.warning('不能禁用当前登录管理员自身')
    return false
  }
  const nextStatus = row.status === 1 ? 0 : 1
  statusLoadingMap[row.id] = true
  try {
    await adminUpdateUserStatus(row.id, nextStatus)
    ElMessage.success(nextStatus === 1 ? `已启用用户 ${row.username}` : `已禁用用户 ${row.username}`)
    return true
  } catch {
    return false
  } finally {
    statusLoadingMap[row.id] = false
  }
}

onMounted(() => {
  fetchUsers()
})
</script>

<style scoped>
.admin-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 14px;
  padding: 18px 22px;
  border-radius: 18px;
}

.header-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.header-title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: 1.375rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
  letter-spacing: -0.01em;
}

.page-subtitle {
  margin: 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.count-pill {
  min-block-size: auto;
  padding: 4px 12px;
  font-size: 0.8125rem;
  font-weight: 600;
  color: var(--glass-accent, #2563eb);
  pointer-events: none;
}

.filter-panel {
  padding: 18px 22px 6px;
  border-radius: 18px;
}

.filter-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 12px 16px;
}

.filter-item {
  margin-bottom: 12px;
}

.filter-item--grow {
  flex: 1 1 260px;
}

.filter-select {
  width: 170px;
}

.filter-buttons {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  margin-inline-start: auto;
}

.table-panel {
  padding: 16px 20px 18px;
  border-radius: 20px;
}

.table-scroll {
  overflow-x: auto;
  border-radius: 14px;
}

.table-scroll:focus-visible {
  outline: 2px solid var(--glass-accent, #2563eb);
  outline-offset: 2px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 0.8125rem;
  font-weight: 700;
  color: #1d4ed8;
  background: rgba(37, 99, 235, 0.12);
  border: 1px solid rgba(37, 99, 235, 0.2);
  flex-shrink: 0;
}

.user-avatar--admin {
  color: #be123c;
  background: rgba(225, 29, 72, 0.12);
  border-color: rgba(225, 29, 72, 0.22);
}

.user-identity {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.user-username {
  font-weight: 600;
  color: var(--glass-text-primary, #0f172a);
}

.self-badge {
  font-size: 0.72rem;
  padding: 1px 7px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.12);
  color: #1d4ed8;
  font-weight: 600;
}

.text-primary {
  color: var(--glass-text-primary, #0f172a);
}

.mono-num {
  font-variant-numeric: tabular-nums;
}

.phone-text,
.time-text {
  color: var(--glass-text-secondary, #475569);
  font-size: 0.875rem;
}

.role-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.tag-icon {
  vertical-align: middle;
}

.status-switch-wrap {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.status-label {
  font-size: 0.8125rem;
  font-weight: 600;
  min-width: 28px;
  text-align: left;
}

.status-label--ok {
  color: #059669;
}

.status-label--off {
  color: #dc2626;
}

.table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid rgba(148, 163, 184, 0.2);
}

.footer-summary {
  font-size: 0.8125rem;
  color: var(--glass-text-secondary, #475569);
}
</style>
