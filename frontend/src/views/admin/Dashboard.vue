<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getDashboardOverview, type DashboardOverview } from '../../api/dashboardApi'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { ScatterChart, HeatmapChart } from 'echarts/charts'
import {
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent,
  VisualMapComponent
} from 'echarts/components'
import VChart from 'vue-echarts'

use([
  CanvasRenderer,
  ScatterChart,
  HeatmapChart,
  TitleComponent,
  TooltipComponent,
  LegendComponent,
  GridComponent,
  VisualMapComponent
])

import request from '../../utils/request'

const timeRange = ref('MONTH')
const loading = ref(false)
const dashboardData = ref<DashboardOverview | null>(null)
const visibleFields = ref<string[]>([])

const isVisible = (key: string) => {
  return visibleFields.value.includes(key)
}

// 散点图配置
const scatterOption = ref<any>({})
// 热力图配置
const heatmapOption = ref<any>({})

onMounted(async () => {
  fetchData()
  try {
    const fields: any = await request.get('/system/fields/DASHBOARD')
    visibleFields.value = fields
  } catch (e) {
    visibleFields.value = ['total_investment']
  }
})

const fetchData = async () => {
  loading.value = true
  try {
    dashboardData.value = await getDashboardOverview(timeRange.value)
    renderCharts(dashboardData.value)
  } finally {
    loading.value = false
  }
}

const handleExport = () => {
  // 浏览器直接下载 Excel 文件
  window.open(`/api/v1/dashboard/export?timeRange=${timeRange.value}`, '_blank')
}

const renderCharts = (data: DashboardOverview) => {
  // 1. 组装四象限气泡图数据
  // X轴=工时, Y轴=并行项目数, 气泡大小可映射为工时
  const scatterSeriesData = data.scatterPoints.map(p => {
    return [p.totalHours, p.parallelProjectCount, p.projectName]
  })

  scatterOption.value = {
    title: { text: '商机投入四象限分析', left: 'center' },
    tooltip: {
      formatter: function (param: any) {
        return `${param.data[2]}<br/>工时: ${param.data[0]}h<br/>并行项目: ${param.data[1]} 个`
      }
    },
    xAxis: { name: '总工时(h)', type: 'value', splitLine: { show: false } },
    yAxis: { name: '并行打单资源(个)', type: 'value', splitLine: { show: false } },
    series: [
      {
        type: 'scatter',
        symbolSize: function (data: any) {
          // 气泡大小随工时放大，但控制在合理范围
          return Math.min(Math.max(data[0] / 5, 10), 50)
        },
        data: scatterSeriesData,
        itemStyle: { color: '#409EFF', opacity: 0.8 }
      }
    ]
  }

  // 2. 组装团队热力格表数据
  // ECharts Heatmap 需要: xAxis (时间), yAxis (人员), data: [[xIndex, yIndex, value], ...]
  const uniqueCycles = Array.from(new Set(data.heatmapData.map(h => h.cycleInfo))).sort()
  const uniqueEmps = Array.from(new Set(data.heatmapData.map(h => h.employeeName))).sort()
  
  const heatmapSeriesData = data.heatmapData.map(h => {
    const xIndex = uniqueCycles.indexOf(h.cycleInfo)
    const yIndex = uniqueEmps.indexOf(h.employeeName)
    return [xIndex, yIndex, h.workHours] // 修复：必须传入数值而非 BigDecimal 字符串
  })

  heatmapOption.value = {
    title: { text: '团队效能红绿灯热力阵列', left: 'center' },
    tooltip: { position: 'top' },
    grid: { height: '50%', top: '20%' },
    xAxis: { type: 'category', data: uniqueCycles, splitArea: { show: true } },
    yAxis: { type: 'category', data: uniqueEmps, splitArea: { show: true } },
    visualMap: {
      min: 0,
      max: 60, // 假设单周>60为深红爆肝
      calculable: true,
      orient: 'horizontal',
      left: 'center',
      bottom: '5%',
      inRange: {
        color: ['#ebedf0', '#9be9a8', '#40c463', '#30a14e', '#216e39'] // GitHub Style
      }
    },
    series: [
      {
        name: '周工时',
        type: 'heatmap',
        data: heatmapSeriesData,
        label: { show: true },
        emphasis: {
          itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0, 0, 0, 0.5)' }
        }
      }
    ]
  }
}

