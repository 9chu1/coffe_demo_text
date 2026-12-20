<template>
  <div class="page admin-accounts">
    <div class="page-header">
      <div>
        <div class="eyebrow">TEAM & ACCESS</div>
        <h1 class="page-title">账号管理</h1>
        <p class="page-subtitle">为团队成员分配账号与角色，控制谁能进入顾客端、店员工作台和经营管理后台。</p>
      </div>
      <el-button type="primary" size="large" round @click="openCreate"><el-icon style="margin-right: 5px"><Plus /></el-icon>新增账号</el-button>
    </div>

    <div class="role-overview">
      <div class="role-card admin"><span class="role-ic"><el-icon><Setting /></el-icon></span><div><strong>管理员</strong><small>维护商品、账号、订单与看板</small></div></div>
      <div class="role-card staff"><span class="role-ic"><el-icon><Avatar /></el-icon></span><div><strong>店员</strong><small>处理订单、叫号与取消申请</small></div></div>
      <div class="role-card customer"><span class="role-ic"><el-icon><User /></el-icon></span><div><strong>顾客</strong><small>点单、支付、查看订单与优惠券</small></div></div>
    </div>

    <section class="panel filter-panel">
      <div class="filter-row">
        <el-input v-model="keyword" placeholder="搜索用户名 / 姓名 / 手机号…" clearable class="search-input" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="role" placeholder="全部角色" clearable class="role-select" @change="search">
          <el-option label="管理员" value="ADMIN" /><el-option label="店员" value="STAFF" /><el-option label="顾客" value="CUSTOMER" />
        </el-select>
        <el-button type="primary" plain round @click="search">搜索</el-button>
        <el-button text round @click="resetFilter">重置筛选</el-button>
        <span class="result-hint">共 <b class="num">{{ total }}</b> 个账号</span>
      </div>
    </section>

    <section class="panel table-panel">
      <div v-if="loading && list.length === 0" class="table-skeleton">
        <div v-for="n in 5" :key="n" class="skeleton" style="height: 54px; border-radius: 12px; margin-bottom: 9px"></div>
      </div>
      <div v-else-if="!loading && list.length === 0" class="empty-box">
        <div class="empty-icon"><el-icon><UserFilled /></el-icon></div>
        <p class="empty-title">没有找到符合条件的账号</p>
        <p class="empty-desc">调整搜索关键词或角色筛选试试。</p>
      </div>
      <template v-else>
        <el-table :data="list" row-key="id" class="coffee-table" v-loading="loading && list.length > 0" element-loading-background="rgba(255,255,255,.6)">
          <el-table-column label="成员" min-width="210">
            <template #default="{ row }">
              <div class="member-cell">
                <span class="member-avatar" :class="'av-' + row.role">{{ (row.realName || row.username || '?').slice(0, 1).toUpperCase() }}</span>
                <div class="member-text">
                  <strong>{{ row.realName || row.username }}<i v-if="row.id === authStore.userId" class="me-tag">我</i></strong>
                  <span>@{{ row.username }} · #{{ row.id }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="角色" width="108">
            <template #default="{ row }"><span class="chip" :class="'role-chip-' + row.role.toLowerCase()">{{ ROLE_MAP[row.role] || row.role }}</span></template>
          </el-table-column>
          <el-table-column label="手机号" min-width="135">
            <template #default="{ row }"><span class="phone num" :class="{ none: !row.phone }">{{ row.phone || '未填写' }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="118">
            <template #default="{ row }">
              <el-switch :model-value="row.status === 1" :loading="busyId === row.id" :disabled="row.id === authStore.userId" @change="(val) => toggleStatus(row, val)" />
              <span class="state-text" :class="row.id === authStore.userId ? '' : (row.status === 1 ? 'on' : 'off-text')">{{ row.id === authStore.userId ? '当前登录' : (row.status === 1 ? '正常' : '已禁用') }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="135" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" :disabled="row.id === authStore.userId" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="total > pageSize" class="table-footer">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="onPageChange" />
        </div>
      </template>
    </section>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑账号' : '新增账号'" width="500px" align-center destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="dialog-grid">
          <el-form-item label="用户名（登录账号）" prop="username">
            <el-input v-model="form.username" :disabled="!!form.id" maxlength="20" placeholder="3-20 位字母、数字或下划线" />
          </el-form-item>
          <el-form-item :label="form.id ? '重置密码（留空则不修改）' : '登录密码'" prop="password">
            <el-input v-model="form.password" type="password" show-password maxlength="20" autocomplete="new-password" :placeholder="form.id ? '留空保持原密码' : '6-20 位密码'" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" maxlength="30" placeholder="例如：店员小李" />
          </el-form-item>
          <el-form-item label="手机号（选填）" prop="phone">
            <el-input v-model="form.phone" maxlength="20" placeholder="用于联系，可留空" />
          </el-form-item>
          <el-form-item label="账号角色" prop="role">
            <el-select v-model="form.role" style="width: 100%" :disabled="form.id && form.id === authStore.userId">
              <el-option label="管理员" value="ADMIN" /><el-option label="店员" value="STAFF" /><el-option label="顾客" value="CUSTOMER" />
            </el-select>
          </el-form-item>
          <el-form-item label="账号状态">
            <div class="switch-row"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" :disabled="form.id === authStore.userId" /><span>{{ form.status === 1 ? '正常，可登录' : '已禁用，无法登录' }}</span></div>
          </el-form-item>
        </div>
        <p v-if="form.id" class="form-tip"><el-icon><InfoFilled /></el-icon>禁用账号后，该成员已登录的会话会立即失效；系统至少保留一个启用的管理员。</p>
      </el-form>
      <template #footer>
        <el-button round @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" round :loading="saving" @click="submit">{{ form.id ? '保存修改' : '创建账号' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Setting, Avatar, User, UserFilled, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ROLE_MAP } from '@/utils/helpers'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
const list = ref([])
const keyword = ref('')
const role = ref('')
const pageNum = ref(1)
const pageSize = 8
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const busyId = ref(null)
const formRef = ref(null)

const emptyForm = () => ({ id: null, username: '', password: '', realName: '', phone: '', role: 'STAFF', status: 1 })
const form = reactive(emptyForm())

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { validator: (rule, value, callback) => {
      const v = (value || '').trim()
      if (!v) callback(new Error('请输入用户名'))
      else if (v.length < 3 || v.length > 20) callback(new Error('用户名需为 3-20 个字符'))
      else if (!/^[A-Za-z0-9_]+$/.test(v)) callback(new Error('用户名仅支持字母、数字和下划线'))
      else callback()
    }, trigger: 'blur' }
  ],
  password: [
    { validator: (rule, value, callback) => {
      const v = value || ''
      if (!form.id && !v) callback(new Error('请设置登录密码'))
      else if (v && (v.length < 6 || v.length > 20)) callback(new Error('密码长度应为 6-20 位'))
      else callback()
    }, trigger: 'blur' }
  ],
  realName: [{ max: 30, message: '姓名最多 30 个字符', trigger: 'blur' }],
  phone: [{ validator: (rule, value, callback) => { const v = (value || '').trim(); if (v && !/^[0-9+\-\s]{6,20}$/.test(v)) callback(new Error('请输入有效的手机号（6-20 位数字、空格、+ 或 -）')); else callback() }, trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize }
    if (role.value) params.role = role.value
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    const data = await request.get('/users/page', { params })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() { pageNum.value = 1; loadData() }
function resetFilter() { keyword.value = ''; role.value = ''; search() }
function onPageChange(p) { pageNum.value = p; loadData() }

function openCreate() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, { id: row.id, username: row.username, password: '', realName: row.realName || '', phone: row.phone || '', role: row.role, status: row.status })
  dialogVisible.value = true
}

