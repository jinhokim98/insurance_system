import axios from 'axios'

const api = axios.create({ baseURL: '/api/managers', timeout: 10000 })

export interface ManagerProfile {
  title: string
  clearanceLevel: 'GRADE_1' | 'GRADE_2' | 'GRADE_3'
}

export async function getManagerProfile(managerId: number, signal: AbortSignal) {
  const { data } = await api.get<ManagerProfile>(`/${managerId}/profile`, { signal })
  return data
}

export type ManagerTitle =
  | 'UNASSIGNED'
  | 'CLAIMS_ADJUSTER'
  | 'CLAIMS_TEAM_LEADER'
  | 'CLAIMS_MANAGER'
  | 'PAYOUT_AUTHORIZER'
  | 'COMPLIANCE_AUDITOR'
  | 'SYSTEM_ADMIN'

export interface ManagerAssignment {
  title: ManagerTitle
  clearanceLevel: ManagerProfile['clearanceLevel']
  id: number
  department: string
}

export interface ManagerListPage {
  managers: ManagerAssignment[]
  nextAfterId: number | null
}

const systemApi = axios.create({ baseURL: '/api/system/managers', timeout: 10000 })

export async function getSystemManagers(actorId: number, afterId: number, signal: AbortSignal) {
  const { data } = await systemApi.get<ManagerListPage>('', {
    headers: { 'X-Manager-Id': actorId },
    params: { afterId },
    signal,
  })
  return data
}

export async function updateManagerAssignment(
  actorId: number,
  managerId: number,
  assignment: Pick<ManagerAssignment, 'department' | 'clearanceLevel' | 'title'>,
  signal: AbortSignal,
) {
  await systemApi.patch(`/${managerId}`, assignment, {
    headers: { 'X-Manager-Id': actorId },
    signal,
  })
}
