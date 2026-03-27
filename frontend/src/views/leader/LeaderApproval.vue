<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { approveReports, rejectReport, getPendingReports, type PendingReport } from '../../api/approvalApi'
import request from '../../utils/request'

const tableData = ref<PendingReport[]>([])
const selectedRows = ref<PendingReport[]>([])
const loading = ref(false)
const visibleFields = ref<string[]>([])

const isVisible = (key: string) => {
  return visibleFields.value.includes(key)
}

// 驳回弹窗
const rejectDialogVisible = ref(false)
const rejectForm = ref({ reportId: '', reason: '' })

onMounted(async () => {
  fetchData()
  try {
    const fields: any = await request.get('/system/fields/REPORT_APPROVE')
    visibleFields.value = fields
  } catch (e) {
    visibleFields.value = ['reject_reason']
  }
})

const fetchData = async () => {
  loading.value = true
  try {
    tableData.value = await getPendingReports()
  } finally {
    loading.value = false
  }
}

const handleSelectionChange = (val: PendingReport[]) => {
  selectedRows.value = val
}

const handleBatchApprove = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少勾选一项周报！')
    return
  }
  const ids = selectedRows.value.map(r => r.reportId)
  
  try {
    await approveReports(ids)
    ElMessage.success(`成功批量通过 ${ids.length} 份周报`)
    // mock 移除数据
    tableData.value = tableData.value.filter(r => !ids.includes(r.reportId))
  } catch (e) {
    // handled
  }
}

const openRejectDialog = (row: PendingReport) => {
  rejectForm.value.reportId = row.reportId
  rejectForm.value.reason = ''
  rejectDialogVisible.value = true
}

const submitReject = async () => {
  if (!rejectForm.value.reason.trim()) {
    ElMessage.error('必须填写驳回原因')
    return
  }
  try {
    await rejectReport(rejectForm.value.reportId, rejectForm.value.reason)
    ElMessage.success('驳回成功，周报已退回草稿箱')
    rejectDialogVisible.value = false
    // mock 移除数据
    tableData.value = tableData.value.filter(r => r.reportId !== rejectForm.value.reportId)
  } catch (e) {
    // handled
  }
}
</script>

<template>
  <div class="approval-container">
    <div class="header">
      <h2>周报审批待办</h2>
      <el-button type="primary" size="large" @click="handleBatchApprove" :disabled="selectedRows.length === 0">
        一键批量通过 ({{ selectedRows.length }})
      </el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="tableData" v-loading="loading" style="width: 100%" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="cycleInfo" label="周报周期" width="120" />
        <el-table-column prop="employeeName" label="提交人" width="120" />
        <el-table-column prop="totalHours" label="总工时 (h)" width="100">
          <template #default="scope">
            <span :class="{'over-limit': scope.row.totalHours > 45}">
              {{ scope.row.totalHours }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="submitTime" label="提交时间" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <!-- 即使隐藏理由也可以驳回，但通常隐藏理由意味者流程变了。这里简单判定 v-if="isVisible('reject_reason')" -->
            <el-button v-if="isVisible('reject_reason')" link type="danger" size="small" @click="openRejectDialog(scope.row)">
              驳回重写
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 驳回弹窗 -->
    <el-dialog v-model="rejectDialogVisible" title="驳回周报" width="500px">
      <div style="margin-bottom: 10px;">请填写驳回原因 (必填)，系统将通过企微通知该员工。</div>
      <el-input v-model="rejectForm.reason" type="textarea" :rows="4" placeholder="例如：某项进展不够详细，或者工时异常..." />
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="rejectDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="submitReject">确认驳回</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.approval-container { max-width: 1200px; margin: 0 auto; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.over-limit { color: #f56c6c; font-weight: bold; }
</style>
