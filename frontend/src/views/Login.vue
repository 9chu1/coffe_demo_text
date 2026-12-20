<template>
  <AuthShell>
    <div class="auth-brand-mobile">
      <span class="mobile-logo"><img src="/images/coffee.svg" alt="拾光咖啡" /></span>
      <span>拾光咖啡</span>
    </div>

    <div class="login-head">
      <div class="eyebrow">WELCOME BACK</div>
      <h1>欢迎回来</h1>
      <p>登录你的账号，开始今天的一杯好咖啡。</p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="login-form" @keyup.enter="handleLogin">
      <el-form-item label="账号" prop="username">
        <el-input v-model="form.username" placeholder="请输入账号" :prefix-icon="User" size="large" clearable autocomplete="username" />
      </el-form-item>
      <el-form-item label="密码" prop="password">
        <el-input v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="Lock" size="large" show-password autocomplete="current-password" />
      </el-form-item>
      <el-button type="primary" size="large" class="login-btn" :loading="loading" @click="handleLogin">
        {{ loading ? '正在登录…' : '登 录' }}
      </el-button>
    </el-form>

    <div class="register-tip">
      还没有账号？
      <router-link to="/register">注册顾客账号 <el-icon><Right /></el-icon></router-link>
    </div>

    <div class="demo-box">
      <div class="demo-title">
        <span class="demo-line"></span>
        <span>演示账号 · 点击快速填入</span>
        <span class="demo-line"></span>
      </div>
      <div class="demo-accounts">
        <button v-for="acc in demoAccounts" :key="acc.username" class="demo-item" :class="{ active: form.username === acc.username }" type="button" @click="fill(acc.username)">
          <span class="demo-icon" :class="acc.tone"><el-icon :size="16"><component :is="acc.icon" /></el-icon></span>
          <span class="demo-info">
            <span class="demo-role">{{ acc.role }}</span>
            <span class="demo-username">{{ acc.username }}</span>
          </span>
        </button>
      </div>
      <p class="demo-password">以上演示账号密码均为 <span class="num">123456</span></p>
    </div>
  </AuthShell>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { useAuthStore } from '@/stores/auth'
import AuthShell from '@/components/AuthShell.vue'

const router = useRouter()
const authStore = useAuthStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demoAccounts = [
  { role: '管理员', username: 'admin', icon: 'UserFilled', tone: 'admin' },
  { role: '店员', username: 'staff1', icon: 'Avatar', tone: 'staff' },
  { role: '顾客', username: 'customer1', icon: 'User', tone: 'customer' }
]

const HOME = {
  CUSTOMER: '/customer/menu',
  STAFF: '/staff/queue',
  ADMIN: '/admin/dashboard'
}

function fill(username) {
  form.username = username
  form.password = '123456'
}

async function handleLogin() {
  if (loading.value) return
  let valid = false
  try {
    valid = await formRef.value.validate()
  } catch (e) {
    valid = false
  }
  if (!valid) return
  loading.value = true
  try {
    const data = await request.post('/auth/login', { ...form })
    authStore.setLogin(data.token, data.user)
    ElMessage.success('登录成功，欢迎回来')
    router.push(HOME[data.user.role] || '/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-brand-mobile { display: none; }
.login-head { margin-bottom: 26px; }
.login-head .eyebrow { margin-bottom: 10px; }
.login-head h1 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 36px;
  font-weight: 700;
  color: var(--coffee-900);
  letter-spacing: 1px;
  line-height: 1.2;
}
.login-head p { margin: 10px 0 0; color: var(--muted); font-size: 14px; }

.login-form :deep(.el-form-item) { margin-bottom: 18px; }
.login-form :deep(.el-form-item__label) { padding-bottom: 6px; font-size: 13px; }
.login-form :deep(.el-input__wrapper) { background: var(--white); box-shadow: 0 0 0 1px var(--line) inset; border-radius: 12px; padding: 2px 14px; }
.login-form :deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px var(--coffee-500) inset, 0 0 0 3px rgba(138, 90, 59, 0.1); }
.login-btn { width: 100%; height: 48px; margin-top: 4px; border-radius: 13px; font-size: 15px; letter-spacing: 2px; }

.register-tip { text-align: center; font-size: 13.5px; color: var(--muted); margin-top: 20px; }
.register-tip a { color: var(--coffee-600); font-weight: 700; margin-left: 2px; display: inline-flex; align-items: center; gap: 2px; }
.register-tip a:hover { color: var(--caramel-600); }

.demo-box { margin-top: 30px; padding-top: 2px; }
.demo-title { display: flex; align-items: center; gap: 12px; font-size: 12px; color: var(--muted-light); margin-bottom: 14px; }
.demo-line { flex: 1; height: 1px; background: var(--line); }
.demo-accounts { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.demo-item {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 9px;
  border-radius: 13px;
  border: 1px solid var(--line);
  background: var(--white);
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  transition: all 0.18s ease;
  min-width: 0;
}
.demo-item:hover { border-color: var(--caramel-400); transform: translateY(-1px); box-shadow: var(--shadow-sm); }
.demo-item.active { border-color: var(--coffee-500); box-shadow: 0 0 0 2px rgba(138, 90, 59, 0.1); }
.demo-icon { width: 30px; height: 30px; border-radius: 9px; display: grid; place-items: center; flex-shrink: 0; }
.demo-icon.admin { background: var(--gold-100); color: var(--caramel-600); }
.demo-icon.staff { background: var(--success-soft); color: var(--success); }
.demo-icon.customer { background: var(--info-soft); color: var(--info); }
.demo-info { display: flex; flex-direction: column; line-height: 1.3; min-width: 0; }
.demo-role { font-size: 11px; color: var(--muted); }
.demo-username { font-size: 12.5px; font-weight: 600; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.demo-password { text-align: center; font-size: 11.5px; color: var(--muted-light); margin: 12px 0 0; }
.demo-password .num { color: var(--ink-soft); font-weight: 700; }

@media (max-width: 980px) {
  .auth-brand-mobile {
    display: flex; align-items: center; gap: 10px; justify-content: center;
    font-family: var(--font-display); font-size: 21px; font-weight: 700; color: var(--coffee-900);
    margin-bottom: 26px;
  }
  .mobile-logo { width: 38px; height: 38px; border-radius: 50%; display: grid; place-items: center; background: var(--coffee-800); }
  .mobile-logo img { width: 22px; height: 22px; filter: brightness(0) invert(1); }
  .login-head h1 { font-size: 30px; }
  .demo-accounts { gap: 8px; }
  .demo-item { padding: 9px 8px; }
  .demo-icon { display: none; }
}
@media (max-width: 380px) {
  .demo-accounts { grid-template-columns: 1fr; }
  .demo-icon { display: grid; }
}
</style>

