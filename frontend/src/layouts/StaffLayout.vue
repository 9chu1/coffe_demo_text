<template>
  <ConsoleShell
    console-name="店员工作台"
    eyebrow="BARISTA CONSOLE"
    role-label="门店伙伴"
    tip="按支付时间先后接单，留意顾客的取消申请"
    :menus="menus"
  />
</template>

<script setup>
import ConsoleShell from '@/components/ConsoleShell.vue'

const menus = [{ path: '/staff/queue', label: '订单处理', icon: 'List' }]
</script>
