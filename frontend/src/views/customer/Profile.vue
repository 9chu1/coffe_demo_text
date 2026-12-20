<template>
  <div class="page profile-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">MY PROFILE</div>
        <h1 class="page-title">个人中心</h1>
        <p class="page-subtitle">管理你的基本资料，让每次点单都更顺手。</p>
      </div>
    </div>

    <div v-if="loading && !form" class="profile-grid">
      <div class="panel"><div class="skeleton" style="height: 260px; border-radius: 16px"></div></div>
      <div class="panel"><div class="skeleton" style="height: 260px; border-radius: 16px"></div></div>
    </div>

    <div v-else-if="loadError" class="empty-box panel">
      <div class="empty-icon"><el-icon><WarningFilled /></el-icon></div>
      <p class="empty-title">资料加载失败</p>
      <p class="empty-desc">{{ loadError }}</p>
      <el-button type="primary" round @click="loadData">重新加载</el-button>
    </div>

    <div v-else-if="form" class="profile-grid">
      <!-- 左侧名片 -->
      <aside class="panel profile-card">
        <div class="cover">
          <span class="cover-ring ring-1"></span>
          <span class="cover-ring ring-2"></span>
          <span class="cover-brand">BEAN &amp; BREW</span>
          <span class="cover-cup"><el-icon :size="24"><Coffee /></el-icon></span>
        </div>
        <div class="profile-identity">
          <div class="avatar-wrap">
            <el-avatar v-if="form.avatar" :size="86" :src="resolveImage(form.avatar)" :alt="displayName" />
            <div v-else class="avatar-letter">{{ initial }}</div>
            <span class="role-badge"><el-icon :size="11"><StarFilled /></el-icon>{{ ROLE_MAP[form.role] || '顾客' }}</span>
          </div>
          <h2 class="profile-name">{{ displayName }}</h2>
          <p class="profile-username">@{{ form.username }}</p>
        </div>

        <div class="profile-facts">
          <div class="fact-row"><el-icon><Iphone /></el-icon><span>{{ form.phone || '还没有填写手机号' }}</span></div>
          <div class="fact-row" v-if="form.createdAt"><el-icon><Calendar /></el-icon><span>加入于 {{ formatDate(form.createdAt) }}</span></div>
        </div>

        <div class="quick-links">
          <button type="button" class="quick-link" @click="router.push('/customer/orders')">
            <span class="quick-icon"><el-icon><List /></el-icon></span>
            <span class="quick-text"><strong>我的订单</strong><small>查看制作进度与取餐号</small></span>
            <el-icon class="quick-arrow"><ArrowRight /></el-icon>
          </button>
          <button type="button" class="quick-link" @click="router.push('/customer/coupons')">
            <span class="quick-icon"><el-icon><Ticket /></el-icon></span>
            <span class="quick-text"><strong>优惠券</strong><small>领取和查看我的优惠券</small></span>
            <el-icon class="quick-arrow"><ArrowRight /></el-icon>
          </button>
        </div>
      </aside>

      <!-- 右侧表单 -->
      <section class="panel form-panel">
        <div class="panel-header">
          <h2 class="panel-title">基本资料</h2>
          <span class="panel-desc">修改后点击保存即可生效</span>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="profile-form" @submit.prevent="save">
          <el-form-item label="登录账号">
            <el-input :model-value="form.username" size="large" disabled>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
            <div class="field-hint">登录账号用于登录，不支持修改。</div>
          </el-form-item>
          <el-form-item label="姓名 / 昵称" prop="realName">
            <el-input v-model="form.realName" size="large" placeholder="怎么称呼你？" maxlength="30" show-word-limit clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" size="large" placeholder="选填，方便门店联系你" maxlength="20" clearable>
              <template #prefix><el-icon><Iphone /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="账号角色">
            <div class="role-row">
              <span class="chip chip-primary">{{ ROLE_MAP[form.role] || form.role }}</span>
              <span class="field-hint" style="margin: 0">角色由管理员分配，不可自行修改</span>
            </div>
          </el-form-item>
          <div class="form-actions">
            <el-button type="primary" size="large" round :loading="saving" @click="save">
              <el-icon style="margin-right: 5px"><Check /></el-icon>保存修改
            </el-button>
            <el-button size="large" round :disabled="saving" @click="resetForm">重置</el-button>
          </div>
        </el-form>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  WarningFilled, Coffee, StarFilled, Iphone, Calendar, List, Ticket, ArrowRight,
  Lock, User, Check
} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ROLE_MAP, resolveImage, isValidPhone, formatDateTime } from '@/utils/helpers'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const form = ref(null)
const savedSnapshot = ref(null)
const loading = ref(false)
const saving = ref(false)
const loadError = ref('')
const formRef = ref(null)

