import request from '../utils/request'

export interface OpportunityCheckResult {
  isValid: boolean
  source: string // "CRM" 或 "LOCAL_DB"
  projectName: string
  customerName: string
  stage: string
  readonly: boolean
}

export interface ActiveProject {
  opportunityCode: string
  projectName: string
  customerName: string
  lastProgressDetail: string
  lastNextPlan: string
}

export function checkOpportunity(code: string) {
  return request({
    url: '/projects/check',
    method: 'post',
    data: { code }
  }) as Promise<OpportunityCheckResult>
}

export function getActiveProjects() {
  return request({
    url: '/projects/active',
    method: 'get'
  }) as Promise<ActiveProject[]>
}
