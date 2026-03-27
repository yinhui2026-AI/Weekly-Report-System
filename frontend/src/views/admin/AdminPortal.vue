<template>
  <div class="admin-portal">
    <el-tabs type="border-card">
      <el-tab-pane label="用户权限管理">
        <el-table :data="users" style="width: 100%">
          <el-table-column prop="username" label="姓名" width="180" />
          <el-table-column prop="email" label="邮箱" width="220" />
          <el-table-column label="角色身份">
            <template #default="scope">
              <el-select v-model="scope.row.roleType" @change="handleRoleChange(scope.row)">
                <el-option label="员工" value="EMPLOYEE" />
                <el-option label="领导" value="LEADER" />
                <el-option label="管理员" value="ADMIN" />
              </el-select>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="页面输入框配置">
        <el-alert title="管理员可以在此控制不同页面输入框的显隐" type="info" show-icon :closable="false" style="margin-bottom: 20px" />
        <el-table :data="fieldConfigs" style="width: 100%">
          <el-table-column prop="pagePath" label="所属页面" width="150">
            <template #default="scope">
              <el-tag>{{ getPageName(scope.row.pagePath) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="fieldLabel" label="字段名称" width="180" />
          <el-table-column label="当前状态">
            <template #default="scope">
              <el-switch
                v-model="scope.row.isVisible"
                :active-value="1"
                :inactive-value="0"
                active-text="显示"
                inactive-text="隐藏"
                @change="handleVisibleChange(scope.row)"
              />
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import request from '../../utils/request'
import { ElMessage } from 'element-plus'

const users = ref([])
const fieldConfigs = ref([])

const fetchUsers = async () => {
  const data: any = await request.get('/admin/users')
  users.value = data
}

const fetchFieldConfigs = async () => {
  const data: any = await request.get('/admin/fields')
  fieldConfigs.value = data
}

const handleRoleChange = async (user: any) => {
  await request.put(`/admin/users/${user.id}/role`, { roleType: user.roleType })
  ElMessage.success(`${user.username} 的权限已更新为 ${user.roleType}`)
}

const handleVisibleChange = async (config: any) => {
  await request.put(`/admin/fields/${config.id}`, { isVisible: config.isVisible })
  ElMessage.success(`配置已保存`)
}

const getPageName = (path: string) => {
  const map: any = {
    'REPORT_FILL': '填报页',
    'REPORT_APPROVE': '审批页',
    'DASHBOARD': '看板页'
  }
  return map[path] || path
}

onMounted(() => {
  fetchUsers()
  fetchFieldConfigs()
})
</script>

<style scoped>
.admin-portal {
  padding: 20px;
}
</style>
