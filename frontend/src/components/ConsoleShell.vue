<template>
  <div class="shell">
    <!-- 移动端遮罩 -->
    <div v-if="sidebarOpen" class="shell-backdrop" @click="sidebarOpen = false"></div>

    <aside class="shell-side" :class="{ open: sidebarOpen }">
      <div class="side-brand">
        <div class="side-logo">
          <img src="/images/coffee.svg" alt="拾光咖啡" />
        </div>
        <div>
          <div class="side-name">拾光咖啡</div>
          <div class="side-sub">{{ consoleName }}</div>
        </div>
      </div>

      <div class="side-section-label">工作导航</div>
      <nav class="side-nav">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="side-link"
          :class="{ active: isActive(item.path) }"
          @click="sidebarOpen = false"
        >
          <el-icon :size="17"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
          <span class="side-dot"></span>
        </router-link>
      </nav>

      <div class="side-foot">
        <div class="side-tip">
          <div class="side-tip-title">今日营业中</div>
          <div class="side-tip-text">{{ tip }}</div>
        </div>
        <div class="side-user">
          <div class="side-avatar">{{ initial }}</div>
          <div class="side-user-info">
            <div class="side-user-name">{{ authStore.user?.realName || authStore.user?.username || '用户' }}</div>
            <div class="side-user-role">{{ roleLabel }}</div>
          </div>
          <button class="side-logout" title="退出登录" @click="logout">
            <el-icon><SwitchButton /></el-icon>
          </button>
        </div>
      </div>
    </aside>

    <div class="shell-main">
      <header class="shell-top">
        <div class="top-left">
          <button class="menu-btn" aria-label="打开菜单" @click="sidebarOpen = true">
            <el-icon :size="20"><Expand /></el-icon>
          </button>
          <div>
            <div class="top-eyebrow">{{ eyebrow }}</div>
            <h1 class="top-title">{{ pageTitle }}</h1>
          </div>
        </div>
        <div class="top-right">
          <div class="top-date">
            <el-icon><Calendar /></el-icon>
            <span>{{ dateText }}</span>
          </div>
          <div class="top-user" @click="logout">
            <div class="top-avatar">{{ initial }}</div>
            <span class="top-username">{{ authStore.user?.username || '用户' }}</span>
            <el-icon><SwitchButton /></el-icon>
          </div>
        </div>
      </header>
      <main class="shell-body">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  consoleName: { type: String, default: '工作台' },
  eyebrow: { type: String, default: 'STORE CONSOLE' },
  roleLabel: { type: String, default: '员工' },
  tip: { type: String, default: '每一杯都值得认真对待' },
  menus: { type: Array, default: () => [] }
})

const route = useRoute()
const authStore = useAuthStore()
const sidebarOpen = ref(false)

const pageTitle = computed(() => (route.meta && route.meta.title) || props.consoleName)
const initial = computed(() => {
  const name = authStore.user?.realName || authStore.user?.username || 'U'
  return String(name).slice(0, 1).toUpperCase()
})

