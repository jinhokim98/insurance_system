import axios from 'axios'

const api = axios.create({ baseURL: '/api/admin/customer-access-audits', timeout: 10000 })

export interface AuditSearch {
  date?: string
  actorUsername?: string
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

export async function getCustomerAccessAudits(params: AuditSearch, managerId: number, signal: AbortSignal) {
  const { data } = await api.get<CustomerAccessAudit[]>('', { params, signal, headers: { 'X-Manager-Id': managerId } })
  return data
}

export async function getCustomerAccessAudit(id: number, managerId: number, signal: AbortSignal) {
  const { data } = await api.get<CustomerAccessAudit>(`/${id}`, { signal, headers: { 'X-Manager-Id': managerId } })
  return data
}

export async function resetCustomerAccessAudits(managerId: number, signal: AbortSignal) {
  await api.delete('', { signal, headers: { 'X-Manager-Id': managerId, 'X-Audit-Reset': 'true' } })
}
