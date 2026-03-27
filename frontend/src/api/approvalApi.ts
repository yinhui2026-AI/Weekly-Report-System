import request from '../utils/request'

export function approveReports(reportIds: string[]) {
  return request({
    url: '/approvals/approve',
    method: 'post',
    data: { reportIds }
  })
}

export function rejectReport(reportId: string, reason: string) {
  return request({
    url: '/approvals/reject',
    method: 'post',
    data: { reportId, reason }
  })
}

// 模拟获取待办列表接口（原设计未具体展开，但在 Sprint 3 UI 需要用到）
export interface PendingReport {
  reportId: string
  employeeName: string
  cycleInfo: string
  totalHours: number
  submitTime: string
}

export function getPendingReports() {
  return request({
    url: '/approvals/pending',
    method: 'get'
  }) as Promise<PendingReport[]>
}
