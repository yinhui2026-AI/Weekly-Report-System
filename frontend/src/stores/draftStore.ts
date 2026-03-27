import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import throttle from 'lodash.throttle'
import type { ReportItem } from '../api/reportApi'

export const useDraftStore = defineStore('draftStore', () => {
  const currentCycle = ref<string>('')
  const items = ref<ReportItem[]>([])
  
  // Storage key: Draft_Report_{empId}_{cycleInfo}
  const getStorageKey = () => {
    const empId = localStorage.getItem('token') || 'TEMP_E001'
    return `Draft_Report_${empId}_${currentCycle.value}`
  }

  // 节流写入 localstorage (停止修改 3 秒后保存)
  const saveToLocal = throttle(() => {
    if (!currentCycle.value || items.value.length === 0) return
    const key = getStorageKey()
    localStorage.setItem(key, JSON.stringify(items.value))
    console.log(`[LocalForage] 草稿已防丢保存至 ${key}`)
  }, 3000)

  // 深度监听表单数据变动
  watch(items, () => {
    saveToLocal()
  }, { deep: true })

  const loadFromLocal = (cycle: string) => {
    currentCycle.value = cycle
    const key = getStorageKey()
    const stored = localStorage.getItem(key)
    if (stored) {
      try {
        const parsed = JSON.parse(stored) as ReportItem[]
        if (parsed.length > 0) {
          items.value = parsed
          return true // 标识有本地缓存可恢复
        }
      } catch (e) {
        console.error('解析本地草稿失败', e)
        localStorage.removeItem(key)
      }
    }
    return false
  }

  const clearLocalDraft = () => {
    if (currentCycle.value) {
      localStorage.removeItem(getStorageKey())
      items.value = []
    }
  }

  return {
    currentCycle,
    items,
    loadFromLocal,
    clearLocalDraft,
    saveToLocal
  }
})
