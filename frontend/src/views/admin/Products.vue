<template>
  <div class="page admin-products">
    <div class="page-header">
      <div>
        <div class="eyebrow">MENU CATALOG</div>
        <h1 class="page-title">商品管理</h1>
        <p class="page-subtitle">维护菜单上的每一杯饮品：分类、基础价、每日库存与上架状态。</p>
      </div>
      <el-button type="primary" size="large" round @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增商品
      </el-button>
    </div>

    <section class="panel filter-panel">
      <div class="filter-row">
        <el-input v-model="keyword" placeholder="搜索商品名称…" clearable class="search-input" @keyup.enter="search" @clear="search">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="categoryId" placeholder="全部分类" clearable class="cat-select" @change="search">
          <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-button type="primary" plain round @click="search">搜索</el-button>
        <el-button text round @click="resetFilter">重置筛选</el-button>
        <span class="result-hint">共 <b class="num">{{ total }}</b> 款商品</span>
      </div>
    </section>

    <section class="panel table-panel">
      <div v-if="loading && products.length === 0" class="table-skeleton">
        <div v-for="n in 5" :key="n" class="skeleton" style="height: 58px; border-radius: 12px; margin-bottom: 9px"></div>
      </div>
      <div v-else-if="!loading && products.length === 0" class="empty-box">
        <div class="empty-icon"><el-icon><Goods /></el-icon></div>
        <p class="empty-title">没有找到符合条件的商品</p>
        <p class="empty-desc">试试更换关键词或分类，也可以直接新增一款商品。</p>
        <el-button type="primary" round @click="openCreate">新增商品</el-button>
      </div>
      <template v-else>
        <el-table :data="products" row-key="id" class="coffee-table" v-loading="loading && products.length > 0" element-loading-background="rgba(255,255,255,.6)">
          <el-table-column label="商品" min-width="260">
            <template #default="{ row }">
              <div class="product-cell">
                <div class="product-thumb"><DrinkVisual :name="row.name" :image-url="row.imageUrl" size="sm" /></div>
                <div class="product-text">
                  <strong>{{ row.name }}</strong>
                  <span>{{ row.description || '暂无商品简介' }}</span>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="分类" width="130">
            <template #default="{ row }"><span class="chip chip-info">{{ categoryName(row.categoryId) }}</span></template>
          </el-table-column>
          <el-table-column label="基础价" width="100" align="right">
            <template #default="{ row }"><strong class="price num">¥{{ formatMoney(row.basePrice) }}</strong></template>
          </el-table-column>
          <el-table-column label="每日库存" width="108" align="center">
            <template #default="{ row }">
              <span class="num" :class="{ 'low-stock': Number(row.dailyStock) <= 10 }">{{ row.dailyStock }}</span>
              <i v-if="Number(row.dailyStock) <= 10" class="low-dot" title="库存偏低"></i>
            </template>
          </el-table-column>
          <el-table-column label="累计销量" width="95" align="center">
            <template #default="{ row }"><span class="num muted-num">{{ row.sales || 0 }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }"><span class="chip" :class="row.status === 1 ? 'chip-success' : 'chip-muted'">{{ row.status === 1 ? '在售' : '已下架' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="192" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="toggleStatus(row)">{{ row.status === 1 ? '下架' : '上架' }}</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="total > pageSize" class="table-footer">
          <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="onPageChange" />
        </div>
      </template>
    </section>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑商品' : '新增商品'" width="560px" align-center destroy-on-close @closed="onDialogClosed">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="product-form">
        <div class="form-image-row">
          <div class="preview-card"><DrinkVisual :name="form.name || '拿铁'" :image-url="form.imageUrl" size="sm" /></div>
          <div class="upload-info">
            <strong>商品图片</strong>
            <p>建议使用 1:1 或 4:3 的清晰图片。未上传时将按商品名称显示默认插画。</p>
            <div class="upload-actions">
              <el-upload :action="uploadAction" :headers="uploadHeaders" name="file" accept=".jpg,.jpeg,.png,.gif,.webp,image/jpeg,image/png,image/gif,image/webp" :before-upload="beforeUpload" :on-success="onUploadSuccess" :on-error="onUploadError" :show-file-list="false">
                <el-button round plain size="small" :loading="uploading"><el-icon style="margin-right: 4px"><Upload /></el-icon>上传图片</el-button>
              </el-upload>
              <el-button v-if="isCustomImage" link type="info" size="small" @click="form.imageUrl = '/images/coffee.svg'">恢复默认插画</el-button>
            </div>
            <small>支持 jpg / png / gif / webp，单张不超过 5MB。</small>
          </div>
        </div>
        <div class="form-grid">
          <el-form-item label="商品名称" prop="name" class="span-2">
            <el-input v-model="form.name" maxlength="50" show-word-limit placeholder="例如：生椰拿铁" />
          </el-form-item>
          <el-form-item label="所属分类" prop="categoryId">
            <el-select v-model="form.categoryId" placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="基础价（元）" prop="basePrice">
            <el-input-number v-model="form.basePrice" :min="0.01" :max="9999" :precision="2" :step="1" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="每日库存（杯）" prop="dailyStock">
            <el-input-number v-model="form.dailyStock" :min="0" :max="99999" :step="10" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="上架状态" prop="status">
            <div class="switch-row"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /><span>{{ form.status === 1 ? '立即在菜单中展示' : '保存为已下架' }}</span></div>
          </el-form-item>
          <el-form-item label="商品简介" prop="description" class="span-2">
            <el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="用一两句话描述风味与口感" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button round @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" round :loading="saving" @click="submit">{{ form.id ? '保存修改' : '创建商品' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Goods, Upload } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney } from '@/utils/helpers'
