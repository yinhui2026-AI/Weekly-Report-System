<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  checkOpportunity, getActiveProjects, type ActiveProject
} from '../../api/projectApi'
import { submitReport, getDraft, type ReportItem } from '../../api/reportApi'
import { useDraftStore } from '../../stores/draftStore'
import { storeToRefs } from 'pinia'

import request from '../../utils/request'

const visibleFields = ref<string[]>([])

const isVisible = (key: string) => {
  return visibleFields.value.includes(key)
}

// ======= 核心状态 =======
const draftStore = useDraftStore()
const { items } = storeToRefs(draftStore)
const cycleInfo = ref('2026-W12') // 当前填报周期，通常由后端接口动态返回。此处 Mock
const activeProjects = ref<ActiveProject[]>([])

// 模式检测
const isCrmMode = ref(false)
const loading = ref(false)
onMounted(async () => {
  // 0. 加载页面动态配置
  try {
    const fields: any = await request.get('/system/fields/REPORT_FILL')
    visibleFields.value = fields
  } catch (e) {
    // 默认全开兜底
    visibleFields.value = ['project_name', 'work_type', 'work_hours', 'this_week_progress', 'next_plan']
  }

  // 1. 获取左侧续报列表
  try {
    activeProjects.value = await getActiveProjects()
  } catch (e) {
    console.error('拉取活跃商机失败', e)
  }

  // 2. 检查本地未提交草稿
  const hasLocal = draftStore.loadFromLocal(cycleInfo.value)
  if (hasLocal) {
    ElMessageBox.confirm('检测到您有尚未提交的本地修改，是否恢复？', '草稿恢复', {
      confirmButtonText: '恢复',
      cancelButtonText: '丢弃并拉取云端草稿'
    }).then(() => {
      ElMessage.success('已恢复本地草稿')
    }).catch(() => {
      draftStore.clearLocalDraft()
      loadServerDraft()
    })
  } else {
    loadServerDraft() // 没本地，直接拉云端
  }
})

const loadServerDraft = async () => {
  try {
    const draft = await getDraft(cycleInfo.value)
    if (draft && draft.items && draft.items.length > 0) {
      items.value = draft.items
    } else {
      // 若云端也没有，给个空模板
      addNewItem()
    }
  } catch (e) {
    addNewItem()
  }
}

// ======= 表单操作 =======
const addNewItem = () => {
  items.value.push({
    opportunityCode: '',
    projectName: '',
    workType: 'OPPORTUNITY',
    workHours: 0,
    progressDetail: '',
    nextPlan: ''
  })
}

const removeItem = (index: number) => {
  items.value.splice(index, 1)
  if (items.value.length === 0) addNewItem()
}

// 商机失焦校验（双轨黑盒）
const handleCodeBlur = async (row: ReportItem) => {
  // 校验正则：必须是大写字母、数字、短横线下划线
  if (!row.opportunityCode) return
  if (!/^[A-Z0-9_-]+$/.test(row.opportunityCode)) {
    ElMessage.error('商机编号格式非法！仅限大写字母、数字及下划线短横杠')
    row.opportunityCode = ''
    return
  }

  if (row.opportunityCode === 'NONE') return // 选了无商机

  try {
    const res = await checkOpportunity(row.opportunityCode)
    if (res.isValid) {
      isCrmMode.value = (res.source === 'CRM')
      row.projectName = res.projectName || ''
      
      // 如果不是手工模式而是只读，我们这里可以利用额外的 flag 控制输入框 disabled，
      // 为简化 demo，此处若 res.readonly=true 则在模板端限制修改 (通过判断 source)
    }
  } catch (e) {
    // 接口已通过拦截器报错
  }
}

// 勾选/反选档位③ "暂无商机编号"
const handleNoBiddingChange = (val: boolean, row: ReportItem) => {
  if (val) {
    row.opportunityCode = 'NONE'
    row.projectName = '内部分摊无具体商机'
  } else {
    row.opportunityCode = ''
    row.projectName = ''
  }
}

// 续报填入
const handleAppendActive = (proj: ActiveProject) => {
  items.value.push({
    opportunityCode: proj.opportunityCode,
    projectName: proj.projectName,
    workType: 'OPPORTUNITY',
    workHours: 0,
    progressDetail: '',
    nextPlan: proj.lastNextPlan // 自动将上周期的 nextPlan 填入本周的下阶段计划作为连续性参考！
  })
}

