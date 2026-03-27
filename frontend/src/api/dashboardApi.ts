import request from '../utils/request'

export interface KpiCards {
  activeUsers: number
  activeProjects: number
  totalHours: number
  submitRate: number
  isGrown: boolean
}

export interface ScatterData {
  opportunityCode: string
  projectName: string
  totalHours: number
  parallelProjectCount: number
}

export interface OpportunityStat {
  opportunityCode: string
  projectName: string
  stage: string
  totalHours: number
  employeeNames: string[]
}

export interface DashboardOverview {
  kpis: KpiCards
  scatterPoints: ScatterData[]
  heatmapData: HeatmapData[]
  opportunityStats: OpportunityStat[]
}

export function getDashboardOverview(timeRange: string = 'MONTH') {
  return request({
    url: '/dashboard/overview',
    method: 'get',
    params: { timeRange }
  }) as Promise<DashboardOverview>
}