import { useAuthStore } from '@/stores/auth'
import DrinkVisual from '@/components/DrinkVisual.vue'

const authStore = useAuthStore()
const products = ref([])
const categories = ref([])
const keyword = ref('')
const categoryId = ref(null)
const pageNum = ref(1)
const pageSize = 10
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const uploading = ref(false)
const formRef = ref(null)

const uploadAction = '/api/files/upload'
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${authStore.token}` }))
const isCustomImage = computed(() => !!form.imageUrl && !form.imageUrl.endsWith('/coffee.svg'))

const emptyForm = () => ({ id: null, name: '', categoryId: null, basePrice: 15, dailyStock: 80, description: '', imageUrl: '/images/coffee.svg', status: 1 })
const form = reactive(emptyForm())

const rules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }, { min: 1, max: 50, message: '名称最多 50 个字符', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择所属分类', trigger: 'change' }],
  basePrice: [{ required: true, message: '请输入基础价', trigger: 'change' }, { validator: (rule, value, callback) => { if (Number(value) <= 0) callback(new Error('基础价必须大于 0 元')); else callback() }, trigger: 'change' }],
  dailyStock: [{ required: true, message: '请输入每日库存', trigger: 'change' }, { validator: (rule, value, callback) => { if (value === null || value === undefined || Number(value) < 0) callback(new Error('库存不能小于 0')); else callback() }, trigger: 'change' }],
  description: [{ max: 500, message: '简介最多 500 个字符', trigger: 'blur' }]
}

function categoryName(id) {
  return categories.value.find(c => c.id === id)?.name || '未分类'
}

async function loadCategories() {
  categories.value = (await request.get('/categories')) || []
}

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: pageNum.value, pageSize }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (categoryId.value !== null && categoryId.value !== '') params.categoryId = categoryId.value
    const data = await request.get('/products/page', { params })
    products.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function search() { pageNum.value = 1; loadData() }
function resetFilter() { keyword.value = ''; categoryId.value = null; search() }
function onPageChange(p) { pageNum.value = p; loadData() }

function openCreate() {
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, {
    id: row.id, name: row.name, categoryId: row.categoryId, basePrice: Number(row.basePrice),
    dailyStock: row.dailyStock, description: row.description || '', imageUrl: row.imageUrl || '/images/coffee.svg', status: row.status
  })
  dialogVisible.value = true
}
function onDialogClosed() {
  formRef.value?.clearValidate?.()
}

function beforeUpload(file) {
  const allowed = ['image/jpeg', 'image/png', 'image/gif', 'image/webp']
  const okExt = /\.(jpe?g|png|gif|webp)$/i.test(file.name)
  if (!allowed.includes(file.type) && !okExt) {
    ElMessage.warning('仅支持 jpg、png、gif、webp 格式图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return false
  }
  uploading.value = true
  return true
}
function onUploadSuccess(response) {
  uploading.value = false
  if (response && response.code === 200 && response.data && response.data.url) {
    form.imageUrl = response.data.url
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(response?.message || '图片上传失败，请重试')
  }
}
function onUploadError() {
  uploading.value = false
  ElMessage.error('图片上传失败，请检查网络后重试')
}

async function submit() {
  if (saving.value) return
  try { await formRef.value.validate() } catch (e) { return }
  saving.value = true
  try {
    const payload = {
      id: form.id || undefined,
      name: form.name.trim(), categoryId: form.categoryId, description: (form.description || '').trim(),
      basePrice: form.basePrice, imageUrl: form.imageUrl, status: form.status, dailyStock: form.dailyStock
    }
    await request.post('/products/save', payload)
    ElMessage.success(form.id ? '商品已更新' : '商品已创建')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  const actionText = next === 0 ? '下架' : '上架'
  try {
    await ElMessageBox.confirm(`确定要${actionText}「${row.name}」吗？${next === 0 ? '下架后顾客将无法在菜单中点单。' : ''}`, `${actionText}商品`, {
      confirmButtonText: `确定${actionText}`, cancelButtonText: '取消', type: 'warning'
    })
  } catch (e) { return }
  await request.put(`/products/${row.id}/status/${next}`)
  ElMessage.success(`已${actionText}「${row.name}」`)
  await loadData()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定要删除「${row.name}」吗？删除后无法恢复。`, '删除商品', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning', confirmButtonClass: 'el-button--danger'
    })
  } catch (e) { return }
  await request.delete(`/products/${row.id}`)
  ElMessage.success('商品已删除')
  if (products.value.length === 1 && pageNum.value > 1) pageNum.value -= 1
  await loadData()
}

