<template>
  <div class="glass-page-container address-page">
    <!-- 顶部玻璃标题条 -->
    <header class="glass-panel page-header">
      <div>
        <h1 class="page-title">收货地址簿</h1>
        <p class="page-subtitle">
          共保存 <strong>{{ addresses.length }}</strong> 条收货地址 · 列表手机号已自动隐私脱敏展示
        </p>
      </div>
      <el-button type="primary" size="large" @click="openCreateDialog">
        <el-icon aria-hidden="true"><Plus /></el-icon>
        <span>新增收货地址</span>
      </el-button>
    </header>

    <!-- 骨架屏加载态 -->
    <section v-if="loading" class="address-grid" aria-label="正在加载收货地址">
      <div v-for="n in 3" :key="n" class="glass-card skeleton-card">
        <el-skeleton animated :rows="3" />
      </div>
    </section>

    <!-- 空状态 -->
    <section v-else-if="addresses.length === 0" class="glass-panel empty-panel">
      <el-empty description="您还没有保存任何收货地址">
        <el-button type="primary" @click="openCreateDialog">立即新增收货地址</el-button>
      </el-empty>
    </section>

    <!-- 地址玻璃卡片网格 -->
    <section v-else class="address-grid" aria-label="收货地址列表">
      <article
        v-for="addr in addresses"
        :key="addr.id"
        class="glass-card address-card"
        :class="{ 'is-default': addr.isDefault === 1 }"
      >
        <div class="card-head">
          <div class="receiver-info">
            <h2 class="receiver-name">{{ addr.receiverName }}</h2>
            <span class="receiver-phone">
              {{ addr.receiverPhoneMasked || addr.receiverPhone }}
            </span>
          </div>
          <span v-if="addr.isDefault === 1" class="default-badge">
            <el-icon aria-hidden="true"><StarFilled /></el-icon>
            默认地址
          </span>
        </div>

        <div class="card-body">
          <div class="region-line">
            <el-icon aria-hidden="true"><Location /></el-icon>
            <span>{{ addr.provinceCityArea }}</span>
          </div>
          <p class="detail-line">{{ addr.detailAddress }}</p>
        </div>

        <footer class="card-actions">
          <el-button
            v-if="addr.isDefault !== 1"
            text
            type="primary"
            :loading="actingId === addr.id"
            :aria-label="`将${addr.receiverName}的地址设为默认`"
            @click="handleSetDefault(addr)"
          >
            设为默认
          </el-button>
          <span v-else class="default-hint">当前默认收货地址</span>

          <div class="right-actions">
            <el-button
              text
              type="primary"
              :aria-label="`编辑${addr.receiverName}的收货地址`"
              @click="openEditDialog(addr)"
            >
              <el-icon aria-hidden="true"><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              text
              type="danger"
              :aria-label="`删除${addr.receiverName}的收货地址`"
              @click="handleDelete(addr)"
            >
              <el-icon aria-hidden="true"><Delete /></el-icon>
              删除
            </el-button>
          </div>
        </footer>
      </article>
    </section>

    <!-- 新增 / 编辑地址玻璃弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId ? '编辑收货地址' : '新增收货地址'"
      width="520px"
      destroy-on-close
      :close-on-click-modal="false"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="收货人姓名" prop="receiverName">
          <el-input
            v-model.trim="form.receiverName"
            placeholder="请输入收货人姓名"
            maxlength="50"
            autocomplete="name"
            clearable
          />
        </el-form-item>

        <el-form-item label="收货人手机号（11位）" prop="receiverPhone">
          <el-input
            v-model.trim="form.receiverPhone"
            placeholder="请输入 11 位大陆手机号码"
            maxlength="11"
            inputmode="tel"
            autocomplete="tel"
            clearable
          />
        </el-form-item>

        <el-form-item label="省 / 市 / 区" prop="provinceCityArea">
          <el-input
            v-model.trim="form.provinceCityArea"
            placeholder="例如：北京市 海淀区 / 上海市 浦东新区"
            maxlength="100"
            clearable
          />
        </el-form-item>

        <el-form-item label="详细地址" prop="detailAddress">
          <el-input
            v-model.trim="form.detailAddress"
            type="textarea"
            :rows="3"
            placeholder="街道、小区、楼栋及门牌号"
            maxlength="200"
            show-word-limit
            autocomplete="street-address"
          />
        </el-form-item>

        <el-form-item label="设为默认地址">
          <el-switch
            v-model="form.isDefault"
            :active-value="1"
            :inactive-value="0"
            active-text="默认"
            inactive-text="普通"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ editingId ? '保存修改' : '确认新增' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Edit, Location, Plus, StarFilled } from '@element-plus/icons-vue'
import {
  createAddress,
  deleteAddress,
  listAddresses,
  setDefaultAddress,
  updateAddress
} from '@/api/user'

const loading = ref(false)
const submitting = ref(false)
const actingId = ref(null)
const addresses = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const form = reactive({
  receiverName: '',
  receiverPhone: '',
  provinceCityArea: '',
  detailAddress: '',
  isDefault: 0
})

const rules = {
  receiverName: [
    { required: true, message: '请输入收货人姓名', trigger: 'blur' },
    { max: 50, message: '收货人姓名不能超过 50 个字符', trigger: 'blur' }
  ],
  receiverPhone: [
    { required: true, message: '请输入收货人手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入有效的 11 位大陆手机号', trigger: 'blur' }
  ],
  provinceCityArea: [
    { required: true, message: '请输入省市区信息', trigger: 'blur' },
    { max: 100, message: '省市区长度不能超过 100 个字符', trigger: 'blur' }
  ],
  detailAddress: [
    { required: true, message: '请输入详细地址', trigger: 'blur' },
    { max: 200, message: '详细地址长度不能超过 200 个字符', trigger: 'blur' }
  ]
}

