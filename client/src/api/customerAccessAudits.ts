import axios from 'axios'

const api = axios.create({ baseURL: '/api/admin/customer-access-audits', timeout: 10000 })

export interface AuditCredentials {
  username: string
  password: string
}

export interface AuditSearch {
  date: string
  customerId?: string
  page: number
  size: number
}

export interface CustomerAccessAudit {
  id: number
  occurredAt: string
  actorUsername: string
  action: 'CUSTOMER_DETAIL_READ'
  outcome: 'SUCCESS' | 'DENIED'
  targetCustomerId: number | null
  requestId: string
  reason: 'INSUFFICIENT_ROLE' | null
}

export async function getCustomerAccessAudits(params: AuditSearch, auth: AuditCredentials, signal: AbortSignal) {
  const { data } = await api.get<CustomerAccessAudit[]>('', { params, auth, signal })
  return data
}

export async function getCustomerAccessAudit(id: number, auth: AuditCredentials, signal: AbortSignal) {
  const { data } = await api.get<CustomerAccessAudit>(`/${id}`, { auth, signal })
  return data
}

export async function resetCustomerAccessAudits(auth: AuditCredentials, signal: AbortSignal) {
  await api.delete('', { auth, signal, headers: { 'X-Audit-Reset': 'true' } })
}
