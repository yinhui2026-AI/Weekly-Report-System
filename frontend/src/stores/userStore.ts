import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const username = ref(localStorage.getItem('username') || '')
  const roleType = ref(localStorage.getItem('roleType') || '')

  function setToken(newToken: string) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function setUserInfo(name: string, role: string) {
    username.value = name
    roleType.value = role
    localStorage.setItem('username', name)
    localStorage.setItem('roleType', role)
  }

  function logout() {
    token.value = ''
    username.value = ''
    roleType.value = ''
    localStorage.removeItem('token')
    localStorage.removeItem('username')
    localStorage.removeItem('roleType')
  }

  const isLoggedIn = () => !!token.value

  return { token, username, roleType, setToken, setUserInfo, logout, isLoggedIn }
})
