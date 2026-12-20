<template>
  <AuthShell>
    <div class="auth-brand-mobile">
      <span class="mobile-logo"><img src="/images/coffee.svg" alt="拾光咖啡" /></span>
      <span>拾光咖啡</span>
    </div>

    <div class="register-head">
      <div class="eyebrow">JOIN US</div>
      <h1>创建顾客账号</h1>
      <p>只需一分钟，开启你的咖啡时光。</p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="register-form">
      <el-form-item label="账号" prop="username">
        <el-input v-model="form.username" placeholder="3-20 位账号，登录时使用" :prefix-icon="User" size="large" clearable autocomplete="username" />
      </el-form-item>
      <el-row :gutter="12">
        <el-col :xs="24" :sm="12">
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="6-20 位密码" :prefix-icon="Lock" size="large" show-password autocomplete="new-password" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :sm="12">
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" placeholder="再次输入密码" :prefix-icon="Lock" size="large" show-password autocomplete="new-password" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row :gutter="12">
        <el-col :xs="24" :sm="12">
          <el-form-item label="姓名 / 昵称" prop="realName">
            <el-input v-model="form.realName" placeholder="选填，最多 30 字" :prefix-icon="Postcard" size="large" maxlength="30" />
          </el-form-item>
        </el-col>
        <el-col :xs="24" :sm="12">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" placeholder="选填，方便取餐联系" :prefix-icon="Iphone" size="large" maxlength="20" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-button type="primary" size="large" class="register-btn" :loading="loading" @click="handleRegister">
        {{ loading ? '正在注册…' : '注 册' }}
      </el-button>
      <el-button size="large" class="back-btn" @click="router.push('/login')">
        <el-icon><ArrowLeft /></el-icon> 返回登录
      </el-button>
    </el-form>

    <div class="benefits">
      <span><el-icon><CircleCheckFilled /></el-icon> 在线点单免排队</span>
      <span><el-icon><CircleCheckFilled /></el-icon> 优惠券随心领</span>
      <span><el-icon><CircleCheckFilled /></el-icon> 取餐进度实时看</span>
    </div>
  </AuthShell>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Iphone, Postcard, ArrowLeft, CircleCheckFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { isValidPhone } from '@/utils/helpers'
import AuthShell from '@/components/AuthShell.vue'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({ username: '', password: '', confirmPassword: '', realName: '', phone: '' })

const rules = {
  username: [
    { required: true, message: '请输入账号', trigger: 'blur' },
    { min: 3, max: 20, message: '账号长度需在 3-20 位之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度需在 6-20 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (!value) callback(new Error('请再次输入密码'))
        else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ],
  realName: [{ max: 30, message: '姓名/昵称最多 30 个字', trigger: 'blur' }],
  phone: [
    {
      validator: (rule, value, callback) => {
        if (!isValidPhone(value)) callback(new Error('请输入正确的手机号格式'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function handleRegister() {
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
    await request.post('/auth/register', {
      username: form.username.trim(),
      password: form.password,
      realName: form.realName.trim(),
      phone: form.phone.trim()
    })
    ElMessage.success('注册成功，请使用新账号登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-brand-mobile { display: none; }
.register-head { margin-bottom: 20px; }
.register-head .eyebrow { margin-bottom: 10px; }
.register-head h1 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 34px;
  font-weight: 700;
  color: var(--coffee-900);
  letter-spacing: 1px;
  line-height: 1.2;
}
.register-head p { margin: 9px 0 0; color: var(--muted); font-size: 14px; }

.register-form :deep(.el-form-item) { margin-bottom: 15px; }
.register-form :deep(.el-form-item__label) { padding-bottom: 5px; font-size: 13px; }
.register-form :deep(.el-input__wrapper) { background: var(--white); box-shadow: 0 0 0 1px var(--line) inset; border-radius: 12px; padding: 2px 14px; }
.register-form :deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px var(--coffee-500) inset, 0 0 0 3px rgba(138, 90, 59, 0.1); }
.register-btn { width: 100%; height: 47px; margin-top: 4px; border-radius: 13px; font-size: 15px; letter-spacing: 2px; }
.back-btn { width: 100%; margin: 10px 0 0 !important; height: 42px; border-radius: 12px; }

.benefits {
  display: flex; justify-content: center; flex-wrap: wrap; gap: 8px 16px;
  margin-top: 24px; padding-top: 18px; border-top: 1px dashed var(--line);
  font-size: 12px; color: var(--muted);
}
.benefits span { display: inline-flex; align-items: center; gap: 4px; }
.benefits .el-icon { color: var(--success); font-size: 14px; }

@media (max-width: 980px) {
  .auth-brand-mobile {
    display: flex; align-items: center; gap: 10px; justify-content: center;
    font-family: var(--font-display); font-size: 21px; font-weight: 700; color: var(--coffee-900);
    margin-bottom: 22px;
  }
  .mobile-logo { width: 38px; height: 38px; border-radius: 50%; display: grid; place-items: center; background: var(--coffee-800); }
  .mobile-logo img { width: 22px; height: 22px; filter: brightness(0) invert(1); }
  .register-head h1 { font-size: 29px; }
}
</style>
