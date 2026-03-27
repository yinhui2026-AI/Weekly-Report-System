import request from '../utils/request'

export interface ReportItem {
  itemId?: number | null
  opportunityCode: string
  projectName?: string
  workType: string
  workHours: number
  progressDetail: string
  nextPlan: string
}

export interface SubmitReportData {
  action: 'DRAFT' | 'SUBMIT'
  cycleInfo: string
  items: ReportItem[]
}

export interface DraftDetail {
  reportId: number
  status: number
  totalHours: number
  items: ReportItem[]
}

export function getDraft(cycleInfo: string) {
  return request({
    url: `/reports/${cycleInfo}`,
    method: 'get'
  }) as Promise<DraftDetail | null>
}

export function submitReport(data: SubmitReportData) {
  return request({
    url: '/reports/submit',
    method: 'post',
    data
  }) as Promise<number>
}
