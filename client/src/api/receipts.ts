import axios from 'axios'

const api = axios.create({ baseURL: '/api', timeout: 10000 })
export type ReceiptStatus = 'RECEIVED' | 'REVIEW_START' | 'APPROVED' | 'REJECTED' | 'PAYMENT_COMPLETED'
export const receiptStatusLabels: Record<ReceiptStatus, string> = { RECEIVED: '접수 완료', REVIEW_START: '심사 중', APPROVED: '심사 승인', REJECTED: '심사 거절', PAYMENT_COMPLETED: '지급 완료' }
export interface Receipt {
  managerId: number | null
  receiptStatus: ReceiptStatus
  id: number
  contractId: number
  crashTime: string
  crashPlace: string
  crashDetail: string
  billAmount: number | null
}
export type ReceiptRequest = Omit<Receipt, 'id' | 'managerId' | 'receiptStatus'> & { customerId: number }
export async function getReceipts(customerId: number, signal: AbortSignal) {
  const { data } = await api.get<Receipt[]>('/receipt', { params: { customerId }, signal })
  return data
}
export async function getReceipt(id: string, signal: AbortSignal) {
  try {
    const { data } = await api.get<Receipt>(`/receipt/${id}`, { signal })
    return data
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.status === 404) {
      throw new Response('접수를 찾을 수 없습니다.', { status: 404 })
    }
    throw error
  }
}
export async function createReceipt(request: ReceiptRequest, signal: AbortSignal) {
  const { data } = await api.post<Receipt>('/receipt', request, { signal })
  return data
}
export const receiptTime = (value: string) => value.replace('T', ' ')
export const receiptAmount = (value: number | null) => value === null ? '아직 모름' : `${value.toLocaleString('ko-KR')}원`

export interface ClaimReview {
  id: number; receiptId: number; managerId: number
  decision: 'APPROVED' | 'REJECTED'; approvedAmount: number | null
  reason: string | null; reviewedAt: string
}
export interface Payout { id: number; receiptId: number; amount: number; paidAt: string }
export async function getReviewResult(customerId: number, receiptId: number, signal: AbortSignal) {
  try {
    const { data } = await api.get<ClaimReview | null>(`/customers/${customerId}/receipts/${receiptId}/review-result`, { signal })
    return data
  } catch (error) {
    if (axios.isAxiosError(error) && error.response?.status === 404) return null
    throw error
  }
}
export async function getManagerReceipts(managerId: number, signal: AbortSignal) {
  const { data } = await api.get<Receipt[]>(`/managers/${managerId}/receipts`, { signal })
  return data
}
export async function processReceipt(managerId: number, receiptId: number, action: 'start-review' | 'approve' | 'reject' | 'payout', params?: { approvedAmount?: number; reason?: string }) {
  const { data } = await api.post<Payout | undefined>(`/managers/${managerId}/receipts/${receiptId}/${action}`, null, { params })
  return data
}