// ======= 提交处理 =======
const handleSubmit = async (action: 'DRAFT' | 'SUBMIT') => {
  // 提交前的阻断式防呆校验 (前端先防一层，减少无效提交)
  if (action === 'SUBMIT') {
    let total = 0
    for (let i = 0; i < items.value.length; i++) {
        const _it = items.value[i]
        total += _it.workHours || 0
        if (_it.progressDetail.length < 15) {
            ElMessage.warning(`第 ${i+1} 项记录的本周进展少于15个字符！`)
            return
        }
    }
    if (total > 168) {
        ElMessage.error(`总工时 (${total}h) 超过 168h，请检查填写！`)
        return
    }
  }

  loading.value = true
  try {
    await submitReport({
      action,
      cycleInfo: cycleInfo.value,
      items: items.value
    })
    ElMessage.success(action === 'SUBMIT' ? '提交审核成功！' : '草稿保存成功！')
    if (action === 'SUBMIT') {
      draftStore.clearLocalDraft() // 提交通行后清空防丢缓存
    }
  } catch (e) {
    console.error('保存失败', e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="report-container">
    <div class="report-header">
      <h2>填写周报 ({{ cycleInfo }})</h2>
      <el-tag :type="isCrmMode ? 'success' : 'warning'" size="large">
        {{ isCrmMode ? '🔗 CRM 联通中' : '✋ 手工独立模式' }}
      </el-tag>
    </div>

    <!-- 主布局：左侧活跃区，右侧填报区 -->
    <div class="layout-flex">
      <div class="left-pane">
        <h3>🚀 我的活跃商机 (续报)</h3>
        <el-card v-for="proj in activeProjects" :key="proj.opportunityCode" class="proj-card" shadow="hover">
          <div class="proj-title">{{ proj.projectName }} 
            <span class="code">#{{ proj.opportunityCode }}</span>
          </div>
          <div class="proj-customer">{{ proj.customerName }}</div>
          <el-button type="primary" size="small" plain @click="handleAppendActive(proj)" style="margin-top: 10px;">
            一键续填
          </el-button>
        </el-card>
        <div v-if="activeProjects.length===0" class="empty-tip">暂无活跃项目</div>
      </div>

      <div class="right-pane">
        <el-card shadow="never">
          <div v-for="(item, index) in items" :key="index" class="form-row card-item">
            <div class="row-header">
              <h4>记录项 #{{ index + 1 }}</h4>
              <el-button type="danger" link @click="removeItem(index)">删除</el-button>
            </div>

            <!-- 核心三要素区块 -->
            <el-row :gutter="20">
              <el-col :span="8">
                <!-- 档位③复选框 -->
                <el-checkbox style="margin-bottom: 5px;" 
                  :model-value="item.opportunityCode === 'NONE'" 
                  @change="handleNoBiddingChange($event as boolean, item)">
                  无可挂靠的商机编号
                </el-checkbox>
                <el-input v-model="item.opportunityCode" placeholder="输入商机编号 (如 PROJ_01)" 
                  @blur="handleCodeBlur(item)" :disabled="item.opportunityCode === 'NONE'" clearable>
                  <template #prepend>商机号</template>
                </el-input>
              </el-col>
              <el-col :span="10" v-if="isVisible('project_name')">
                <el-input v-model="item.projectName" placeholder="项目名称" 
                  :disabled="isCrmMode || item.opportunityCode === 'NONE'" style="margin-top: 27px;">
                  <template #prepend>项目名</template>
                </el-input>
              </el-col>
              <el-col :span="6" v-if="isVisible('work_type')">
                <!-- 工作类型 / 项目阶段 -->
                <el-select v-model="item.workType" style="margin-top: 27px; width: 100%;">
                  <el-option label="商机阶段" value="OPPORTUNITY" />
                  <el-option label="PoC阶段" value="POC" />
                  <el-option label="产品设计" value="DESIGN" />
                  <el-option label="产品编码" value="CODING" />
                  <el-option label="产品测试" value="TESTING" />
                  <el-option label="商务合同" value="CONTRACT" />
                  <el-option label="项目交付" value="DELIVERY" />
                  <el-option label="结束" value="END" />
                </el-select>
              </el-col>
            </el-row>

            <el-row :gutter="20" style="margin-top: 15px;" v-if="isVisible('this_week_progress')">
              <el-col :span="24">
                <el-input type="textarea" :rows="3" v-model="item.progressDetail" placeholder="本周核心进展 (描述不少于15个字符)"></el-input>
              </el-col>
            </el-row>
            <el-row :gutter="20" style="margin-top: 15px;">
              <el-col :span="20" v-if="isVisible('next_plan')">
                <el-input type="textarea" :rows="2" v-model="item.nextPlan" placeholder="下阶段计划"></el-input>
              </el-col>
              <el-col :span="4" v-if="isVisible('work_hours')">
                <el-input-number v-model="item.workHours" :min="0.5" :step="0.5" style="width: 100%;"></el-input-number>
                <div class="col-tip">耗用工时 (h)</div>
              </el-col>
            </el-row>
          </div>

          <el-button type="dashed" style="width: 100%; margin-top: 20px" @click="addNewItem">
            + 增加一条工作记录
          </el-button>

          <div class="actions">
            <!-- 提交防抖 -->
            <el-button @click="handleSubmit('DRAFT')" :loading="loading" size="large">保存云端草稿</el-button>
            <el-button type="primary" @click="handleSubmit('SUBMIT')" :loading="loading" size="large">正式提交报备</el-button>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<style scoped>
.report-container { max-width: 1200px; margin: 0 auto; padding: 20px; }
.report-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.layout-flex { display: flex; gap: 20px; align-items: flex-start; }
.left-pane { width: 280px; flex-shrink: 0; }
.right-pane { flex: 1; min-width: 0; }
.proj-card { margin-bottom: 15px; }
.proj-card .code { color: #909399; font-size: 12px; margin-left: 5px; }
.proj-card .proj-customer { font-size: 13px; color: #606266; margin-top: 5px; }
.empty-tip { color: #909399; text-align: center; font-size: 14px; padding: 20px 0; }
.card-item { border: 1px solid #ebeef5; border-radius: 4px; padding: 20px; margin-bottom: 20px; background-color: #fafafa; }
.row-header { display: flex; justify-content: space-between; border-bottom: 1px solid #ebeef5; padding-bottom: 10px; margin-bottom: 15px; }
.row-header h4 { margin: 0; color: #409eff; }
.col-tip { text-align: center; color: #909399; font-size: 12px; margin-top: 5px; }
.actions { margin-top: 30px; text-align: right; }
</style>
