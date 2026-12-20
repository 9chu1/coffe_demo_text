<template>
  <div class="page admin-payments">
    <div class="page-header">
      <div>
        <div class="eyebrow">PAYMENT LEDGER</div>
        <h1 class="page-title">支付记录</h1>
        <p class="page-subtitle">每一笔模拟支付都真实留痕：支付单号、关联订单、金额、支付方式与时间。</p>
      </div>
    </div>

    <section class="panel filter-panel">
      <div class="filter-row">
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" class="date-range" @change="search" />
        <el-button type="primary" round @click="search"><el-icon style="margin-right: 4px"><Search /></el-icon>查询</el-button>
        <el-button text round @click="resetFilter">重置筛选</el-button>
        <span class="result-hint">共 <b class="num">{{ total }}</b> 条支付记录</span>
      </div>
    </section>

    <div class="pay-summary">
      <div class="summary-card"><span class="sum-icon"><el-icon><Tickets /></el-icon></span><div><small>筛选结果 · 支付笔数</small><strong class="num">{{ total }}</strong></div></div>
      <div class="summary-card highlight"><span class="sum-icon"><el-icon><Coin /></el-icon></span><div><small>当前页金额小计</small><strong class="num"><i>¥</i>{{ formatMoney(pageAmount) }}</strong></div></div>
      <div class="summary-card"><span class="sum-icon"><el-icon><CircleCheck /></el-icon></span><div><small>状态</small><strong class="status-num">全部成功</strong></div></div>
    </div>

    <section class="panel table-panel">
      <div v-if="loading && list.length === 0" class="table-skeleton">
        <div v-for="n in 6" :key="n" class="skeleton" style="height: 48px; border-radius: 12px; margin-bottom: 8px"></div>
      </div>
      <div v-else-if="!loading && list.length === 0" class="empty-box">
        <div class="empty-icon"><el-icon><Wallet /></el-icon></div>
        <p class="empty-title">没有找到支付记录</p>
        <p class="empty-desc">可以调整日期范围，或等待顾客完成支付后再来查看。</p>
        <el-button round @click="resetFilter">清空日期筛选</el-button>
      </div>
      <template v-else>
        <el-table :data="list" row-key="id" class="coffee-table" v-loading="loading && list.length > 0" element-loading-background="rgba(255,255,255,.6)">
          <el-table-column label="支付单号" min-width="195">
            <template #default="{ row }"><span class="payment-no num">{{ row.paymentNo }}</span></template>
          </el-table-column>
          <el-table-column label="关联订单" min-width="195">
            <template #default="{ row }"><span class="order-no num">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column label="支付方式" width="108">
            <template #default="{ row }"><span class="pay-method" :class="'pm-' + String(row.payMethod || '').toLowerCase()"><el-icon><component :is="methodIcon(row.payMethod)" /></el-icon>{{ PAY_METHOD_MAP[row.payMethod] || row.payMethod || '未知' }}</span></template>
          </el-table-column>
          <el-table-column label="支付金额" width="110" align="right">
            <template #default="{ row }"><strong class="amount num">¥{{ formatMoney(row.amount) }}</strong></template>
          </el-table-column>
          <el-table-column label="状态" width="92" align="center">
            <template #default><span class="chip chip-success">成功</span></template>
          </el-table-column>
          <el-table-column label="支付时间" width="152">
            <template #default="{ row }"><span class="time num">{{ formatDateTime(row.payTime) }}</span></template>
          </el-table-column>
        </el-table>
        <div v-if="total > pageSize" class="table-footer">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="onPageChange" />
        </div>
      </template>
    </section>
    <p class="foot-note"><el-icon><InfoFilled /></el-icon>金额小计仅统计当前页展示的记录，不代表全部筛选结果的总金额。</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Search, Tickets, Coin, CircleCheck, Wallet, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, formatDateTime, PAY_METHOD_MAP } from '@/utils/helpers'

const list = ref([])
const dateRange = ref([])
const loading = ref(false)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)

