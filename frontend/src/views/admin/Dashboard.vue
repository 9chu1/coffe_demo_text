<template>
  <div class="page dashboard-page">
    <div class="page-header">
      <div>
        <div class="eyebrow">OVERVIEW</div>
        <h1 class="page-title">销售看板</h1>
        <p class="page-subtitle">看看今天的小店表现如何。统计口径：有效订单（已支付 / 制作中 / 已完成），按下单日期归属。</p>
      </div>
      <div class="date-tools">
        <el-button :class="{ 'is-quick-active': isToday }" round @click="pickDay(0)">今日</el-button>
        <el-button :class="{ 'is-quick-active': isYesterday }" round @click="pickDay(-1)">昨日</el-button>
        <el-date-picker v-model="date" type="date" value-format="YYYY-MM-DD" :clearable="false" format="YYYY 年 MM 月 DD 日" placeholder="选择日期" style="width: 168px" @change="loadData" />
        <el-button circle plain :loading="loading" title="刷新" @click="loadData"><el-icon v-if="!loading"><Refresh /></el-icon></el-button>
      </div>
    </div>

    <!-- 四张统计卡 -->
    <div class="kpi-grid">
      <article class="kpi kpi-orders">
        <div class="kpi-top"><span class="kpi-icon"><el-icon><Tickets /></el-icon></span><span class="kpi-tag">ORDER COUNT</span></div>
        <span class="kpi-label">当日订单数</span>
        <strong class="kpi-num num">{{ loading ? '—' : data.orderCount }}</strong>
        <span class="kpi-foot">含制作中与已完成的有效订单</span>
      </article>
      <article class="kpi kpi-sales">
        <div class="kpi-top"><span class="kpi-icon"><el-icon><Coin /></el-icon></span><span class="kpi-tag">SALES</span></div>
        <span class="kpi-label">当日销售额</span>
        <strong class="kpi-num num"><small>¥</small>{{ loading ? '—' : formatMoney(data.salesAmount) }}</strong>
        <span class="kpi-foot">按下单时间统计的实付金额</span>
      </article>
      <article class="kpi kpi-pending">
        <div class="kpi-top"><span class="kpi-icon"><el-icon><Bell /></el-icon></span><span class="kpi-tag">TO HANDLE</span></div>
        <span class="kpi-label">待处理订单</span>
        <strong class="kpi-num num">{{ loading ? '—' : data.pendingCount }}</strong>
        <span class="kpi-foot">当前待接单 + 制作中的订单</span>
      </article>
      <article class="kpi kpi-products">
        <div class="kpi-top"><span class="kpi-icon"><el-icon><Goods /></el-icon></span><span class="kpi-tag">ON SALE</span></div>
        <span class="kpi-label">在售商品</span>
        <strong class="kpi-num num">{{ loading ? '—' : data.onSaleCount }}</strong>
        <span class="kpi-foot">当前处于上架状态的全部商品</span>
      </article>
    </div>

    <div class="dash-grid">
      <!-- 热销榜 -->
      <section class="panel top-panel">
        <div class="panel-header">
          <div>
            <h3 class="panel-title">热销 TOP 5</h3>
            <span class="panel-desc">{{ date }} · 按销量排序</span>
          </div>
          <span class="soft-badge"><el-icon><TrendCharts /></el-icon>当日排行</span>
        </div>
        <div v-if="loading" class="rank-skeleton">
          <div v-for="n in 4" :key="n" class="skeleton" style="height: 46px; border-radius: 12px; margin-top: 12px"></div>
        </div>
        <div v-else-if="!data.topProducts || data.topProducts.length === 0" class="empty-box mini-empty">
          <div class="empty-icon"><el-icon><CoffeeCup /></el-icon></div>
          <p class="empty-title">当日暂无销售</p>
          <p class="empty-desc">换一个日期看看，或等待顾客下单后再来检查。</p>
        </div>
        <ol v-else class="rank-list">
          <li v-for="(item, index) in data.topProducts" :key="item.productId" class="rank-item">
            <span class="rank-no" :class="'rank-' + (index + 1)">{{ index + 1 }}</span>
            <div class="rank-main">
              <div class="rank-line">
                <strong class="rank-name">{{ item.productName }}</strong>
                <span class="rank-amount num">¥{{ formatMoney(item.totalAmount) }}</span>
              </div>
              <div class="rank-bar-track"><i class="rank-bar" :style="{ width: barWidth(item.totalQuantity) + '%' }"></i></div>
            </div>
            <span class="rank-qty num">{{ item.totalQuantity }}<small> 杯</small></span>
          </li>
        </ol>
      </section>

      <!-- 时段分布 -->
      <section class="panel hour-panel">
        <div class="panel-header">
          <div>
            <h3 class="panel-title">时段分布</h3>
            <span class="panel-desc">每个时段的下单数量</span>
          </div>
          <span class="soft-badge"><el-icon><Clock /></el-icon>{{ dateShort }}</span>
        </div>
        <div v-if="loading" class="skeleton" style="height: 220px; margin-top: 16px; border-radius: 14px"></div>
        <div v-else-if="!data.hourlyDistribution || data.hourlyDistribution.length === 0" class="empty-box mini-empty">
          <div class="empty-icon"><el-icon><Clock /></el-icon></div>
          <p class="empty-title">还没有时段数据</p>
          <p class="empty-desc">当天有订单后，这里会展示下单高峰时段。</p>
        </div>
        <div v-else class="hour-chart">
          <div class="chart-grid">
            <span v-for="n in 4" :key="n" class="grid-line"></span>
          </div>
          <div class="bars">
            <div v-for="h in data.hourlyDistribution" :key="h.hour" class="bar-col" :title="`${h.hour}:00 · ${h.count} 单`">
              <span class="bar-count num">{{ h.count }}</span>
              <div class="bar-track">
                <i class="bar-fill" :class="{ peak: Number(h.count) === maxCount }" :style="{ height: barHeight(h.count) + '%' }"></i>
              </div>
              <span class="bar-label num">{{ String(h.hour).padStart(2, '0') }}:00</span>
            </div>
          </div>
        </div>
        <div v-if="!loading && data.hourlyDistribution && data.hourlyDistribution.length" class="hour-foot">
          <span><i class="legend-dot peak"></i>高峰时段</span>
          <span>最高 {{ maxCount }} 单 / 小时</span>
        </div>
      </section>
    </div>

    <p class="dash-note"><el-icon><InfoFilled /></el-icon>看板数据来自真实的订单、支付与商品数据；取消或未支付订单不计入销售。</p>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Refresh, Tickets, Coin, Bell, Goods, TrendCharts, Clock, CoffeeCup, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney, localDateString } from '@/utils/helpers'

