import { useEffect, useState } from 'react'
import { getReviewResult, receiptAmount, receiptTime, type ClaimReview, type ReceiptStatus } from '../api/receipts'
import styles from './Products.module.css'

export default function ReviewResultSection({ customerId, receiptId, status }: { customerId: number; receiptId: number; status: ReceiptStatus }) {
  const [result, setResult] = useState<ClaimReview | null>()
  const [error, setError] = useState(false)
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    getReviewResult(customerId, receiptId, controller.signal).then(data => { if (!controller.signal.aborted) setResult(data) }).catch(() => { if (!controller.signal.aborted) setError(true) })
    return () => controller.abort()
  }, [customerId, receiptId, attempt])
  return <section className={styles.enrollment}><h2>심사 결과</h2>
    {error ? <div role="alert"><p>심사 결과를 불러오지 못했습니다.</p><button className={styles.button} onClick={() => { setError(false); setAttempt(value => value + 1) }}>다시 시도</button></div> : result === undefined ? <p role="status">결과를 확인하고 있습니다…</p> : result === null ? <p>{status === 'RECEIVED' ? '접수가 완료되었습니다. 담당자의 심사를 기다리고 있습니다.' : status === 'REVIEW_START' ? '현재 심사 중입니다.' : '등록된 심사 결과를 확인할 수 없습니다.'}</p> : <dl className={styles.facts}><div><dt>심사 결과</dt><dd>{result.decision === 'APPROVED' ? '승인' : '거절'}</dd></div><div><dt>승인 금액</dt><dd>{result.approvedAmount === null ? '해당 없음' : receiptAmount(result.approvedAmount)}</dd></div><div><dt>심사 사유</dt><dd>{result.reason || '등록된 사유 없음'}</dd></div><div><dt>심사 완료 시각</dt><dd>{receiptTime(result.reviewedAt)}</dd></div></dl>}
    {status === 'PAYMENT_COMPLETED' && <p className={styles.paymentSuccess}>보험금 지급이 완료되었습니다.</p>}
  </section>
}
