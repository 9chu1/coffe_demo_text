<template>
  <div class="page menu-page">
    <!-- Hero -->
    <section class="hero">
      <div class="hero-glow"></div>
      <div class="hero-ring hr1"></div>
      <div class="hero-ring hr2"></div>
      <div class="hero-copy">
        <div class="hero-eyebrow"><span class="hero-dot"></span>FRESHLY BREWED · {{ dateText }}</div>
        <h1>今天，想喝点什么？</h1>
        <p>你好，{{ displayName }}。现磨咖啡与清爽茶饮都在这里，选一杯喜欢的，慢慢享受当下。</p>
        <div class="hero-search">
          <el-input
            v-model="query.keyword"
            size="large"
            placeholder="搜索想喝的咖啡、拿铁、茶饮…"
            clearable
            class="search-input"
            @keyup.enter="reload"
            @clear="reload"
          >
            <template #prefix><el-icon :size="18"><Search /></el-icon></template>
            <template #append>
              <el-button type="primary" :icon="Search" @click="reload">搜索</el-button>
            </template>
          </el-input>
        </div>
        <div class="hero-meta">
          <span><el-icon><CircleCheckFilled /></el-icon> 现点现做</span>
          <span><el-icon><CircleCheckFilled /></el-icon> 到店自取</span>
          <span><el-icon><CircleCheckFilled /></el-icon> 实时看制作进度</span>
        </div>
      </div>
      <div class="hero-art">
        <div class="hero-art-frame">
          <DrinkVisual name="拿铁" image-url="/images/coffee.svg" size="lg" />
        </div>
        <div class="float-card fc-top">
          <span class="fc-icon"><el-icon><StarFilled /></el-icon></span>
          <div>
            <div class="fc-title">今日推荐</div>
            <div class="fc-sub">香浓拿铁 · 人气之选</div>
          </div>
        </div>
        <div class="float-card fc-bottom">
          <div class="fc-number num">{{ total || '—' }}</div>
          <div class="fc-sub">款在售好味</div>
        </div>
      </div>
    </section>

    <!-- 分类 -->
    <div class="menu-bar">
      <div class="category-pills">
        <button type="button" class="cat-pill" :class="{ active: query.categoryId === undefined }" @click="selectCategory(undefined)">
          <el-icon :size="15"><Coffee /></el-icon> 全部
        </button>
        <button
          v-for="c in categories"
          :key="c.id"
          type="button"
          class="cat-pill"
          :class="{ active: query.categoryId === c.id }"
          @click="selectCategory(c.id)"
        >
          {{ c.name }}
        </button>
      </div>
      <div class="menu-summary">
        <span v-if="query.keyword" class="chip chip-primary">搜索：{{ query.keyword }}</span>
        <span class="summary-text">共 <span class="num">{{ total }}</span> 款</span>
      </div>
    </div>

    <!-- 商品网格 -->
    <div v-if="loading && products.length === 0" class="product-grid">
      <div v-for="n in 8" :key="n" class="product-skeleton">
        <div class="skeleton" style="width: 100%; aspect-ratio: 4 / 3"></div>
        <div style="padding: 16px 16px 18px">
          <div class="skeleton" style="height: 18px; width: 50%; margin-bottom: 10px"></div>
          <div class="skeleton" style="height: 12px; width: 88%; margin-bottom: 6px"></div>
          <div class="skeleton" style="height: 12px; width: 64%; margin-bottom: 16px"></div>
          <div class="skeleton" style="height: 34px; width: 100%"></div>
        </div>
      </div>
    </div>

    <div v-else-if="products.length > 0" class="product-grid" :class="{ 'refreshing': loading }">
      <article v-for="(p, idx) in products" :key="p.id" class="product-card" :style="{ animationDelay: `${Math.min(idx, 8) * 45}ms` }">
        <div class="art-wrap">
          <DrinkVisual :name="p.name" :image-url="p.imageUrl" />
          <span v-if="p.dailyStock <= 0" class="soldout-mask"><span>今日售罄</span></span>
          <span v-else-if="p.dailyStock <= 10" class="art-badge low"><el-icon><Timer /></el-icon>仅剩 {{ p.dailyStock }} 份</span>
          <span v-else-if="p.sales > 0" class="art-badge hot"><el-icon><StarFilled /></el-icon>人气热销</span>
          <span v-if="categoryName(p.categoryId)" class="art-cat">{{ categoryName(p.categoryId) }}</span>
        </div>
        <div class="card-body">
          <div class="card-head">
            <h3 class="name">{{ p.name }}</h3>
            <span class="price"><span class="currency">¥</span><span class="num">{{ formatMoney(p.basePrice) }}</span><span class="qi">起</span></span>
          </div>
          <p class="desc">{{ p.description || '现点现做，把一杯好咖啡交到你手里。' }}</p>
          <div class="card-foot">
            <span class="stock-text" :class="{ low: p.dailyStock > 0 && p.dailyStock <= 10, off: p.dailyStock <= 0 }">
              <span class="stock-dot"></span>{{ p.dailyStock > 0 ? `今日库存 ${p.dailyStock} 份` : '已售罄，明天再来' }}
            </span>
            <el-button type="primary" round :disabled="p.dailyStock <= 0" @click="openSpec(p)">
              <el-icon v-if="p.dailyStock > 0" style="margin-right: 4px"><Plus /></el-icon>
              {{ p.dailyStock <= 0 ? '已售罄' : '选规格' }}
            </el-button>
          </div>
        </div>
      </article>
    </div>

    <div v-else class="empty-box panel empty-panel">
      <div class="empty-icon"><el-icon><CoffeeCup /></el-icon></div>
      <p class="empty-title">没有找到这杯咖啡</p>
      <p class="empty-desc">换个关键词，或者看看其他分类吧。</p>
      <el-button round @click="clearFilters">查看全部商品</el-button>
    </div>

    <div v-if="total > query.pageSize" class="pagination-wrap">
      <el-pagination
        background
        layout="prev, pager, next"
        :total="total"
        :page-size="query.pageSize"
        :current-page="query.pageNum"
        @current-change="onPageChange"
      />
    </div>

    <SpecDialog v-model="dialogVisible" :product="currentProduct" :submitting="adding" @confirm="addCart" />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search, Plus, Timer, StarFilled, Coffee, CoffeeCup, CircleCheckFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { resolveImage, formatMoney } from '@/utils/helpers'