async function submit() {
  if (saving.value) return
  try { await formRef.value.validate() } catch (e) { return }
  saving.value = true
  try {
    const payload = {
      id: form.id || undefined,
      username: form.username.trim(),
      realName: (form.realName || '').trim(),
      phone: (form.phone || '').trim(),
      role: form.role,
      status: form.status
    }
    if (form.password) payload.password = form.password
    await request.post('/users/save', payload)
    ElMessage.success(form.id ? '账号已更新' : '账号已创建')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, val) {
  const next = val ? 1 : 0
  if (next === 0) {
    try {
      await ElMessageBox.confirm(`确定要禁用账号「${row.realName || row.username}」吗？禁用后该成员将无法登录。`, '禁用账号', {
        confirmButtonText: '禁用', cancelButtonText: '取消', type: 'warning'
      })
    } catch (e) { return }
  }
  busyId.value = row.id
  try {
    await request.put(`/users/${row.id}/status/${next}`)
    row.status = next
    ElMessage.success(next === 1 ? '账号已启用' : '账号已禁用')
  } finally {
    busyId.value = null
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定要删除账号「${row.realName || row.username}」吗？此操作无法恢复。`, '删除账号', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
    })
  } catch (e) { return }
  await request.delete(`/users/${row.id}`)
  ElMessage.success('账号已删除')
  if (list.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
  await loadData()
}

onMounted(loadData)
</script>

<style scoped>
.admin-accounts { max-width: 1320px; }
.role-overview { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-bottom: 15px; }
.role-card { display: flex; align-items: center; gap: 10px; border-radius: 15px; padding: 11px 13px; background: rgba(255, 255, 255, 0.6); border: 1px solid var(--line-soft); }
.role-ic { width: 34px; height: 34px; border-radius: 10px; display: grid; place-items: center; font-size: 16px; flex-shrink: 0; }
.role-card.admin .role-ic { background: #f3e3cf; color: #8a5a30; }
.role-card.staff .role-ic { background: #f8e1d7; color: #aa6045; }
.role-card.customer .role-ic { background: #dfeade; color: #4a765b; }
.role-card div { display: flex; flex-direction: column; line-height: 1.4; min-width: 0; }
.role-card strong { font-size: 12.5px; color: var(--coffee-900); font-weight: 600; }
.role-card small { font-size: 10px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.filter-panel { padding: 13px 16px; margin-bottom: 14px; }
.filter-row { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.filter-row .el-button { margin-left: 0; }
.search-input { width: 270px; }
.role-select { width: 132px; }
.result-hint { margin-left: auto; font-size: 11.5px; color: var(--muted); white-space: nowrap; }
.result-hint b { color: var(--coffee-800); }
.table-panel { padding: 14px 16px 10px; overflow: hidden; }
.table-skeleton { padding: 6px; }
.member-cell { display: flex; align-items: center; gap: 9px; }
.member-avatar { width: 34px; height: 34px; border-radius: 11px; display: grid; place-items: center; font-size: 13px; font-weight: 600; flex-shrink: 0; }
.av-ADMIN { background: #f1e0ca; color: #80522c; }
.av-STAFF { background: #f6ddd1; color: #9d563d; }
.av-CUSTOMER { background: #dfeade; color: #4a765b; }
.member-text { display: flex; flex-direction: column; line-height: 1.4; min-width: 0; }
.member-text strong { font-size: 13px; color: var(--coffee-900); font-weight: 600; display: flex; align-items: center; gap: 5px; }
.member-text span { font-size: 10.5px; color: var(--muted-light); }
.me-tag { font-size: 9px; font-style: normal; font-weight: 500; padding: 1px 5px; border-radius: 5px; background: var(--gold-100); color: var(--caramel-600); }
.role-chip-admin { background: #f3e6d6; color: #85562e; }
.role-chip-staff { background: #f8e2d8; color: #a45c42; }
.role-chip-customer { background: #e3eee3; color: #477459; }
.phone { font-size: 12px; color: var(--ink-soft); }
.phone.none { color: var(--muted-light); }
.state-text { font-size: 10.5px; margin-left: 6px; color: var(--muted); }
.state-text.on { color: var(--success); }
.state-text.off-text { color: var(--muted-light); }
:deep(.el-table td.el-table__cell) { padding: 9px 0; }
.dialog-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.switch-row { display: flex; align-items: center; gap: 8px; height: 34px; font-size: 11.5px; color: var(--muted); }
.form-tip { display: flex; gap: 5px; align-items: flex-start; margin: 0; padding: 9px 11px; border-radius: 10px; background: var(--cream-100); color: var(--muted); font-size: 11px; line-height: 1.6; }
.form-tip .el-icon { margin-top: 2px; flex-shrink: 0; }
@media (max-width: 760px) {
  .role-overview { grid-template-columns: 1fr; gap: 7px; }
  .role-card { padding: 8px 11px; }
  .filter-row .search-input { width: 100%; }
  .result-hint { margin-left: 0; }
  .dialog-grid { grid-template-columns: 1fr; }
  .table-panel { padding: 10px 8px 8px; }
}
</style>
