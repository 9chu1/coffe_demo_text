<template>
  <el-dialog v-model="visible" width="500px" :show-close="true" align-center class="spec-dialog" @closed="handleClosed">
    <template #header>
      <div class="dialog-title">
        <span class="dialog-eyebrow">CUSTOMIZE YOUR CUP</span>
        <span class="dialog-heading">定制你的这一杯</span>
      </div>
    </template>

    <div v-if="product" class="product-info">
      <div class="product-art">
        <DrinkVisual :name="product.name" :image-url="product.imageUrl" size="sm" />
      </div>
      <div class="product-meta">
        <div class="product-name">{{ product.name }}</div>
        <div class="product-desc">{{ product.description || '现点现做，新鲜好味' }}</div>
        <div class="product-tags">
          <span class="chip chip-warning">库存 {{ product.dailyStock }} 份</span>
          <span class="chip">现点现做</span>
        </div>
      </div>
    </div>

    <div v-if="loadingSpec" class="spec-loading">
      <div class="skeleton" style="height: 24px; width: 34%; margin-bottom: 12px"></div>
      <div class="spec-skeleton-row">
        <div class="skeleton" style="height: 38px; width: 84px"></div>
        <div class="skeleton" style="height: 38px; width: 84px"></div>
        <div class="skeleton" style="height: 38px; width: 84px"></div>
      </div>
      <div class="skeleton" style="height: 24px; width: 28%; margin: 20px 0 12px"></div>
      <div class="spec-skeleton-row">
        <div class="skeleton" style="height: 38px; width: 84px"></div>
        <div class="skeleton" style="height: 38px; width: 84px"></div>
      </div>
    </div>

    <template v-else>
      <div v-for="(item, idx) in specData" :key="item.group.id" class="spec-group">
        <div class="group-head">
          <span class="group-name">{{ item.group.name }}</span>
          <span class="group-step num">0{{ idx + 1 }}</span>
        </div>
        <div v-if="item.options.length" class="option-list">
          <button
            v-for="opt in item.options"
            :key="opt.id"
            type="button"
            class="option-chip"
            :class="{ selected: selected[item.group.id] === opt.id }"
            @click="selected[item.group.id] = opt.id"
          >
            <span class="option-name">{{ opt.name }}</span>
            <span v-if="Number(opt.extraPrice) > 0" class="option-extra">+¥{{ formatMoney(opt.extraPrice) }}</span>
            <el-icon v-if="selected[item.group.id] === opt.id" class="option-check"><Check /></el-icon>
          </button>
        </div>
        <div v-else class="option-empty">暂无可选规格</div>
      </div>
      <div v-if="!loadingSpec && specData.length === 0" class="option-empty">暂未配置规格，请稍后再试</div>

      <div class="quantity-row">
        <div>
          <div class="group-name" style="margin-bottom: 2px">数量</div>
          <div class="quantity-hint">本次最多可加 {{ maxQuantity }} 份</div>
        </div>
        <el-input-number v-model="quantity" :min="1" :max="Math.max(1, maxQuantity)" :disabled="maxQuantity <= 0" />
      </div>
    </template>

    <template #footer>
      <div class="dialog-footer">
        <div class="footer-price">
          <span class="footer-label">合计</span>
          <span class="footer-amount num">¥{{ formatMoney(currentPrice * quantity) }}</span>
          <span v-if="selectedOptions.length" class="footer-spec">{{ selectedOptions.map(o => o.name).join(' / ') }}</span>
        </div>
        <div class="footer-actions">
          <el-button size="large" @click="visible = false">取消</el-button>
          <el-button type="primary" size="large" :loading="submitting" :disabled="loadingSpec || !specData.length || maxQuantity <= 0" @click="confirm">
            加入购物车
          </el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Check } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney } from '@/utils/helpers'
import DrinkVisual from '@/components/DrinkVisual.vue'