const date = ref(localDateString())
const today = localDateString()
const yesterdayDate = (() => { const d = new Date(); d.setDate(d.getDate() - 1); return localDateString(d) })()
const yesterday = yesterdayDate
const loading = ref(true)
const data = ref({ orderCount: 0, salesAmount: 0, pendingCount: 0, onSaleCount: 0, topProducts: [], hourlyDistribution: [] })

const isToday = computed(() => date.value === today)
const isYesterday = computed(() => date.value === yesterday)
const dateShort = computed(() => (date.value || '').slice(5).replace('-', ' / '))

const maxCount = computed(() => Math.max(1, ...(data.value.hourlyDistribution || []).map(h => Number(h.count) || 0)))
const maxQty = computed(() => Math.max(1, ...(data.value.topProducts || []).map(p => Number(p.totalQuantity) || 0)))

function barHeight(count) {
  return Math.max(5, Math.round((Number(count) || 0) / maxCount.value * 86))
}
function barWidth(qty) {
  return Math.max(8, Math.round((Number(qty) || 0) / maxQty.value * 100))
}

async function loadData() {
  loading.value = true
  try {
    const res = await request.get('/dashboard', { params: { date: date.value } })
    data.value = {
      orderCount: res?.orderCount ?? 0,
      salesAmount: res?.salesAmount ?? 0,
      pendingCount: res?.pendingCount ?? 0,
      onSaleCount: res?.onSaleCount ?? 0,
      topProducts: res?.topProducts || [],
      hourlyDistribution: res?.hourlyDistribution || []
    }
  } finally {
    loading.value = false
  }
}