const dateText = computed(() => {
  const d = new Date()
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getMonth() + 1} 月 ${d.getDate()} 日 · ${week}`
})

function isActive(path) {
  if (path === '/admin/orders') {
    return route.path === '/admin/orders' || /^\/admin\/orders\/\d+/.test(route.path)
  }
  return route.path === path || route.path.startsWith(path + '/')
}

watch(() => route.path, () => { sidebarOpen.value = false })

function logout() {
  ElMessageBox.confirm('退出后需要重新登录才能继续使用，确定退出吗？', '退出登录', {
    confirmButtonText: '退出登录',
    cancelButtonText: '再待一会',
    type: 'warning'
  }).then(() => {
    authStore.logout()
    ElMessage.success('已安全退出')
    window.location.href = '/login'
  }).catch(() => {})
}
</script>

<style scoped>
.shell {
  display: flex;
  min-height: 100vh;
  background:
    radial-gradient(900px 500px at 100% -5%, rgba(224, 166, 106, 0.18), transparent 60%),
    var(--cream-100);
}

.shell-side {
  width: 252px;
  flex: 0 0 252px;
  height: 100vh;
  position: sticky;
  top: 0;
  display: flex;
  flex-direction: column;
  padding: 26px 18px 20px;
  color: #f3e7d9;
  background:
    radial-gradient(280px 200px at 100% 0%, rgba(224, 166, 106, 0.22), transparent 70%),
    linear-gradient(180deg, #33200f 0%, #24150c 60%, #1b0f08 100%);
  box-shadow: inset -1px 0 0 rgba(255, 255, 255, 0.05);
  z-index: 30;
  overflow-y: auto;
}
.shell-side::after {
  content: '';
  position: absolute;
  right: -60px;
  bottom: 160px;
  width: 180px;
  height: 180px;
  border-radius: 50%;
  border: 1px solid rgba(224, 166, 106, 0.12);
  pointer-events: none;
}

.side-brand { display: flex; align-items: center; gap: 12px; padding: 2px 8px 26px; }
.side-logo {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: linear-gradient(145deg, var(--caramel-300), var(--caramel-500));
  display: grid;
  place-items: center;
  box-shadow: 0 8px 20px rgba(201, 138, 75, 0.28);
}
.side-logo img { width: 28px; height: 28px; filter: brightness(0) invert(1); opacity: 0.92; }
.side-name { font-family: var(--font-display); font-size: 20px; font-weight: 700; letter-spacing: 1px; color: #fff8ef; line-height: 1.2; }
.side-sub { margin-top: 3px; font-size: 11px; letter-spacing: 0.08em; color: var(--caramel-300); opacity: 0.85; }

.side-section-label { font-size: 11px; letter-spacing: 0.16em; color: rgba(243, 231, 217, 0.38); padding: 6px 12px 10px; }
.side-nav { display: flex; flex-direction: column; gap: 5px; }
.side-link {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 13px;
  border-radius: 12px;
  color: rgba(243, 231, 217, 0.72);
  font-size: 14px;
  font-weight: 500;
  transition: all 0.18s ease;
  position: relative;
}
.side-link:hover { color: #fff3e3; background: rgba(255, 255, 255, 0.06); }
.side-link.active {
  color: #2a190d;
  background: linear-gradient(135deg, #f6d9b6, #e2aa6c);
  font-weight: 700;
  box-shadow: 0 8px 22px rgba(201, 138, 75, 0.28);
}
.side-link .side-dot {
  margin-left: auto;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
  opacity: 0;
}
.side-link.active .side-dot { opacity: 0.7; }

.side-foot { margin-top: auto; padding-top: 26px; }
.side-tip {
  border-radius: 16px;
  padding: 14px 14px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.07);
  margin-bottom: 14px;
}
.side-tip-title { font-size: 12px; font-weight: 700; color: var(--caramel-300); display: flex; align-items: center; gap: 6px; }
.side-tip-title::before { content: ''; width: 6px; height: 6px; border-radius: 50%; background: #8fd19e; box-shadow: 0 0 0 3px rgba(143, 209, 158, 0.15); }
.side-tip-text { margin-top: 5px; font-size: 12px; line-height: 1.5; color: rgba(243, 231, 217, 0.55); }

.side-user { display: flex; align-items: center; gap: 10px; padding: 10px 6px 0; border-top: 1px solid rgba(255, 255, 255, 0.08); }
.side-avatar {
  width: 36px; height: 36px; border-radius: 50%;
  background: linear-gradient(135deg, #d79a5b, #9a5d34);
  display: grid; place-items: center; font-weight: 700; color: #fff; font-size: 15px;
}
.side-user-info { min-width: 0; flex: 1; }
.side-user-name { font-size: 13px; color: #fff4e6; font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.side-user-role { font-size: 11px; color: rgba(243, 231, 217, 0.5); }
.side-logout {
  border: none; background: rgba(255, 255, 255, 0.07); color: rgba(243, 231, 217, 0.75);
  width: 30px; height: 30px; border-radius: 9px; display: grid; place-items: center; cursor: pointer;
  transition: all 0.18s ease;
}
.side-logout:hover { background: rgba(192, 86, 74, 0.85); color: #fff; }

.shell-main { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.shell-top {
  height: 80px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 0 32px;
  background: rgba(251, 248, 244, 0.82);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--line);
  position: sticky;
  top: 0;
  z-index: 20;
}
.top-left { display: flex; align-items: center; gap: 12px; min-width: 0; }
.top-eyebrow { font-size: 10.5px; letter-spacing: 0.16em; color: var(--caramel-600); font-weight: 700; }
.top-title { margin: 2px 0 0; font-family: var(--font-display); font-size: 22px; color: var(--coffee-900); line-height: 1.25; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.top-right { display: flex; align-items: center; gap: 18px; }
.top-date { display: flex; align-items: center; gap: 6px; font-size: 13px; color: var(--muted); white-space: nowrap; }
.top-user {
  display: flex; align-items: center; gap: 8px; padding: 5px 11px 5px 5px; border-radius: 99px;
  background: var(--white); border: 1px solid var(--line); cursor: pointer; color: var(--ink-soft); font-size: 13px;
  transition: border-color 0.18s ease;
}
.top-user:hover { border-color: var(--caramel-400); }
.top-avatar { width: 28px; height: 28px; border-radius: 50%; background: linear-gradient(135deg, #d79a5b, #9a5d34); color: #fff; display: grid; place-items: center; font-size: 12px; font-weight: 700; }
.top-username { max-width: 90px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.menu-btn { display: none; border: 1px solid var(--line); background: var(--white); width: 38px; height: 38px; border-radius: 11px; align-items: center; justify-content: center; color: var(--coffee-700); cursor: pointer; }

.shell-body { flex: 1; min-width: 0; }
.shell-backdrop { display: none; }

@media (max-width: 1024px) {
  .shell-side { width: 232px; flex-basis: 232px; }
  .top-date { display: none; }
}

@media (max-width: 900px) {
  .shell-side {
    position: fixed;
    left: 0; top: 0; bottom: 0;
    transform: translateX(-105%);
    transition: transform 0.25s ease;
    box-shadow: 20px 0 60px rgba(20, 10, 3, 0.3);
  }
  .shell-side.open { transform: translateX(0); }
  .shell-backdrop {
    display: block; position: fixed; inset: 0; z-index: 25;
    background: rgba(25, 14, 7, 0.45); backdrop-filter: blur(2px);
  }
  .menu-btn { display: inline-flex; }
  .shell-top { padding: 0 18px; height: 68px; }
  .top-username { display: none; }
  .top-user { padding: 4px; }
  .top-title { font-size: 19px; }
}
</style>
