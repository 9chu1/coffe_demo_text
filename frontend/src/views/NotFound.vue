<template>
  <div class="notfound">
    <div class="nf-card">
      <div class="nf-mark">404</div>
      <div class="nf-cup">☕</div>
      <h1>这杯咖啡好像走丢了</h1>
      <p>你访问的页面不存在，或者已经被移动到别处。</p>
      <div class="nf-actions">
        <el-button type="primary" size="large" round @click="goHome">回到首页</el-button>
        <el-button size="large" round @click="$router.back()">返回上一页</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

function goHome() {
  const map = { CUSTOMER: '/customer/menu', STAFF: '/staff/queue', ADMIN: '/admin/dashboard' }
  router.push(authStore.isLogin ? map[authStore.role] || '/login' : '/login')
}
</script>

<style scoped>
.notfound {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(700px 420px at 15% 10%, rgba(224, 166, 106, 0.25), transparent 65%),
    linear-gradient(150deg, #f8efe5, #f2e3d2 55%, #e9d5bf);
}
.nf-card {
  position: relative;
  max-width: 560px;
  width: 100%;
  background: rgba(255, 253, 250, 0.92);
  border: 1px solid var(--line);
  border-radius: 32px;
  padding: 56px 40px 44px;
  text-align: center;
  box-shadow: var(--shadow-lg);
}
.nf-mark {
  font-family: var(--font-display);
  font-size: clamp(96px, 20vw, 150px);
  line-height: 1;
  font-weight: 700;
  color: #ead9c7;
  letter-spacing: 6px;
}
.nf-cup {
  font-size: 46px;
  margin-top: -64px;
}
h1 {
  margin: 14px 0 8px;
  font-family: var(--font-display);
  font-size: 28px;
  color: var(--coffee-900);
}
p { margin: 0 0 26px; color: var(--muted); }
.nf-actions { display: flex; justify-content: center; gap: 12px; flex-wrap: wrap; }
</style>
