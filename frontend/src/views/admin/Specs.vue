<template>
  <div class="page admin-specs">
    <div class="page-header">
      <div>
        <div class="eyebrow">CUP OPTIONS</div>
        <h1 class="page-title">规格管理</h1>
        <p class="page-subtitle">杯型、温度、糖度的选项与加价都在这里维护，顾客点单时会实时计算价格。</p>
      </div>
    </div>

    <div class="info-strip panel">
      <span class="info-icon"><el-icon><SetUp /></el-icon></span>
      <div><strong>规格组是固定的三组，选项内容可以灵活调整</strong><p>顾客每次下单都必须为每组选择一个选项；停用的选项不会出现在点单弹窗中。</p></div>
    </div>

    <div v-if="loading && groups.length === 0" class="panel specs-skeleton">
      <div class="skeleton" style="height: 42px; width: 340px; margin-bottom: 20px"></div>
      <div v-for="n in 4" :key="n" class="skeleton" style="height: 45px; border-radius: 10px; margin-bottom: 8px"></div>
    </div>

    <div v-else-if="groups.length === 0" class="panel empty-box">
      <div class="empty-icon"><el-icon><SetUp /></el-icon></div>
      <p class="empty-title">还没有规格组</p>
      <p class="empty-desc">请确认数据库已初始化规格组数据。</p>
    </div>

    <template v-else>
      <div class="group-tabs" role="tablist">
        <button v-for="(g, index) in groups" :key="g.group.id" type="button" role="tab" class="group-tab" :class="{ active: activeGroup === g.group.id }" :aria-selected="activeGroup === g.group.id" @click="selectGroup(g.group.id)">
          <span class="tab-index num">0{{ index + 1 }}</span>
          <span class="tab-text"><strong>{{ g.group.name }}</strong><small>{{ g.options.length }} 个选项</small></span>
          <span class="tab-count num">{{ g.options.length }}</span>
        </button>
      </div>

      <section v-if="currentGroup" class="panel specs-panel">
        <div class="panel-header">
          <div>
            <h3 class="panel-title">{{ currentGroup.group.name }} · 选项列表</h3>
            <span class="panel-desc">加价会在商品基础价上叠加，目前共 {{ enabledCount }} 个启用选项</span>
          </div>
          <el-button type="primary" round @click="openCreate"><el-icon style="margin-right: 4px"><Plus /></el-icon>新增选项</el-button>
        </div>

        <div v-if="!currentGroup.options || currentGroup.options.length === 0" class="empty-box mini-empty">
          <div class="empty-icon"><el-icon><PriceTag /></el-icon></div>
          <p class="empty-title">这组规格还没有选项</p>
          <p class="empty-desc">添加至少一个启用选项，顾客才能选择这组规格下单。</p>
          <el-button type="primary" round @click="openCreate">新增选项</el-button>
        </div>
        <el-table v-else :data="currentGroup.options" row-key="id" class="coffee-table">
          <el-table-column label="选项名称" min-width="180">
            <template #default="{ row }">
              <div class="option-name"><span class="option-radio" :class="{ active: row.status === 1 }"></span><strong>{{ row.name }}</strong></div>
            </template>
          </el-table-column>
          <el-table-column label="额外加价" width="140">
            <template #default="{ row }"><span class="extra num" :class="{ zero: Number(row.extraPrice) === 0 }">{{ Number(row.extraPrice) > 0 ? '+¥' + formatMoney(row.extraPrice) : '不加价' }}</span></template>
          </el-table-column>
          <el-table-column label="排序值" width="100" align="center"><template #default="{ row }"><span class="num muted-num">{{ row.sort }}</span></template></el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }"><span class="chip" :class="row.status === 1 ? 'chip-success' : 'chip-muted'">{{ row.status === 1 ? '启用' : '停用' }}</span></template>
          </el-table-column>
          <el-table-column label="操作" width="150" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <p class="foot-tip"><el-icon><InfoFilled /></el-icon>删除已被历史订单使用的选项不会影响历史订单快照；正在购物车中使用该规格的顾客会被提示重新选择。</p>
      </section>
    </template>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑规格选项' : '新增规格选项'" width="450px" align-center destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="所属规格组">
          <el-input :model-value="currentGroup ? currentGroup.group.name : ''" disabled />
        </el-form-item>
        <el-form-item label="选项名称" prop="name">
          <el-input v-model="form.name" maxlength="20" show-word-limit placeholder="例如：大杯、热、五分糖" />
        </el-form-item>
        <div class="dialog-grid">
          <el-form-item label="额外加价（元）" prop="extraPrice">
            <el-input-number v-model="form.extraPrice" :min="0" :max="9999" :precision="2" :step="1" controls-position="right" style="width: 100%" />
          </el-form-item>
          <el-form-item label="排序值" prop="sort">
            <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
          </el-form-item>
        </div>
        <el-form-item label="状态">
          <div class="switch-row"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /><span>{{ form.status === 1 ? '启用，顾客可选择' : '停用，不在前台展示' }}</span></div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button round @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" round :loading="saving" @click="submit">{{ form.id ? '保存修改' : '创建选项' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, SetUp, PriceTag, InfoFilled } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { formatMoney } from '@/utils/helpers'

const groups = ref([])
const activeGroup = ref(null)
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = reactive({ id: null, groupId: null, name: '', extraPrice: 0, sort: 1, status: 1 })

const currentGroup = computed(() => groups.value.find(g => g.group.id === activeGroup.value) || null)
const enabledCount = computed(() => (currentGroup.value?.options || []).filter(o => o.status === 1).length)