function pickDay(offset) {
  const d = new Date()
  d.setDate(d.getDate() + offset)
  date.value = localDateString(d)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.dashboard-page { max-width: 1320px; }
.date-tools { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.date-tools .el-button { margin-left: 0; height: 36px; padding: 0 16px; font-size: 12.5px; }
.date-tools .el-button.is-round { background: rgba(255, 255, 255, 0.7); border-color: var(--line); color: var(--ink-soft); }
.date-tools .el-button.is-quick-active { background: var(--coffee-800); border-color: var(--coffee-800); color: var(--gold-100); }
.date-tools .el-button.is-circle { width: 36px; padding: 0; }

.kpi-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 15px; margin-bottom: 18px; }
.kpi { border-radius: 20px; padding: 18px 19px 16px; background: var(--white); border: 1px solid var(--line-soft); box-shadow: var(--shadow-sm); display: flex; flex-direction: column; min-width: 0; position: relative; overflow: hidden; transition: transform 0.2s, box-shadow 0.2s; }
.kpi:hover { transform: translateY(-2px); box-shadow: var(--shadow-md); }
.kpi::after { content: ''; position: absolute; right: -26px; bottom: -34px; width: 105px; height: 105px; border-radius: 50%; background: var(--kpi-glow, rgba(201, 138, 75, 0.08)); pointer-events: none; }
.kpi-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.kpi-icon { width: 38px; height: 38px; border-radius: 12px; display: grid; place-items: center; font-size: 18px; background: var(--kpi-bg, var(--gold-100)); color: var(--kpi-color, var(--caramel-600)); }
.kpi-tag { font-size: 9px; letter-spacing: 1.6px; color: var(--muted-light); font-weight: 600; }
.kpi-label { font-size: 12px; color: var(--muted); }
.kpi-num { margin-top: 4px; font-size: 32px; font-weight: 700; letter-spacing: 0.3px; color: var(--coffee-900); line-height: 1.25; }
.kpi-num small { font-size: 17px; font-weight: 500; margin-right: 2px; color: var(--caramel-600); }
.kpi-foot { margin-top: 7px; font-size: 10.5px; color: var(--muted-light); line-height: 1.45; }
.kpi-orders { --kpi-bg: #f3e6d8; --kpi-color: #8d5b34; --kpi-glow: rgba(141, 91, 52, 0.09); }
.kpi-sales { --kpi-bg: #fae4c9; --kpi-color: #ad6b2c; --kpi-glow: rgba(224, 166, 106, 0.16); }
.kpi-pending { --kpi-bg: #f8e0d6; --kpi-color: #ad5e43; --kpi-glow: rgba(173, 94, 67, 0.1); }
.kpi-products { --kpi-bg: #dfeade; --kpi-color: #487758; --kpi-glow: rgba(72, 119, 88, 0.1); }

.dash-grid { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(0, 1fr); gap: 16px; align-items: stretch; }
.top-panel, .hour-panel { padding: 22px 22px 20px; min-height: 372px; display: flex; flex-direction: column; }
.panel-header { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; }
.panel-header .panel-desc { display: block; margin-top: 5px; }
.soft-badge { display: inline-flex; align-items: center; gap: 4px; font-size: 10.5px; padding: 5px 9px; border-radius: 99px; background: var(--cream-100); color: var(--muted); white-space: nowrap; }
.mini-empty { padding: 36px 10px 26px; border: none; background: transparent; }
.rank-list { list-style: none; padding: 0; margin: 16px 0 0; display: flex; flex-direction: column; gap: 4px; flex: 1; }
.rank-item { display: flex; align-items: center; gap: 11px; padding: 9px 0; border-bottom: 1px dashed var(--line-soft); }
.rank-item:last-child { border-bottom: none; }
.rank-no { width: 28px; height: 28px; border-radius: 9px; display: grid; place-items: center; font-size: 12px; font-weight: 700; flex-shrink: 0; background: var(--cream-100); color: var(--muted); }
.rank-no.rank-1 { background: linear-gradient(135deg, #f3d08f, #dfa94f); color: #5b3c11; }
.rank-no.rank-2 { background: #e5e2df; color: #5c5651; }
.rank-no.rank-3 { background: #eed4b8; color: #7f512b; }
.rank-main { flex: 1; min-width: 0; }
.rank-line { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; }
.rank-name { font-size: 13px; font-weight: 600; color: var(--coffee-900); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rank-amount { font-size: 11.5px; color: var(--muted); flex-shrink: 0; }
.rank-bar-track { height: 5px; margin-top: 7px; border-radius: 5px; background: var(--cream-100); overflow: hidden; }
.rank-bar { display: block; height: 100%; border-radius: 5px; background: linear-gradient(90deg, var(--caramel-400), var(--caramel-600)); transition: width 0.5s ease; }
.rank-qty { flex-shrink: 0; min-width: 46px; text-align: right; font-size: 16px; font-weight: 600; color: var(--coffee-800); }
.rank-qty small { font-size: 10px; font-weight: 400; color: var(--muted); }
.rank-skeleton { flex: 1; }

.hour-chart { position: relative; flex: 1; margin-top: 18px; min-height: 218px; display: flex; align-items: flex-end; padding: 8px 0 0; overflow-x: auto; }
.chart-grid { position: absolute; left: 0; right: 0; top: 16px; bottom: 10px; display: flex; flex-direction: column; justify-content: space-between; pointer-events: none; }
.grid-line { display: block; height: 1px; background: var(--line-soft); }
.bars { position: relative; z-index: 1; display: flex; align-items: flex-end; justify-content: space-around; gap: 8px; width: 100%; height: 210px; min-width: 180px; }
.bar-col { display: flex; flex-direction: column; align-items: center; gap: 4px; flex: 1; min-width: 30px; max-width: 58px; height: 100%; justify-content: flex-end; }
.bar-count { font-size: 10.5px; color: var(--muted); flex-shrink: 0; }
.bar-track { height: 150px; width: 24px; display: flex; align-items: flex-end; justify-content: center; }
.bar-fill { display: block; width: 100%; border-radius: 7px 7px 4px 4px; background: linear-gradient(180deg, #d9b08a, #bd8a5d); transition: height 0.5s ease; min-height: 4px; }
.bar-fill.peak { background: linear-gradient(180deg, var(--caramel-500), #9c6437); }
.bar-label { font-size: 9.5px; color: var(--muted-light); flex-shrink: 0; }
.hour-foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; padding-top: 11px; margin-top: 4px; border-top: 1px dashed var(--line-soft); font-size: 10.5px; color: var(--muted); }
.hour-foot span { display: inline-flex; align-items: center; gap: 5px; }
.legend-dot { width: 8px; height: 8px; border-radius: 2px; background: var(--caramel-600); display: inline-block; }
.dash-note { display: flex; align-items: flex-start; gap: 5px; margin: 16px 2px 0; font-size: 11px; color: var(--muted-light); line-height: 1.6; }
.dash-note .el-icon { margin-top: 2px; flex-shrink: 0; }

@media (max-width: 1080px) {
  .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dash-grid { grid-template-columns: 1fr; }
}
@media (max-width: 680px) {
  .date-tools { width: 100%; gap: 6px; }
  .kpi-grid { gap: 10px; margin-bottom: 13px; }
  .kpi { padding: 13px 13px 12px; border-radius: 16px; }
  .kpi-icon { width: 32px; height: 32px; border-radius: 10px; font-size: 15px; }
  .kpi-tag { display: none; }
  .kpi-num { font-size: 24px; }
  .kpi-foot { font-size: 9.5px; }
  .top-panel, .hour-panel { padding: 17px 15px 15px; min-height: 0; }
  .dash-grid { gap: 12px; }
}
</style>
