<template>
  <div class="site">
    <div class="announce">
      <div class="announce-inner">
        <span><span class="announce-dot"></span>今日营业中 · 现磨好咖啡</span>
        <span class="announce-text">每一杯，都为你认真制作</span>
      </div>
    </div>

    <header class="site-header">
      <div class="header-inner">
        <router-link to="/customer/menu" class="brand">
          <span class="brand-logo"><img src="/images/coffee.svg" alt="拾光咖啡" /></span>
          <span class="brand-text">
            <span class="brand-name">拾光咖啡</span>
            <span class="brand-sub">BEAN &amp; BREW</span>
          </span>
        </router-link>

        <nav class="main-nav">
          <router-link
            v-for="item in navs"
            :key="item.to"
            :to="item.to"
            class="nav-link"
            :class="{ active: isActive(item) }"
          >
            <el-icon :size="16"><component :is="item.icon" /></el-icon>
            <span>{{ item.label }}</span>
            <span v-if="item.to === '/customer/cart' && cartStore.count > 0" class="nav-badge num">{{ cartStore.count > 99 ? '99+' : cartStore.count }}</span>
          </router-link>
        </nav>

        <div class="header-actions">
          <router-link to="/customer/cart" class="cart-button" title="购物车">
            <el-icon :size="19"><ShoppingBag /></el-icon>
            <span class="cart-count num" v-if="cartStore.count > 0">{{ cartStore.count > 99 ? '99+' : cartStore.count }}</span>
          </router-link>
          <el-dropdown trigger="click" @command="onCommand">
            <button class="user-chip">
              <span class="user-avatar">{{ initial }}</span>
              <span class="user-name">{{ authStore.user?.realName || authStore.user?.username }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item command="orders">
                  <el-icon><List /></el-icon> 我的订单
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="site-main">
      <router-view />
    </main>

    <footer class="site-footer">
      <div class="footer-inner">
        <span class="footer-brand">拾光咖啡 · BEAN &amp; BREW</span>
        <span class="footer-text">现点现做，把时间留给一杯好咖啡。</span>
      </div>
    </footer>

    <!-- 移动端底部导航 -->
    <nav class="tabbar">
      <router-link
        v-for="item in navs"
        :key="item.to"
        :to="item.to"
        class="tab-link"
        :class="{ active: isActive(item) }"
      >
        <span class="tab-icon">
          <el-icon :size="21"><component :is="item.icon" /></el-icon>
          <span v-if="item.to === '/customer/cart' && cartStore.count > 0" class="tab-badge num">{{ cartStore.count > 99 ? '99+' : cartStore.count }}</span>
        </span>
        <span>{{ item.label }}</span>
      </router-link>
      <router-link to="/customer/profile" class="tab-link" :class="{ active: route.path === '/customer/profile' }">
        <span class="tab-icon"><el-icon :size="21"><User /></el-icon></span>
        <span>我的</span>
      </router-link>
    </nav>
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const cartStore = useCartStore()

const navs = [
  { to: '/customer/menu', label: '点单', icon: 'Coffee' },
  { to: '/customer/cart', label: '购物车', icon: 'ShoppingCart' },
  { to: '/customer/orders', label: '我的订单', icon: 'List' },
  { to: '/customer/coupons', label: '优惠券', icon: 'Ticket' }
]

const initial = computed(() => {
  const name = authStore.user?.realName || authStore.user?.username || 'U'
  return String(name).slice(0, 1).toUpperCase()
})

function isActive(item) {
  if (item.to === '/customer/orders') {
    return route.path === '/customer/orders' || route.path.startsWith('/customer/orders/')
  }
  return route.path === item.to
}

function refreshCart() {
  if (authStore.role === 'CUSTOMER') cartStore.refresh()
}

function onCommand(cmd) {
  if (cmd === 'profile') router.push('/customer/profile')
  else if (cmd === 'orders') router.push('/customer/orders')
  else if (cmd === 'logout') logout()
}

function logout() {
  ElMessageBox.confirm('退出后需要重新登录，确定要退出吗？', '退出登录', {
    confirmButtonText: '退出登录',
    cancelButtonText: '再待一会',
    type: 'warning'
  }).then(() => {
    authStore.logout()
    cartStore.clear()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }).catch(() => {})
}

onMounted(() => {
  refreshCart()
  window.addEventListener('cart-updated', refreshCart)
})
onBeforeUnmount(() => window.removeEventListener('cart-updated', refreshCart))
watch(() => route.path, refreshCart)
</script>

<style scoped>
.site {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(1000px 480px at 88% -8%, rgba(224, 166, 106, 0.22), transparent 62%),
    radial-gradient(800px 420px at -5% 20%, rgba(255, 255, 255, 0.7), transparent 65%),
    var(--cream-100);
}

.announce {
  background: linear-gradient(90deg, #2b1a12, #4a2c1c 55%, #2b1a12);
  color: #f2dfc8;
  font-size: 12px;
  letter-spacing: 0.04em;
}
.announce-inner {
  max-width: 1280px;
  margin: 0 auto;
  padding: 7px 32px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.announce-dot {
  display: inline-block;
  width: 6px; height: 6px; border-radius: 50%;
  background: #8fd19e;
  margin-right: 7px;
  box-shadow: 0 0 0 3px rgba(143, 209, 158, 0.16);
}
.announce-text { color: rgba(242, 223, 200, 0.55); }

.site-header {
  position: sticky;
  top: 0;
  z-index: 40;
  background: rgba(251, 247, 242, 0.88);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(233, 223, 210, 0.8);
}
.header-inner {
  max-width: 1280px;
  height: 74px;
  margin: 0 auto;
  padding: 0 32px;
  display: flex;
  align-items: center;
  gap: 24px;
}

.brand { display: inline-flex; align-items: center; gap: 11px; flex-shrink: 0; }
.brand-logo {
  width: 42px; height: 42px; border-radius: 50%;
  display: grid; place-items: center;
  background: linear-gradient(145deg, var(--coffee-700), var(--coffee-900));
  box-shadow: 0 6px 16px rgba(43, 26, 18, 0.22);
}
.brand-logo img { width: 25px; height: 25px; filter: brightness(0) invert(1); opacity: 0.92; }
.brand-text { display: flex; flex-direction: column; line-height: 1.1; }
.brand-name { font-family: var(--font-display); font-weight: 700; font-size: 20px; letter-spacing: 1.5px; color: var(--coffee-900); }
.brand-sub { font-size: 9px; letter-spacing: 0.24em; color: var(--caramel-600); margin-top: 4px; font-weight: 700; }

.main-nav {
  display: flex;
  align-items: center;
  gap: 4px;
  margin: 0 auto;
  padding: 4px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid rgba(233, 223, 210, 0.75);
}
.nav-link {
  display: flex; align-items: center; gap: 6px;
  padding: 8px 16px;
  border-radius: 99px;
  font-size: 14px;
  font-weight: 500;
  color: var(--ink-soft);
  position: relative;
  transition: all 0.18s ease;
  white-space: nowrap;
}
.nav-link:hover { color: var(--coffee-700); background: rgba(250, 236, 217, 0.6); }
.nav-link.active {
  background: linear-gradient(135deg, var(--coffee-700), var(--coffee-900));
  color: #fff6e9;
  font-weight: 600;
  box-shadow: 0 6px 16px rgba(43, 26, 18, 0.2);
}
.nav-badge {
  min-width: 18px; height: 18px; padding: 0 5px;
  border-radius: 99px;
  background: var(--caramel-500); color: #fff;
  font-size: 11px; font-weight: 700;
  display: inline-flex; align-items: center; justify-content: center;
  line-height: 1;
}
.nav-link.active .nav-badge { background: var(--caramel-400); color: #2b1a12; }

.header-actions { display: flex; align-items: center; gap: 10px; flex-shrink: 0; }
.cart-button {
  position: relative;
  width: 41px; height: 41px;
  border-radius: 50%;
  display: grid; place-items: center;
  border: 1px solid var(--line);
  background: var(--white);
  color: var(--coffee-700);
  transition: all 0.18s ease;
}
.cart-button:hover { border-color: var(--caramel-400); transform: translateY(-1px); box-shadow: var(--shadow-sm); }
.cart-count {
  position: absolute; top: -4px; right: -4px;
  min-width: 18px; height: 18px; padding: 0 5px;
  border-radius: 99px;
  background: var(--danger); color: #fff;
  font-size: 10.5px; font-weight: 700; line-height: 1;
  display: flex; align-items: center; justify-content: center;
  border: 2px solid var(--cream-50);
}
.user-chip {
  display: flex; align-items: center; gap: 7px;
  padding: 4px 12px 4px 4px;
  border-radius: 99px;
  background: var(--white);
  border: 1px solid var(--line);
  cursor: pointer;
  color: var(--ink-soft);
  font-family: inherit;
  transition: border-color 0.18s ease;
}
.user-chip:hover { border-color: var(--caramel-400); }
.user-avatar {
  width: 31px; height: 31px; border-radius: 50%;
  display: grid; place-items: center;
  background: linear-gradient(135deg, #d79a5b, #9a5d34);
  color: #fff; font-weight: 700; font-size: 13px;
}
.user-name { max-width: 84px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-size: 13px; font-weight: 500; }

.site-main { flex: 1; }
.site-footer { border-top: 1px solid rgba(233, 223, 210, 0.75); margin-top: 10px; }
.footer-inner {
  max-width: 1280px; margin: 0 auto; padding: 20px 32px 26px;
  display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap;
  font-size: 12px; color: var(--muted);
}
.footer-brand { font-weight: 700; letter-spacing: 0.06em; color: var(--ink-soft); }
.footer-text { color: var(--muted-light); }

.tabbar { display: none; }

@media (max-width: 1080px) {
  .main-nav { display: none; }
  .header-actions { margin-left: auto; }
}

@media (max-width: 768px) {
  .announce { display: none; }
  .site-header { top: 0; }
  .header-inner { height: 62px; padding: 0 16px; gap: 10px; }
  .brand-logo { width: 36px; height: 36px; }
  .brand-logo img { width: 21px; height: 21px; }
  .brand-name { font-size: 18px; }
  .brand-sub { font-size: 8px; }
  .cart-button { width: 37px; height: 37px; }
  .user-chip { padding: 3px; }
  .user-name, .user-chip > .el-icon { display: none; }
  .user-avatar { width: 29px; height: 29px; }
  .footer-inner { padding: 16px 16px 22px; justify-content: center; text-align: center; }
  .footer-text { display: none; }

  .tabbar {
    display: flex;
    position: sticky;
    bottom: 0;
    z-index: 45;
    background: rgba(255, 252, 247, 0.96);
    backdrop-filter: blur(14px);
    border-top: 1px solid var(--line);
    padding: 6px 6px calc(6px + env(safe-area-inset-bottom));
    margin-top: auto;
  }
  .tab-link {
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 2px;
    padding: 5px 0 3px;
    border-radius: 12px;
    font-size: 11px;
    color: var(--muted);
    font-weight: 500;
    transition: color 0.18s ease;
  }
  .tab-link.active { color: var(--coffee-700); font-weight: 700; }
  .tab-icon { position: relative; display: inline-flex; }
  .tab-link.active .tab-icon::after {
    content: ''; position: absolute; left: 50%; bottom: -5px; transform: translateX(-50%);
    width: 4px; height: 4px; border-radius: 50%; background: var(--caramel-500);
  }
  .tab-badge {
    position: absolute; top: -5px; left: 14px;
    min-width: 16px; height: 16px; padding: 0 4px; border-radius: 99px;
    background: var(--danger); color: #fff; font-size: 9.5px; font-weight: 700;
    display: inline-flex; align-items: center; justify-content: center; line-height: 1;
  }
}
</style>