const rules = {
  name: [{ required: true, message: '请输入选项名称', trigger: 'blur' }, { max: 20, message: '名称最多 20 个字符', trigger: 'blur' }],
  extraPrice: [{ required: true, message: '请输入加价金额', trigger: 'change' }, { validator: (rule, value, callback) => { if (Number(value) < 0) callback(new Error('加价金额不能小于 0')); else callback() }, trigger: 'change' }],
  sort: [{ required: true, message: '请输入排序值', trigger: 'change' }]
}

async function loadData() {
  loading.value = true
  try {
    const previous = activeGroup.value
    const data = (await request.get('/specs/groups')) || []
    groups.value = data
    if (!data.some(g => g.group.id === previous)) activeGroup.value = data[0]?.group.id ?? null
  } finally {
    loading.value = false
  }
}

function selectGroup(id) { activeGroup.value = id }

function openCreate() {
  if (!currentGroup.value) return
  const opts = currentGroup.value.options || []
  Object.assign(form, {
    id: null, groupId: currentGroup.value.group.id, name: '', extraPrice: 0,
    sort: opts.length ? Math.max(...opts.map(o => Number(o.sort) || 0)) + 1 : 1, status: 1
  })
  dialogVisible.value = true
}
function openEdit(row) {
  Object.assign(form, { id: row.id, groupId: row.groupId, name: row.name, extraPrice: Number(row.extraPrice) || 0, sort: row.sort, status: row.status })
  dialogVisible.value = true
}

async function submit() {
  if (saving.value) return
  try { await formRef.value.validate() } catch (e) { return }
  saving.value = true
  try {
    await request.post('/specs/options/save', {
      id: form.id || undefined, groupId: form.groupId, name: form.name.trim(),
      extraPrice: form.extraPrice, sort: form.sort, status: form.status
    })
    ElMessage.success(form.id ? '规格选项已更新' : '规格选项已创建')
    dialogVisible.value = false
    await loadData()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定要删除选项「${row.name}」吗？`, '删除规格选项', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
    })
  } catch (e) { return }
  await request.delete(`/specs/options/${row.id}`)
  ElMessage.success('规格选项已删除')
  await loadData()
}

onMounted(loadData)
</script>

<style scoped>
.admin-specs { max-width: 1120px; }
.info-strip { display: flex; align-items: flex-start; gap: 11px; padding: 13px 16px; margin-bottom: 16px; background: linear-gradient(135deg, #fffaf2, #fcf2e4); border-color: #efe0ca; }
.info-icon { width: 34px; height: 34px; border-radius: 10px; background: var(--white); color: var(--caramel-600); display: grid; place-items: center; flex-shrink: 0; font-size: 17px; }
.info-strip strong { font-size: 12.5px; color: var(--coffee-800); font-weight: 600; }
.info-strip p { margin: 2px 0 0; font-size: 11.5px; color: var(--muted); line-height: 1.55; }
.specs-skeleton { padding: 24px; }
.group-tabs { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.group-tab { display: flex; align-items: center; gap: 10px; padding: 11px 15px; border-radius: 15px; border: 1px solid var(--line-soft); background: rgba(255, 255, 255, 0.6); cursor: pointer; font-family: inherit; color: var(--ink-soft); transition: all 0.18s; min-width: 155px; text-align: left; }
.group-tab:hover { background: var(--white); border-color: var(--line); }
.group-tab.active { background: var(--coffee-800); color: #fff4e5; border-color: var(--coffee-800); box-shadow: var(--shadow-md); }
.tab-index { font-size: 10px; letter-spacing: 1px; opacity: 0.55; align-self: flex-start; margin-top: 2px; }
.tab-text { display: flex; flex-direction: column; line-height: 1.35; flex: 1; }
.tab-text strong { font-size: 13.5px; font-weight: 600; }
.tab-text small { font-size: 10px; opacity: 0.62; }
.tab-count { min-width: 24px; height: 24px; border-radius: 8px; display: grid; place-items: center; background: rgba(0, 0, 0, 0.06); font-size: 11px; }
.group-tab.active .tab-count { background: rgba(255, 255, 255, 0.16); color: var(--gold-100); }
.specs-panel { padding: 20px 21px 16px; }
.mini-empty { padding: 38px 10px 28px; border: none; background: transparent; }
.option-name { display: flex; align-items: center; gap: 8px; }
.option-name strong { font-size: 13px; font-weight: 600; color: var(--coffee-900); }
.option-radio { width: 13px; height: 13px; border-radius: 50%; border: 1.5px solid var(--line); flex-shrink: 0; }
.option-radio.active { border: 4px solid var(--caramel-500); }
.extra { color: var(--caramel-600); font-weight: 600; font-size: 12.5px; }
.extra.zero { color: var(--muted-light); font-weight: 400; }
.muted-num { color: var(--muted); }
.chip-muted { background: #efebe7; color: #8b8178; }
.foot-tip { display: flex; gap: 5px; align-items: flex-start; margin: 13px 0 0; font-size: 10.5px; color: var(--muted-light); line-height: 1.6; }
.foot-tip .el-icon { margin-top: 2px; flex-shrink: 0; }
.dialog-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.switch-row { display: flex; align-items: center; gap: 8px; font-size: 12px; color: var(--muted); }
@media (max-width: 560px) {
  .specs-panel { padding: 15px 10px 10px; }
  .group-tab { min-width: 0; flex: 1; padding: 9px 10px; }
  .tab-index { display: none; }
  .dialog-grid { grid-template-columns: 1fr; gap: 0; }
}
</style>
