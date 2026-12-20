<template>
  <div class="page admin-categories">
    <div class="page-header">
      <div>
        <div class="eyebrow">COLLECTIONS</div>
        <h1 class="page-title">分类管理</h1>
        <p class="page-subtitle">给咖啡和饮品分好类，顾客点单时能更快找到心仪的那一杯。</p>
      </div>
      <el-button type="primary" size="large" round @click="openCreate"><el-icon style="margin-right: 5px"><Plus /></el-icon>新增分类</el-button>
    </div>

    <div class="cat-layout">
      <section class="panel cat-panel">
        <div class="panel-header">
          <div><h3 class="panel-title">全部分类</h3><span class="panel-desc">共 {{ list.length }} 个分类 · 停用后该分类下的商品将不再对顾客展示</span></div>
        </div>
        <div v-if="loading && list.length === 0" class="cat-skeleton">
          <div v-for="n in 3" :key="n" class="skeleton" style="height: 62px; border-radius: 13px; margin-top: 10px"></div>
        </div>
        <div v-else-if="list.length === 0" class="empty-box">
          <div class="empty-icon"><el-icon><Menu /></el-icon></div>
          <p class="empty-title">还没有分类</p>
          <p class="empty-desc">先创建一个分类，再为它添加商品吧。</p>
          <el-button type="primary" round @click="openCreate">新增分类</el-button>
        </div>
        <div v-else class="cat-list">
          <div v-for="row in list" :key="row.id" class="cat-row" :class="{ off: row.status !== 1 }">
            <span class="cat-mark">{{ row.name.slice(0, 1) }}</span>
            <div class="cat-name">
              <strong>{{ row.name }}</strong>
              <span>排序值 {{ row.sort }} · 编号 #{{ row.id }}</span>
            </div>
            <div class="cat-state">
              <el-switch :model-value="row.status === 1" :loading="busyId === row.id" @change="(val) => toggleStatus(row, val)" />
              <span :class="row.status === 1 ? 'on' : 'off-text'">{{ row.status === 1 ? '启用中' : '已停用' }}</span>
            </div>
            <div class="cat-actions">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </div>
        </div>
      </section>

      <aside class="side-note">
        <section class="panel note-card">
          <span class="note-icon"><el-icon><Opportunity /></el-icon></span>
          <h3>分类使用小贴士</h3>
          <ul>
            <li><b>停用分类</b>：分类本身仍保留在后台，但该分类下所有商品都会暂时从顾客菜单隐藏。</li>
            <li><b>删除限制</b>：下面仍有商品时无法删除分类，请先将商品移走。</li>
            <li><b>排序值</b>：数字越小，在顾客菜单中越靠前。</li>
          </ul>
        </section>
      </aside>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分类' : '新增分类'" width="440px" align-center destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" maxlength="20" show-word-limit placeholder="例如：经典咖啡" />
        </el-form-item>
        <div class="dialog-grid">
          <el-form-item label="排序值" prop="sort">
            <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="启用状态">
            <div class="switch-row"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /><span>{{ form.status === 1 ? '启用' : '停用' }}</span></div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button round @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" round :loading="saving" @click="submit">{{ form.id ? '保存修改' : '创建分类' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Menu, Opportunity } from '@element-plus/icons-vue'
import request from '@/utils/request'

const list = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const busyId = ref(null)
const formRef = ref(null)

const form = reactive({ id: null, name: '', sort: 0, status: 1 })
const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }, { max: 20, message: '分类名称最多 20 个字符', trigger: 'blur' }],
  sort: [{ required: true, message: '请输入排序值', trigger: 'change' }]
}

async function loadData() {
  loading.value = true
  try {
    list.value = (await request.get('/categories')) || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, name: '', sort: list.value.length ? Math.max(...list.value.map(i => Number(i.sort) || 0)) + 1 : 1, status: 1 })
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, { id: row.id, name: row.name, sort: row.sort, status: row.status })
  dialogVisible.value = true
}