const props = defineProps({
  modelValue: Boolean,
  product: Object,
  submitting: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue', 'confirm'])

const visible = ref(props.modelValue)
const specData = ref([])
const selected = reactive({})
const quantity = ref(1)
const loadingSpec = ref(false)

watch(
  () => props.modelValue,
  async (val) => {
    visible.value = val
    if (val && props.product) {
      reset()
      await loadSpecs()
    }
  }
)

watch(visible, (val) => emit('update:modelValue', val))

async function loadSpecs() {
  loadingSpec.value = true
  specData.value = []
  try {
    const data = await request.get('/specs/groups')
    specData.value = Array.isArray(data) ? data : []
    // 默认选中每组第一个选项
    specData.value.forEach((item) => {
      if (item.options && item.options.length > 0) {
        selected[item.group.id] = item.options[0].id
      }
    })
  } finally {
    loadingSpec.value = false
  }
}

const maxQuantity = computed(() => (props.product ? Number(props.product.dailyStock) || 0 : 0))

const selectedOptions = computed(() => {
  const ids = Object.values(selected)
  const options = []
  specData.value.forEach((item) => {
    ;(item.options || []).forEach((opt) => {
      if (ids.includes(opt.id)) options.push(opt)
    })
  })
  return options
})

const currentPrice = computed(() => {
  if (!props.product) return 0
  const extra = selectedOptions.value.reduce((sum, opt) => sum + Number(opt.extraPrice || 0), 0)
  return Number(props.product.basePrice) + extra
})

function reset() {
  Object.keys(selected).forEach((k) => delete selected[k])
  quantity.value = 1
  specData.value = []
}

function confirm() {
  if (!props.product) return
  if (!specData.value.length) {
    ElMessage.warning('暂无可选规格')
    return
  }
  const ids = specData.value.map((item) => selected[item.group.id])
  if (ids.some((id) => id === undefined || id === null)) {
    ElMessage.warning('请为每个规格组选择一个选项')
    return
  }
  if (quantity.value > maxQuantity.value) {
    ElMessage.warning('所选数量超过当前库存')
    return
  }
  const specText = selectedOptions.value.map((o) => o.name).join('/')
  emit(
    'confirm',
    {
      productId: props.product.id,
      specOptionIds: ids.join(','),
      specText,
      unitPrice: currentPrice.value,
      quantity: quantity.value
    },
    () => {
      visible.value = false
    }
  )
}

function handleClosed() {
  reset()
}
</script>

<style scoped>
.dialog-title { display: flex; flex-direction: column; gap: 3px; }
.dialog-eyebrow { font-size: 10px; font-weight: 700; letter-spacing: 0.18em; color: var(--caramel-600); }
.dialog-heading { font-family: var(--font-display); font-size: 21px; font-weight: 700; color: var(--coffee-900); }

.product-info {
  display: flex;
  gap: 14px;
  padding: 12px;
  border-radius: 16px;
  background: var(--cream-50);
  border: 1px solid var(--line-soft);
  margin-bottom: 18px;
}
.product-art { width: 92px; height: 92px; border-radius: 13px; overflow: hidden; flex-shrink: 0; }
.product-art :deep(.drink) { height: 100%; aspect-ratio: auto; }
.product-meta { min-width: 0; display: flex; flex-direction: column; justify-content: center; }
.product-name { font-size: 17px; font-weight: 700; color: var(--coffee-900); line-height: 1.3; }
.product-desc { margin-top: 3px; font-size: 12px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.product-tags { display: flex; gap: 6px; margin-top: 6px; flex-wrap: wrap; }

.spec-loading { padding: 4px 0; }
.spec-skeleton-row { display: flex; gap: 8px; }

.spec-group { margin-bottom: 16px; }
.group-head { display: flex; align-items: center; gap: 8px; margin-bottom: 9px; }
.group-name { font-size: 13.5px; font-weight: 700; color: var(--ink); }
.group-step { font-size: 10px; color: var(--muted-light); font-weight: 700; letter-spacing: 0.06em; }
.option-list { display: flex; flex-wrap: wrap; gap: 8px; }
.option-chip {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 9px 16px;
  border-radius: 11px;
  border: 1px solid var(--line);
  background: var(--white);
  color: var(--ink-soft);
  font-family: inherit;
  font-size: 13.5px;
  cursor: pointer;
  transition: all 0.16s ease;
}
.option-chip:hover { border-color: var(--caramel-400); color: var(--coffee-700); }
.option-chip.selected {
  border-color: var(--coffee-600);
  background: var(--gold-100);
  color: var(--coffee-800);
  font-weight: 600;
  box-shadow: 0 0 0 2px rgba(138, 90, 59, 0.08);
}
.option-extra { font-size: 11.5px; color: var(--caramel-600); font-weight: 700; }
.option-check { position: absolute; top: -6px; right: -6px; width: 15px; height: 15px; border-radius: 50%; background: var(--coffee-600); color: #fff; font-size: 10px; padding: 2px; }
.option-empty { font-size: 12.5px; color: var(--muted); padding: 6px 0; }

.quantity-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}
.quantity-hint { font-size: 11.5px; color: var(--muted); }

.dialog-footer { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.footer-price { display: flex; flex-wrap: wrap; align-items: baseline; gap: 4px 8px; text-align: left; }
.footer-label { font-size: 12px; color: var(--muted); }
.footer-amount { font-size: 24px; font-weight: 700; color: var(--caramel-600); line-height: 1; }
.footer-spec { width: 100%; font-size: 11px; color: var(--muted); }
.footer-actions { display: flex; gap: 8px; margin-left: auto; }

@media (max-width: 768px) {
  .product-art { width: 76px; height: 76px; }
  .dialog-footer { flex-direction: column; align-items: stretch; }
  .footer-actions { display: flex; width: 100%; margin-left: 0; }
  .footer-actions .el-button { flex: 1; margin-left: 0; }
  .option-chip { padding: 8px 13px; }
}
</style>