const getStageTag = (stage: string) => {
  if (!stage) return 'info'
  const s = stage.toLowerCase()
  if (s.includes('招标') || s.includes('投标')) return 'warning'
  if (s.includes('签约') || s.includes('合同') || s.includes('成交')) return 'success'
  if (s.includes('交付') || s.includes('验收') || s.includes('实施')) return 'primary'
  if (s.includes('丢单') || s.includes('关闭') || s.includes('战败')) return 'danger'
  return 'info'
}
</script>

<template>
  <div class="dashboard-container">
    <div class="header-actions">
      <el-radio-group v-model="timeRange" @change="fetchData">
        <el-radio-button value="WEEK">本周</el-radio-button>
        <el-radio-button value="MONTH">本月</el-radio-button>
        <el-radio-button value="QUARTER">本季度</el-radio-button>
      </el-radio-group>
      
      <el-button type="success" plain @click="handleExport">
        导出当前明细台账 (Excel)
      </el-button>
    </div>

    <!-- KPI 卡片区 -->
    <el-row :gutter="20" class="kpi-row" v-if="dashboardData">
      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-title">周期内活跃人数</div>
          <div class="kpi-value">{{ dashboardData.kpis.activeUsers }} <span class="unit">人</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-title">覆盖商机数目</div>
          <div class="kpi-value">{{ dashboardData.kpis.activeProjects }} <span class="unit">个</span></div>
        </el-card>
      </el-col>
      <el-col :span="6" v-if="isVisible('total_investment')">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-title">总计消耗工时</div>
          <div class="kpi-value">{{ dashboardData.kpis.totalHours }} <span class="unit">h</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="kpi-card">
          <div class="kpi-title">报告提交率</div>
          <div class="kpi-value" :class="dashboardData.kpis.isGrown ? 'up' : 'down'">
            {{ (dashboardData.kpis.submitRate * 100).toFixed(1) }}%
            <span class="trend">{{ dashboardData.kpis.isGrown ? '↑' : '↓' }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区 -->
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card shadow="never">
          <v-chart class="chart-box" :option="scatterOption" autoresize />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <v-chart class="chart-box" :option="heatmapOption" autoresize />
        </el-card>
      </el-col>
    </el-row>

    <!-- 商机统计详情表 -->
    <el-row style="margin-top: 20px;">
      <el-col :span="24">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span class="title">🏆 商机投入明细看板</span>
              <el-tag type="info">按商机/阶段多维穿透</el-tag>
            </div>
          </template>
          
          <el-table :data="dashboardData?.opportunityStats" stripe style="width: 100%" v-loading="loading">
            <el-table-column prop="opportunityCode" label="商机编号" width="150" />
            <el-table-column prop="projectName" label="项目名称" min-width="200" show-overflow-tooltip />
            <el-table-column prop="stage" label="当前阶段" width="120">
              <template #default="scope">
                <el-tag :type="getStageTag(scope.row.stage)">{{ scope.row.stage }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="totalHours" label="总计工时(h)" width="120" sortable>
              <template #default="scope">
                <span class="hour-text">{{ scope.row.totalHours }}h</span>
              </template>
            </el-table-column>
            <el-table-column label="参与人员" min-width="250">
              <template #default="scope">
                <el-tag
                  v-for="name in scope.row.employeeNames"
                  :key="name"
                  size="small"
                  class="user-tag"
                >
                  {{ name }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.dashboard-container { max-width: 1400px; margin: 0 auto; }
.header-actions { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.kpi-row { margin-bottom: 20px; }
.kpi-card { text-align: center; padding: 10px 0; }
.kpi-title { color: #909399; font-size: 14px; margin-bottom: 10px; }
.kpi-value { font-size: 32px; font-weight: bold; color: #303133; }
.kpi-value .unit { font-size: 16px; font-weight: normal; color: #606266; }
.kpi-value.up { color: #67c23a; }
.kpi-value.down { color: #f56c6c; }
.trend { font-size: 20px; margin-left: 5px; }
.chart-box { height: 400px; width: 100%; }
.card-header { display: flex; justify-content: space-between; align-items: center; }
.card-header .title { font-size: 18px; font-weight: bold; }
.hour-text { font-weight: bold; color: #409EFF; }
.user-tag { margin-right: 5px; margin-bottom: 5px; }
</style>