const pageAmount = computed(() => Math.round(list.value.reduce((sum, row) => sum + (Number(row.amount) || 0), 0) * 100) / 100)

function methodIcon(method) {
  if (method === 'WECHAT') return 'ChatDotRound'
  if (method === 'BALANCE') return 'Wallet'
  return 'Wallet'
}

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const data = await request.get('/payments/page', { params })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() { pageNum.value = 1; loadData() }
function resetFilter() { dateRange.value = []; search() }
function onPageChange(p) { pageNum.value = p; loadData() }

onMounted(loadData)
</script>

<style scoped>
.admin-payments { max-width: 1320px; }
.filter-panel { padding: 13px 16px; margin-bottom: 14px; }
.filter-row { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.filter-row .el-button { margin-left: 0; }
.date-range { width: 260px !important; }
.result-hint { margin-left: auto; font-size: 11.5px; color: var(--muted); white-space: nowrap; }
.result-hint b { color: var(--coffee-900); font-weight: 600; }
.pay-summary { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-bottom: 14px; }
.summary-card { display: flex; align-items: center; gap: 11px; padding: 12px 15px; border-radius: 17px; background: rgba(255, 255, 255, 0.7); border: 1px solid var(--line-soft); }
.summary-card.highlight { background: linear-gradient(135deg, #2f2118, #5b3a28); color: #fff3e4; border-color: transparent; box-shadow: var(--shadow-md); }
.sum-icon { width: 36px; height: 36px; border-radius: 11px; display: grid; place-items: center; background: var(--gold-100); color: var(--caramel-600); font-size: 17px; flex-shrink: 0; }
.summary-card.highlight .sum-icon { background: rgba(255, 255, 255, 0.12); color: var(--gold-100); }
.summary-card div { display: flex; flex-direction: column; line-height: 1.35; }
.summary-card small { font-size: 10.5px; color: var(--muted); }
.summary-card.highlight small { color: #d9c0a8; }
.summary-card strong { font-size: 22px; font-weight: 600; color: var(--coffee-900); margin-top: 1px; }
.summary-card.highlight strong { color: #fff4e5; }
.summary-card strong i { font-style: normal; font-size: 13px; font-weight: 400; margin-right: 2px; color: var(--gold-100); opacity: 0.8; }
.summary-card .status-num { font-family: var(--font-display); font-size: 18px; font-weight: 500; color: var(--success); }
.table-panel { padding: 14px 16px 10px; overflow: hidden; }
.table-skeleton { padding: 4px 2px; }
.payment-no { font-size: 11.5px; color: var(--ink-soft); letter-spacing: 0.1px; }
.order-no { font-size: 11.5px; color: var(--muted); }
.amount { font-size: 14px; color: var(--coffee-900); font-weight: 600; }
.time { font-size: 11.5px; color: var(--muted); }
.chip-success { background: #e4efe5; color: #437357; }
.pay-method { display: inline-flex; align-items: center; gap: 4px; font-size: 11.5px; white-space: nowrap; padding: 4px 8px; border-radius: 8px; }
.pay-method .el-icon { font-size: 13px; }
.pm-alipay { background: #e6f0fb; color: #3d6b9d; }
.pm-wechat { background: #e3f2e7; color: #3d7b51; }
.pm-balance { background: #faecd9; color: #a36a2a; }
.foot-note { display: flex; align-items: flex-start; gap: 5px; margin: 13px 2px 0; font-size: 10.5px; color: var(--muted-light); line-height: 1.55; }
.foot-note .el-icon { margin-top: 1px; }
:deep(.el-table td.el-table__cell) { padding: 10px 0; }
@media (max-width: 760px) {
  .pay-summary { grid-template-columns: 1fr 1fr; gap: 8px; }
  .summary-card:last-child { display: none; }
  .date-range { width: 100% !important; }
  .result-hint { margin-left: 0; }
  .table-panel { padding: 10px 8px 8px; }
}
</style>
