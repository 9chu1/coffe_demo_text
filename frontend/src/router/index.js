import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const HOME_PATH = {
  CUSTOMER: '/customer/menu',
  STAFF: '/staff/queue',
  ADMIN: '/admin/dashboard'
}

const routes = [
  { path: '/', redirect: '/login' },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/Register.vue'),
    meta: { public: true, title: '注册' }
  },

  // ---------------- 顾客端 ----------------
  {
    path: '/customer',
    component: () => import('@/layouts/CustomerLayout.vue'),
    meta: { role: 'CUSTOMER' },
    children: [
      { path: 'menu', component: () => import('@/views/customer/Menu.vue'), meta: { title: '点单' } },
      { path: 'cart', component: () => import('@/views/customer/Cart.vue'), meta: { title: '购物车' } },
      { path: 'orders', component: () => import('@/views/customer/Orders.vue'), meta: { title: '我的订单' } },
      { path: 'orders/:id', component: () => import('@/views/customer/OrderDetail.vue'), meta: { title: '订单详情' } },
      { path: 'coupons', component: () => import('@/views/customer/Coupons.vue'), meta: { title: '优惠券' } },
      { path: 'profile', component: () => import('@/views/customer/Profile.vue'), meta: { title: '个人中心' } }
    ]
  },

  // ---------------- 店员端 ----------------
  {
    path: '/staff',
    component: () => import('@/layouts/StaffLayout.vue'),
    meta: { role: 'STAFF' },
    children: [
      { path: 'queue', component: () => import('@/views/staff/Queue.vue'), meta: { title: '订单处理' } },
      { path: 'orders/:id', component: () => import('@/views/staff/OrderDetail.vue'), meta: { title: '订单详情' } }
    ]
  },

  // ---------------- 管理端 ----------------
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'ADMIN' },
    children: [
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '销售看板' } },
      { path: 'products', component: () => import('@/views/admin/Products.vue'), meta: { title: '商品管理' } },
      { path: 'categories', component: () => import('@/views/admin/Categories.vue'), meta: { title: '分类管理' } },
      { path: 'specs', component: () => import('@/views/admin/Specs.vue'), meta: { title: '规格管理' } },
      { path: 'accounts', component: () => import('@/views/admin/Accounts.vue'), meta: { title: '账号管理' } },
      { path: 'orders', component: () => import('@/views/admin/Orders.vue'), meta: { title: '订单管理' } },
      { path: 'orders/:id', component: () => import('@/views/admin/OrderDetail.vue'), meta: { title: '订单详情' } },
      { path: 'payments', component: () => import('@/views/admin/Payments.vue'), meta: { title: '支付记录' } },
      { path: 'coupons', component: () => import('@/views/admin/Coupons.vue'), meta: { title: '优惠券管理' } }
    ]
  },

  // 未匹配的地址：已登录回各自首页，未登录去登录页
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { public: true, title: '页面未找到' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const authStore = useAuthStore()
  if (to.meta.public) {
    if (authStore.isLogin && (to.path === '/login' || to.path === '/register' || to.path === '/')) {
      return HOME_PATH[authStore.role]
    }
    return true
  }
  if (!authStore.isLogin) {
    return '/login'
  }
  if (to.meta.role && to.meta.role !== authStore.role) {
    return HOME_PATH[authStore.role]
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta && to.meta.title ? `${to.meta.title} · 拾光咖啡` : '拾光咖啡 · 在线点单'
})

export default router