const fetchAddresses = async () => {
  loading.value = true
  try {
    const res = await listAddresses()
    addresses.value = Array.isArray(res.data) ? res.data : []
  } catch {
    addresses.value = []
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  editingId.value = null
  form.receiverName = ''
  form.receiverPhone = ''
  form.provinceCityArea = ''
  form.detailAddress = ''
  form.isDefault = addresses.value.length === 0 ? 1 : 0
  dialogVisible.value = true
}

const openEditDialog = (addr) => {
  editingId.value = addr.id
  form.receiverName = addr.receiverName || ''
  // 编辑弹窗回填后端返回的原始 receiverPhone，避免提交脱敏字符串触发校验失败
  form.receiverPhone = addr.receiverPhone || ''
  form.provinceCityArea = addr.provinceCityArea || ''
  form.detailAddress = addr.detailAddress || ''
  form.isDefault = addr.isDefault === 1 ? 1 : 0
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value || submitting.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }

  submitting.value = true
  try {
    const payload = {
      receiverName: form.receiverName,
      receiverPhone: form.receiverPhone,
      provinceCityArea: form.provinceCityArea,
      detailAddress: form.detailAddress,
      isDefault: form.isDefault
    }
    if (editingId.value) {
      await updateAddress(editingId.value, payload)
      ElMessage.success('收货地址已更新')
    } else {
      await createAddress(payload)
      ElMessage.success('新增收货地址成功')
    }
    dialogVisible.value = false
    await fetchAddresses()
  } catch {
    // 错误已由拦截器统一提示
  } finally {
    submitting.value = false
  }
}

const handleSetDefault = async (addr) => {
  actingId.value = addr.id
  try {
    await setDefaultAddress(addr.id)
    ElMessage.success(`已将 ${addr.receiverName} 的地址设为默认`)
    await fetchAddresses()
  } catch {
    // 错误已由拦截器统一提示
  } finally {
    actingId.value = null
  }
}

const handleDelete = async (addr) => {
  try {
    await ElMessageBox.confirm(
      `确认删除「${addr.receiverName} · ${addr.provinceCityArea}」这条收货地址吗？`,
      '删除地址确认',
      {
        type: 'warning',
        confirmButtonText: '确认删除',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }

  try {
    await deleteAddress(addr.id)
    ElMessage.success('收货地址已删除')
    await fetchAddresses()
  } catch {
    // 错误已由拦截器统一提示
  }
}

onMounted(() => {
  fetchAddresses()
})
</script>

<style scoped>
.address-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.page-header {
  padding: 22px 26px;
  border-radius: 22px;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
}

.page-title {
  margin: 0;
  font-size: 1.5rem;
  font-weight: 800;
  color: var(--glass-text-primary, #0f172a);
}

.page-subtitle {
  margin: 5px 0 0;
  font-size: 0.875rem;
  color: var(--glass-text-secondary, #475569);
}

.address-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 18px;
}

.skeleton-card {
  padding: 22px;
  border-radius: 20px;
}

.empty-panel {
  padding: 48px 24px;
  border-radius: 22px;
}

.address-card {
  padding: 22px;
  border-radius: 20px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  border: 1px solid var(--glass-border, rgba(255, 255, 255, 0.78));
}

.address-card.is-default {
  border: 1.5px solid rgba(37, 99, 235, 0.55);
  background: linear-gradient(
    145deg,
    rgba(239, 246, 255, 0.86) 0%,
    rgba(255, 255, 255, 0.74) 60%,
    rgba(236, 254, 255, 0.8) 100%
  );
  box-shadow: 0 14px 32px rgba(37, 99, 235, 0.14);
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.receiver-info {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 8px 12px;
  min-inline-size: 0;
}

.receiver-name {
  margin: 0;
  font-size: 1.125rem;
  font-weight: 700;
  color: var(--glass-text-primary, #0f172a);
}

.receiver-phone {
  font-size: 0.9375rem;
  font-weight: 600;
  color: var(--glass-text-secondary, #475569);
  font-variant-numeric: tabular-nums;
}

.default-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 11px;
  border-radius: 999px;
  font-size: 0.75rem;
  font-weight: 700;
  color: #ffffff;
  background: var(--glass-accent-gradient, linear-gradient(135deg, #2563eb 0%, #06b6d4 100%));
  box-shadow: 0 6px 14px rgba(37, 99, 235, 0.25);
  flex-shrink: 0;
}

.card-body {
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex: 1;
}

.region-line {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 0.875rem;
  font-weight: 600;
  color: var(--glass-accent, #2563eb);
}

.detail-line {
  margin: 0;
  font-size: 0.9375rem;
  line-height: 1.55;
  color: var(--glass-text-secondary, #475569);
  word-break: break-word;
}

.card-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding-block-start: 12px;
  border-block-start: 1px solid rgba(148, 163, 184, 0.22);
}

.default-hint {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--glass-accent, #2563eb);
}

.right-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

@media (max-width: 600px) {
  .address-grid {
    grid-template-columns: 1fr;
  }

  .page-header {
    padding: 18px;
  }
}
</style>