async function submit() {
  if (saving.value) return
  try { await formRef.value.validate() } catch (e) { return }
  saving.value = true
  try {
    await request.post('/categories/save', { id: form.id || undefined, name: form.name.trim(), sort: form.sort, status: form.status })
    ElMessage.success(form.id ? '分类已更新' : '分类已创建')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, val) {
  const next = val ? 1 : 0
  if (next === 0) {
    try {
      await ElMessageBox.confirm(`停用「${row.name}」后，该分类下的商品将不再对顾客展示。`, '停用分类', {
        confirmButtonText: '停用', cancelButtonText: '取消', type: 'warning'
      })
    } catch (e) { return }
  }
  busyId.value = row.id
  try {
    await request.post('/categories/save', { id: row.id, name: row.name, sort: row.sort, status: next })
    row.status = next
    ElMessage.success(next === 1 ? '分类已启用' : '分类已停用')
  } finally {
    busyId.value = null
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定要删除分类「${row.name}」吗？分类下仍有商品时无法删除。`, '删除分类', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
    })
  } catch (e) { return }
  await request.delete(`/categories/${row.id}`)
  ElMessage.success('分类已删除')
  await loadData()
}

onMounted(loadData)
</script>

<style scoped>
.admin-categories { max-width: 1120px; }
.cat-layout { display: grid; grid-template-columns: minmax(0, 1fr) 285px; gap: 16px; align-items: start; }
.cat-panel { padding: 20px 21px 16px; }
.cat-list { margin-top: 12px; display: flex; flex-direction: column; }
.cat-row { display: flex; align-items: center; gap: 12px; padding: 12px 6px; border-bottom: 1px dashed var(--line-soft); transition: opacity 0.2s; }
.cat-row:last-child { border-bottom: none; }
.cat-row.off { opacity: 0.68; }
.cat-mark { width: 38px; height: 38px; border-radius: 12px; display: grid; place-items: center; background: linear-gradient(140deg, var(--gold-100), #efd9ba); color: var(--coffee-700); font-family: var(--font-display); font-size: 17px; flex-shrink: 0; }
.cat-name { display: flex; flex-direction: column; gap: 2px; flex: 1; min-width: 0; }
.cat-name strong { font-size: 13.5px; color: var(--coffee-900); font-weight: 600; }
.cat-name span { font-size: 10.5px; color: var(--muted-light); }
.cat-state { display: flex; align-items: center; gap: 7px; min-width: 92px; }
.cat-state span { font-size: 11px; }
.cat-state .on { color: var(--success); }
.cat-state .off-text { color: var(--muted); }
.cat-actions { display: flex; align-items: center; flex-shrink: 0; }
.cat-skeleton { padding: 4px 4px 8px; }
.side-note { position: sticky; top: 96px; }
.note-card { padding: 19px 18px; background: linear-gradient(160deg, #fffaf2, #f8eddc); border-color: #efe0ca; }
.note-icon { width: 36px; height: 36px; border-radius: 11px; display: grid; place-items: center; background: var(--white); color: var(--caramel-600); font-size: 18px; margin-bottom: 10px; }
.note-card h3 { margin: 0 0 9px; font-family: var(--font-display); font-size: 16px; font-weight: 500; color: var(--coffee-900); }
.note-card ul { margin: 0; padding-left: 16px; display: flex; flex-direction: column; gap: 9px; }
.note-card li { font-size: 11.5px; color: var(--muted); line-height: 1.68; }
.note-card b { color: var(--ink-soft); font-weight: 600; }
.dialog-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.switch-row { display: flex; align-items: center; gap: 8px; height: 34px; font-size: 12px; color: var(--muted); }
@media (max-width: 880px) {
  .cat-layout { grid-template-columns: 1fr; }
  .side-note { position: static; }
}
@media (max-width: 560px) {
  .cat-panel { padding: 15px 12px 9px; }
  .cat-row { flex-wrap: wrap; gap: 8px 10px; }
  .cat-state { margin-left: 50px; }
  .cat-actions { margin-left: auto; }
  .cat-state span { display: none; }
}
</style>