import { useAuthStore } from '@/stores/auth'
import { useCartStore } from '@/stores/cart'
import SpecDialog from '@/components/SpecDialog.vue'
import DrinkVisual from '@/components/DrinkVisual.vue'

const authStore = useAuthStore()
const cartStore = useCartStore()
const categories = ref([])
const products = ref([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const currentProduct = ref(null)
const adding = ref(false)

const query = reactive({
  categoryId: undefined,
  keyword: '',
  pageNum: 1,
  pageSize: 12
})

const displayName = computed(() => authStore.user?.realName || authStore.user?.username || '朋友')
const dateText = computed(() => {
  const d = new Date()
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getMonth() + 1} 月 ${d.getDate()} 日 · ${week}`
})

function categoryName(id) {
  const c = categories.value.find(x => x.id === id)
  return c ? c.name : ''
}

onMounted(async () => {
  try {
    const data = await request.get('/categories', { params: { onlyEnabled: true } })
    categories.value = Array.isArray(data) ? data : []
  } catch (e) { /* 分类加载失败仍可浏览商品 */ }
  reload()
  cartStore.refresh()
})

function reload() {
  query.pageNum = 1
  loadData()
}

function selectCategory(id) {
  query.categoryId = id
  reload()
}

function clearFilters() {
  query.keyword = ''
  query.categoryId = undefined
  reload()
}

function onPageChange(page) {
  query.pageNum = page
  loadData()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function loadData(silent = false) {
  if (!silent) loading.value = true
  try {
    const params = { ...query, keyword: (query.keyword || '').trim() }
    const data = await request.get('/products/customer/page', { params })
    products.value = (data && data.records) || []
    total.value = (data && data.total) || 0
    if (currentProduct.value) {
      const fresh = products.value.find(p => p.id === currentProduct.value.id)
      if (fresh) currentProduct.value = fresh
    }
  } finally {
    loading.value = false
  }
}

function openSpec(product) {
  if (product.dailyStock <= 0) return
  currentProduct.value = product
  dialogVisible.value = true
}

async function addCart(payload, done) {
  if (adding.value) return
  adding.value = true
  try {
    await request.post('/cart/add', payload)
    ElMessage.success(`已将「${currentProduct.value?.name || '商品'}」加入购物车`)
    if (typeof done === 'function') done()
    await cartStore.refresh()
    // 库存与销量已变，静默刷新列表
    await loadData(true)
  } finally {
    adding.value = false
  }
}
</script>

<style scoped>
.menu-page { max-width: 1280px; }

/* Hero */
.hero {
  position: relative;
  overflow: hidden;
  border-radius: 30px;
  padding: 42px 44px;
  margin-bottom: 22px;
  color: #f7ead9;
  background:
    radial-gradient(620px 380px at 82% 16%, rgba(224, 166, 106, 0.32), transparent 65%),
    linear-gradient(135deg, #33200f 0%, #24150c 56%, #1a0e07 100%);
  box-shadow: 0 26px 60px rgba(43, 26, 18, 0.22);
  display: flex;
  align-items: center;
  gap: 28px;
  min-height: 310px;
}
.hero-glow { position: absolute; left: -90px; bottom: -150px; width: 360px; height: 360px; border-radius: 50%; background: radial-gradient(circle, rgba(201, 138, 75, 0.22), transparent 68%); }
.hero-ring { position: absolute; border-radius: 50%; border: 1px solid rgba(240, 199, 149, 0.12); pointer-events: none; }
.hr1 { width: 420px; height: 420px; right: -80px; top: -130px; }
.hr2 { width: 620px; height: 620px; right: -180px; top: -230px; }
.hero-copy { position: relative; z-index: 2; flex: 1; min-width: 0; }
.hero-eyebrow { display: inline-flex; align-items: center; gap: 8px; font-size: 10.5px; font-weight: 700; letter-spacing: 0.18em; color: var(--caramel-300); margin-bottom: 14px; }
.hero-dot { width: 6px; height: 6px; border-radius: 50%; background: #8fd19e; box-shadow: 0 0 0 3px rgba(143, 209, 158, 0.15); }
.hero h1 {
  margin: 0 0 12px;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: clamp(30px, 3.6vw, 46px);
  line-height: 1.2;
  letter-spacing: 1.5px;
  color: #fff9f0;
}
.hero p { margin: 0 0 22px; max-width: 560px; font-size: 14px; line-height: 1.85; color: rgba(247, 234, 217, 0.66); }
.hero-search { max-width: 500px; }
.search-input :deep(.el-input__wrapper) {
  border-radius: 14px 0 0 14px !important;
  box-shadow: none !important;
  padding: 4px 14px;
  background: #fffaf3;
  height: 48px;
}
.search-input :deep(.el-input-group__append) {
  background: var(--caramel-500);
  box-shadow: none !important;
  border-radius: 0 14px 14px 0;
  padding: 0;
  overflow: hidden;
}
.search-input :deep(.el-input-group__append .el-button) { margin: 0; height: 48px; border-radius: 0; background: transparent; color: #fff; border: none; box-shadow: none; padding: 0 20px; font-weight: 600; }
.search-input :deep(.el-input-group__append .el-button:hover) { background: var(--caramel-600); color: #fff; }
.hero-meta { display: flex; flex-wrap: wrap; gap: 8px 20px; margin-top: 18px; font-size: 12px; color: rgba(247, 234, 217, 0.62); }
.hero-meta span { display: inline-flex; align-items: center; gap: 5px; }
.hero-meta .el-icon { color: var(--caramel-300); }

.hero-art { position: relative; z-index: 2; width: 300px; flex-shrink: 0; margin-right: 8px; }
.hero-art-frame {
  width: 100%;
  border-radius: 26px;
  overflow: hidden;
  transform: rotate(3deg);
  box-shadow: 0 24px 50px rgba(13, 6, 2, 0.4);
  border: 4px solid rgba(255, 248, 236, 0.12);
}
.hero-art-frame :deep(.drink) { aspect-ratio: 1 / 0.82; }
.float-card {
  position: absolute;
  display: flex;
  align-items: center;
  gap: 9px;
  background: rgba(255, 250, 243, 0.96);
  color: var(--ink);
  border-radius: 15px;
  padding: 10px 14px;
  box-shadow: 0 14px 30px rgba(13, 6, 2, 0.3);
  white-space: nowrap;
}
.fc-top { top: 16px; left: -38px; transform: rotate(-3deg); }
.fc-bottom { bottom: 10px; right: -14px; transform: rotate(2deg); }
.fc-icon { width: 28px; height: 28px; border-radius: 9px; background: var(--gold-100); color: var(--caramel-600); display: grid; place-items: center; }
.fc-title { font-size: 12.5px; font-weight: 700; color: var(--coffee-900); line-height: 1.3; }
.fc-sub { font-size: 11px; color: var(--muted); }
.fc-number { font-size: 26px; font-weight: 700; color: var(--coffee-800); line-height: 1; }

/* 分类栏 */
.menu-bar { display: flex; align-items: center; justify-content: space-between; gap: 14px; flex-wrap: wrap; margin: 26px 0 18px; }
.category-pills { display: flex; flex-wrap: wrap; gap: 8px; }
.cat-pill {
  display: inline-flex; align-items: center; gap: 5px;
  padding: 8px 17px;
  border-radius: 99px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.72);
  color: var(--ink-soft);
  font-family: inherit;
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.18s ease;
}
.cat-pill:hover { border-color: var(--caramel-400); color: var(--coffee-700); background: #fff; }
.cat-pill.active { background: var(--coffee-800); color: #fff4e4; border-color: var(--coffee-800); font-weight: 600; box-shadow: 0 8px 18px rgba(43, 26, 18, 0.2); }
.menu-summary { display: flex; align-items: center; gap: 10px; }
.summary-text { font-size: 13px; color: var(--muted); white-space: nowrap; }
.summary-text .num { color: var(--ink); font-weight: 700; }

/* 商品网格 */
.product-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 18px; transition: opacity 0.2s; }
.product-grid.refreshing { opacity: 0.6; pointer-events: none; }
.product-skeleton { background: var(--white); border: 1px solid var(--line); border-radius: 22px; overflow: hidden; }
.product-card {
  background: var(--white);
  border: 1px solid var(--line);
  border-radius: 22px;
  overflow: hidden;
  box-shadow: var(--shadow-sm);
  transition: transform 0.24s ease, box-shadow 0.24s ease, border-color 0.24s ease;
  display: flex;
  flex-direction: column;
  animation: card-in 0.42s ease both;
}
@keyframes card-in { from { opacity: 0; transform: translateY(12px); } to { opacity: 1; transform: translateY(0); } }
.product-card:hover { transform: translateY(-5px); box-shadow: 0 20px 42px rgba(70, 43, 24, 0.13); border-color: #e0cdb8; }
.art-wrap { position: relative; overflow: hidden; }
.art-wrap :deep(.drink) { aspect-ratio: 4 / 2.9; }
.art-badge { position: absolute; top: 12px; left: 12px; display: inline-flex; align-items: center; gap: 4px; padding: 4px 10px; border-radius: 99px; font-size: 11px; font-weight: 700; background: rgba(255, 250, 243, 0.92); color: var(--caramel-600); backdrop-filter: blur(6px); box-shadow: 0 2px 8px rgba(30, 15, 5, 0.12); }
.art-badge.low { color: var(--danger); }
.art-cat { position: absolute; top: 12px; right: 12px; padding: 4px 10px; border-radius: 99px; font-size: 11px; font-weight: 600; background: rgba(43, 26, 18, 0.34); color: #fff6ea; backdrop-filter: blur(6px); }
.soldout-mask { position: absolute; inset: 0; z-index: 3; display: grid; place-items: center; background: rgba(30, 18, 10, 0.5); backdrop-filter: grayscale(0.8) blur(1px); }
.soldout-mask span { padding: 7px 20px; border-radius: 99px; background: rgba(255, 249, 240, 0.92); color: var(--coffee-800); font-size: 13px; font-weight: 700; letter-spacing: 0.08em; transform: rotate(-4deg); }
.card-body { padding: 15px 16px 16px; display: flex; flex-direction: column; flex: 1; }
.card-head { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; }
.name { margin: 0; font-family: var(--font-display); font-size: 18px; font-weight: 700; color: var(--coffee-900); line-height: 1.3; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.price { color: var(--caramel-600); white-space: nowrap; }
.price .currency { font-size: 12px; font-weight: 700; margin-right: 1px; }
.price .num { font-size: 21px; font-weight: 700; line-height: 1; }
.price .qi { font-size: 11px; color: var(--muted); margin-left: 2px; }
.desc { margin: 5px 0 12px; font-size: 12.5px; line-height: 1.6; color: var(--muted); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; min-height: 40px; }
.card-foot { margin-top: auto; display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.stock-text { display: inline-flex; align-items: center; gap: 5px; font-size: 11.5px; color: var(--muted); white-space: nowrap; }
.stock-dot { width: 5px; height: 5px; border-radius: 50%; background: var(--success); }
.stock-text.low { color: var(--danger); }
.stock-text.low .stock-dot { background: var(--danger); }
.stock-text.off .stock-dot { background: var(--muted-light); }
.card-foot :deep(.el-button) { padding: 8px 15px; height: 34px; font-size: 13px; border-radius: 99px; box-shadow: none; }

.empty-panel { margin-top: 8px; }
.pagination-wrap { display: flex; justify-content: center; margin-top: 30px; }

@media (max-width: 1000px) {
  .hero-art { width: 250px; }
  .hero { padding: 34px 30px; }
}
@media (max-width: 860px) {
  .hero-art { display: none; }
  .hero { padding: 28px 24px 26px; border-radius: 24px; min-height: 0; }
  .hero p { font-size: 13px; }
}
@media (max-width: 768px) {
  .hero h1 { font-size: 28px; }
  .hero-meta { display: none; }
  .menu-bar { margin: 18px 0 14px; }
  .product-grid { grid-template-columns: repeat(auto-fill, minmax(168px, 1fr)); gap: 12px; }
  .product-card { border-radius: 18px; }
  .card-body { padding: 12px 12px 13px; }
  .card-head { flex-wrap: wrap; gap: 2px 6px; align-items: center; }
  .name { flex: 1 1 100%; font-size: 15px; white-space: normal; overflow: visible; text-overflow: clip; word-break: break-word; }
  .price .num { font-size: 17px; }
  .price .qi { font-size: 10px; margin-left: 1px; }
  .desc { font-size: 12px; -webkit-line-clamp: 1; min-height: 0; margin-bottom: 10px; }
  .stock-text { font-size: 10.5px; }
  .card-foot { flex-direction: column; align-items: stretch; gap: 8px; }
  .card-foot :deep(.el-button) { width: 100%; }
  .art-cat { display: none; }
  .art-badge { top: 8px; left: 8px; font-size: 10px; padding: 3px 8px; }
}
</style>