onMounted(async () => {
  await loadCategories()
  await loadData()
})
</script>

<style scoped>
.admin-products { max-width: 1320px; }
.filter-panel { padding: 13px 16px; margin-bottom: 14px; }
.filter-row { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; }
.filter-row .el-button { margin-left: 0; }
.search-input { width: 240px; }
.cat-select { width: 160px; }
.result-hint { margin-left: auto; font-size: 11.5px; color: var(--muted); white-space: nowrap; }
.result-hint b { color: var(--coffee-800); }
.table-panel { padding: 14px 16px 10px; overflow: hidden; }
.table-skeleton { padding: 6px; }
.product-cell { display: flex; align-items: center; gap: 10px; min-width: 0; }
.product-thumb { width: 48px; height: 44px; border-radius: 11px; overflow: hidden; flex-shrink: 0; }
.product-text { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
.product-text strong { font-size: 13px; font-weight: 600; color: var(--coffee-900); }
.product-text span { font-size: 11px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 260px; }
.price { font-size: 13.5px; font-weight: 600; color: var(--coffee-900); }
.muted-num { color: var(--muted); }
.low-stock { color: var(--danger); font-weight: 700; }
.low-dot { display: inline-block; width: 5px; height: 5px; border-radius: 50%; background: var(--danger); vertical-align: middle; margin-left: 4px; }
.chip-muted { background: #efebe7; color: #8b8178; }
:deep(.el-table__row) { transition: background 0.15s; }
:deep(.el-table th.el-table__cell) { padding: 9px 0; }
:deep(.el-table td.el-table__cell) { padding: 9px 0; }

.form-image-row { display: flex; gap: 14px; align-items: center; padding: 11px; margin-bottom: 15px; border-radius: 15px; background: var(--cream-50); border: 1px solid var(--line-soft); }
.preview-card { width: 92px; height: 82px; border-radius: 12px; overflow: hidden; flex-shrink: 0; }
.upload-info { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.upload-info strong { font-size: 12.5px; color: var(--coffee-900); }
.upload-info p { margin: 0; font-size: 11px; color: var(--muted); line-height: 1.5; }
.upload-info small { font-size: 10px; color: var(--muted-light); margin-top: 2px; }
.upload-actions { display: flex; align-items: center; gap: 7px; margin-top: 5px; }
.upload-actions .el-button { margin-left: 0; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 0 14px; }
.span-2 { grid-column: 1 / -1; }
.product-form :deep(.el-form-item) { margin-bottom: 15px; }
.product-form :deep(.el-form-item__label) { font-size: 12px; color: var(--ink-soft); font-weight: 500; padding-bottom: 5px; }
.switch-row { display: flex; align-items: center; gap: 8px; height: 34px; font-size: 11.5px; color: var(--muted); }

@media (max-width: 760px) {
  .filter-row .search-input { width: 100%; }
  .filter-row .cat-select { width: calc(60% - 5px); }
  .result-hint { margin-left: 0; width: 100%; }
  .product-text span { max-width: 150px; }
  .form-grid { grid-template-columns: 1fr; }
  .form-image-row { align-items: flex-start; }
  .table-panel { padding: 10px 8px 8px; }
}
</style>
