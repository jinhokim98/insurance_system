import axios from 'axios'

const api = axios.create({ baseURL: '/api', timeout: 10000 })

export type ApprovalRequestStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED'
export type ApprovalLineStatus = 'PENDING' | 'APPROVED' | 'REJECTED'
export type ApprovalType = 'PAYOUT'

export interface ApprovalRequest {
  id: number
  receiptId: number
  requestedByManagerId: number
  approvalType: ApprovalType
  amount: number
  status: ApprovalRequestStatus
  createdAt: string
  completedAt: string | null
}

export interface ApprovalLine {
  id: number
  approvalRequestId: number
  managerId: number
  stepOrder: number
  status: ApprovalLineStatus
  comment: string | null
  processedAt: string | null
}

export interface ApprovalReceipt {
  id: number
  contractId: number
  managerId: number | null
  crashTime: string
  crashPlace: string
  crashDetail: string
  billAmount: number | null
  receiptStatus: string
}

export interface ClaimReview {
  id: number
  receiptId: number
  managerId: number
  decision: 'APPROVED' | 'REJECTED'
  approvedAmount: number | null
  reason: string | null
  reviewedAt: string
}

export interface ApprovalRequestDetail {
  approvalRequest: ApprovalRequest
  receipt: ApprovalReceipt
  review: ClaimReview
  approvalLines: ApprovalLine[]
}

export async function getPendingApprovalLines(managerId: number, signal?: AbortSignal) {
  const { data } = await api.get<ApprovalLine[]>(`/managers/${managerId}/approval-lines/pending`, { signal })
  return data
}

export async function getApprovalRequestDetail(managerId: number, approvalRequestId: number, signal?: AbortSignal) {
  const { data } = await api.get<ApprovalRequestDetail>(`/managers/${managerId}/approval-requests/${approvalRequestId}`, { signal })
  return data
}

export async function approveApprovalLine(managerId: number, approvalLineId: number, comment?: string) {
  const { data } = await api.post<ApprovalLine>(`/managers/${managerId}/approval-lines/${approvalLineId}/approve`, null, { params: comment ? { comment } : undefined })
  return data
}

export async function rejectApprovalLine(managerId: number, approvalLineId: number, comment: string) {
  const { data } = await api.post<ApprovalLine>(`/managers/${managerId}/approval-lines/${approvalLineId}/reject`, null, { params: { comment } })
  return data
}
