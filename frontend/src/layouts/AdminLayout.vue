<template>
  <ConsoleShell
    console-name="经营管理后台"
    eyebrow="MANAGEMENT CONSOLE"
    role-label="系统管理员"
    tip="关注每日销售看板，及时处理库存与活动"
    :menus="menus"
  />
</template>

<script setup>
import ConsoleShell from '@/components/ConsoleShell.vue'

const menus = [
  { path: '/admin/dashboard', label: '销售看板', icon: 'DataAnalysis' },
  { path: '/admin/products', label: '商品管理', icon: 'Goods' },
  { path: '/admin/categories', label: '分类管理', icon: 'Menu' },
  { path: '/admin/specs', label: '规格管理', icon: 'SetUp' },
  { path: '/admin/accounts', label: '账号管理', icon: 'UserFilled' },
  { path: '/admin/orders', label: '订单管理', icon: 'Document' },
  { path: '/admin/payments', label: '支付记录', icon: 'Wallet' },
  { path: '/admin/coupons', label: '优惠券管理', icon: 'Ticket' }
]
</script>