const rules = {
  realName: [{ max: 30, message: '姓名最多 30 个字符', trigger: 'blur' }],
  phone: [
    {
      validator: (rule, value, callback) => {
        if (!isValidPhone(value)) callback(new Error('请输入正确的联系电话（6-20 位数字、空格、+ 或 -）'))
        else callback()
      },
      trigger: ['blur', 'change']
    }
  ]
}

const displayName = computed(() => {
  if (!form.value) return ''
  return (form.value.realName || '').trim() || form.value.username || '咖啡爱好者'
})
const initial = computed(() => (displayName.value || '咖').slice(0, 1).toUpperCase())

function formatDate(t) {
  return t ? String(t).replace('T', ' ').slice(0, 10) : '—'
}

onMounted(loadData)

async function loadData() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await request.get('/users/current')
    if (!data) throw new Error('未获取到用户资料')
    form.value = data
    savedSnapshot.value = { realName: data.realName || '', phone: data.phone || '' }
  } catch (e) {
    loadError.value = (e && e.message) || '请稍后重试'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  if (!form.value || !savedSnapshot.value) return
  form.value.realName = savedSnapshot.value.realName
  form.value.phone = savedSnapshot.value.phone
  formRef.value && formRef.value.clearValidate()
}

async function save() {
  if (saving.value) return
  if (formRef.value) {
    try {
      await formRef.value.validate()
    } catch (e) { return }
  }
  saving.value = true
  try {
    const payload = {
      realName: (form.value.realName || '').trim(),
      phone: (form.value.phone || '').trim(),
      avatar: form.value.avatar || null
    }
    await request.put('/users/profile', payload)
    const fresh = await request.get('/users/current')
    if (fresh) {
      form.value = fresh
      savedSnapshot.value = { realName: fresh.realName || '', phone: fresh.phone || '' }
      authStore.updateUser({
        username: fresh.username,
        realName: fresh.realName,
        phone: fresh.phone,
        role: fresh.role,
        avatar: fresh.avatar
      })
    } else {
      authStore.updateUser({ realName: payload.realName, phone: payload.phone })
    }
    ElMessage.success('资料已更新')
  } finally {
    saving.value = false
  }
}

// formatDateTime 保留给需要精确到分钟的场景
void formatDateTime
</script>

<style scoped>
.profile-page { max-width: 1100px; }
.profile-grid { display: grid; grid-template-columns: 330px minmax(0, 1fr); gap: 18px; align-items: start; }

