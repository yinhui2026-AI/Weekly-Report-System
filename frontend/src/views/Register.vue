<template>
  <div class="register-container">
    <el-card class="register-card">
      <template #header>
        <div class="card-header">
          <h2>新用户注册</h2>
        </div>
      </template>
      <el-form :model="registerForm" label-width="80px">
        <el-form-item label="姓名">
          <el-input v-model="registerForm.username" placeholder="请输入汉字姓名" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="registerForm.email" placeholder="请输入个人邮箱" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="registerForm.password" type="password" placeholder="建议包含字母和数字" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="success" @click="handleRegister" :loading="loading" style="width: 100%">提交注册</el-button>
        </el-form-item>
        <div class="footer">
          <span>已有账号？</span>
          <el-link type="primary" @click="$router.push('/login')">去登录</el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import request from '../utils/request'
import { ElMessage } from 'element-plus'

const router = useRouter()
const loading = ref(false)

const registerForm = reactive({
  username: '',
  email: '',
  password: ''
})

const handleRegister = async () => {
  if (!registerForm.username || !registerForm.password) {
    return ElMessage.warning('姓名和密码为必填项')
  }
  loading.value = true
  try {
    await request.post('/auth/register', registerForm)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-container {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #f0f2f5;
}
.register-card {
  width: 400px;
}
.card-header {
  text-align: center;
}
.footer {
  text-align: right;
  font-size: 14px;
}
</style>