.profile-card { overflow: hidden; }
.cover { height: 128px; position: relative; background: linear-gradient(130deg, #3e2619 0%, #70452d 55%, #b4753d 130%); overflow: hidden; }
.cover-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(240, 199, 149, 0.22); }
.ring-1 { width: 210px; height: 210px; right: -58px; top: -78px; }
.ring-2 { width: 135px; height: 135px; right: 8px; top: 12px; border-color: rgba(240, 199, 149, 0.16); }
.cover-brand { position: absolute; left: 22px; top: 20px; font-family: var(--font-display); font-size: 11px; letter-spacing: 2.6px; color: var(--caramel-300); opacity: 0.9; }
.cover-cup { position: absolute; right: 30px; bottom: 18px; width: 50px; height: 50px; border-radius: 16px; display: grid; place-items: center; background: rgba(255, 245, 230, 0.14); border: 1px solid rgba(255, 245, 230, 0.2); color: var(--caramel-300); }

.profile-identity { display: flex; flex-direction: column; align-items: center; margin-top: -43px; padding: 0 20px; position: relative; }
.avatar-wrap { position: relative; }
.avatar-letter { width: 86px; height: 86px; border-radius: 50%; display: grid; place-items: center; background: linear-gradient(145deg, #e8c69d, #c98a4b); color: #3b2417; font-family: var(--font-display); font-size: 36px; font-weight: 700; border: 4px solid #fffaf5; box-shadow: var(--shadow-md); }
.avatar-wrap :deep(.el-avatar) { border: 4px solid #fffaf5; box-shadow: var(--shadow-md); }
.role-badge { position: absolute; bottom: -4px; left: 50%; transform: translateX(-50%); display: inline-flex; align-items: center; gap: 3px; white-space: nowrap; padding: 2px 9px; border-radius: 99px; background: var(--coffee-700); color: #f9e7d1; font-size: 10.5px; border: 2px solid #fffaf5; }
.profile-name { margin: 15px 0 0; font-family: var(--font-display); font-size: 22px; font-weight: 700; color: var(--coffee-900); text-align: center; overflow-wrap: anywhere; }
.profile-username { margin: 2px 0 0; font-size: 12px; color: var(--muted); }
.profile-facts { display: flex; flex-direction: column; gap: 8px; padding: 18px 22px 4px; }
.fact-row { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--ink-soft); overflow-wrap: anywhere; }
.fact-row .el-icon { color: var(--caramel-500); flex-shrink: 0; }
.quick-links { display: flex; flex-direction: column; gap: 8px; padding: 14px 16px 18px; }
.quick-link { display: flex; align-items: center; gap: 10px; width: 100%; padding: 10px 11px; border-radius: 13px; border: 1px solid transparent; background: var(--cream-50); cursor: pointer; font-family: inherit; text-align: left; transition: all 0.17s; }
.quick-link:hover { border-color: var(--caramel-300); background: #fcf7f0; transform: translateX(2px); }
.quick-icon { width: 35px; height: 35px; border-radius: 10px; background: var(--gold-100); color: var(--coffee-600); display: grid; place-items: center; font-size: 17px; flex-shrink: 0; }
.quick-text { flex: 1; display: flex; flex-direction: column; line-height: 1.45; min-width: 0; }
.quick-text strong { font-size: 12.5px; font-weight: 600; color: var(--ink); }
.quick-text small { font-size: 10.5px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.quick-arrow { color: var(--muted-light); font-size: 14px; }

.form-panel { padding: 28px 32px 24px; }
.profile-form { margin-top: 18px; max-width: 540px; }
.profile-form :deep(.el-form-item) { margin-bottom: 20px; }
.profile-form :deep(.el-form-item__label) { font-size: 12.5px; font-weight: 600; color: var(--ink-soft); padding-bottom: 5px; line-height: 1.5; }
.field-hint { font-size: 11px; color: var(--muted); line-height: 1.6; margin-top: 4px; }
.role-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.form-actions { display: flex; gap: 10px; margin-top: 26px; padding-top: 20px; border-top: 1px dashed var(--line); }

@media (max-width: 820px) {
  .profile-grid { grid-template-columns: 1fr; }
  .form-panel { padding: 22px 18px 18px; }
  .profile-card { max-width: none; }
  .quick-links { flex-direction: row; flex-wrap: wrap; }
  .quick-link { flex: 1 1 200px; }
}
@media (max-width: 480px) {
  .form-actions .el-button { flex: 1; margin-left: 0; }
}
</style>
