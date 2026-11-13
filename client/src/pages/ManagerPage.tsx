import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import axios from 'axios'
import { getContract } from '../api/contracts'
import { getManagerReceipts, getReviewResult, processReceipt, receiptAmount, receiptStatusLabels, receiptTime, type ClaimReview, type Payout, type Receipt, type ReceiptStatus } from '../api/receipts'
import styles from './Products.module.css'

function ReviewPanel({ receipt, managerId, refresh, setWorking }: { receipt: Receipt; managerId: number; refresh: () => Promise<void>; setWorking: (value: boolean) => void }) {
  const [amount, setAmount] = useState('')
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const lock = useRef(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [payout, setPayout] = useState<Payout>()
  const [review, setReview] = useState<ClaimReview | null>()
  const [reviewError, setReviewError] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const [processed, setProcessed] = useState<ReceiptStatus>()
  useEffect(() => {
    if (!['APPROVED', 'REJECTED', 'PAYMENT_COMPLETED'].includes(receipt.receiptStatus)) return
    const controller = new AbortController()
    getContract(String(receipt.contractId), controller.signal)
      .then(contract => getReviewResult(contract.customerId, receipt.id, controller.signal))
      .then(data => { if (!controller.signal.aborted) setReview(data) })
      .catch(() => { if (!controller.signal.aborted) setReviewError(true) })
    return () => controller.abort()
  }, [receipt.id, receipt.contractId, receipt.receiptStatus, attempt])

  async function act(action: 'start-review' | 'approve' | 'reject' | 'payout') {
    if (lock.current) return
    if (action === 'approve' && (!Number.isSafeInteger(Number(amount)) || Number(amount) <= 0 || (receipt.billAmount !== null && Number(amount) > receipt.billAmount))) {
      setError('승인 금액은 0원보다 큰 정수이며 청구 금액 이하여야 합니다.'); return
    }
    if ((action === 'approve' || action === 'reject') && !reason.trim()) { setError('심사 사유를 입력해 주세요.'); return }
    lock.current = true; setBusy(true); setWorking(true); setError(''); setNotice('')
    try {
      const result = await processReceipt(managerId, receipt.id, action, { ...(action === 'approve' ? { approvedAmount: Number(amount) } : {}), ...(['approve', 'reject'].includes(action) ? { reason: reason.trim() } : {}) })
      if (result) setPayout(result)
      setProcessed(receipt.receiptStatus)
      setNotice('처리가 완료되었습니다.')
      await refresh()
    } catch (error) {
      setError(axios.isAxiosError(error) && error.response?.status === 409 ? '다른 요청으로 상태가 변경되었습니다. 목록을 새로고침해 주세요.' : '처리 또는 목록 갱신에 실패했습니다. 새로고침으로 현재 상태를 확인해 주세요.')
    } finally { lock.current = false; setBusy(false); setWorking(false) }
  }
  return <article className={styles.workPanel} aria-busy={busy}>
    <p className={styles.eyebrow}>CLAIM DETAIL</p><div className={styles.contractHeading}><h2>접수 #{receipt.id}</h2><span className={styles.badge} data-status={receipt.receiptStatus}>{receiptStatusLabels[receipt.receiptStatus]}</span></div>
    <dl className={styles.facts}><div><dt>계약 번호</dt><dd>#{receipt.contractId}</dd></div><div><dt>사고 시각</dt><dd>{receiptTime(receipt.crashTime)}</dd></div><div><dt>사고 장소</dt><dd>{receipt.crashPlace}</dd></div><div><dt>고객 요청 금액</dt><dd>{receiptAmount(receipt.billAmount)}</dd></div></dl>
    <section className={styles.description}><h3>사고 경위</h3><p>{receipt.crashDetail}</p></section>
    {review === null && ['APPROVED', 'REJECTED', 'PAYMENT_COMPLETED'].includes(receipt.receiptStatus) && <p role="status">등록된 심사 결과를 확인할 수 없습니다.</p>}
    {reviewError ? <div role="alert"><p>심사 결과를 불러오지 못했습니다.</p><button onClick={() => { setReviewError(false); setAttempt(value => value + 1) }}>다시 시도</button></div> : review && <dl className={styles.facts}><div><dt>승인 금액</dt><dd>{review.approvedAmount === null ? '해당 없음' : receiptAmount(review.approvedAmount)}</dd></div><div><dt>심사 사유</dt><dd>{review.reason || '등록된 사유 없음'}</dd></div><div><dt>심사 완료</dt><dd>{receiptTime(review.reviewedAt)}</dd></div></dl>}
    <fieldset className={styles.formFields} disabled={busy || processed === receipt.receiptStatus}>
      <legend>심사 및 지급 처리</legend>
      {receipt.receiptStatus === 'RECEIVED' && <><p>접수 내용을 확인한 후 심사를 시작해 주세요.</p><button className={styles.button} onClick={() => act('start-review')}>심사 시작</button></>}
      {receipt.receiptStatus === 'REVIEW_START' && <><label htmlFor="approved-amount">승인 금액 (원)</label><input id="approved-amount" type="number" min="1" step="1" max={receipt.billAmount ?? undefined} value={amount} onChange={event => setAmount(event.target.value)} /><label htmlFor="review-reason">심사 사유</label><textarea id="review-reason" rows={4} value={reason} onChange={event => setReason(event.target.value)} /><div className={styles.actionRow}><button className={styles.button} onClick={() => act('approve')}>승인 처리</button><button className={styles.secondaryButton} onClick={() => act('reject')}>거절 처리</button></div></>}
      {receipt.receiptStatus === 'APPROVED' && <><p>지급 예정 금액 <strong>{review?.approvedAmount != null ? receiptAmount(review.approvedAmount) : '확인 중'}</strong></p><button className={styles.button} disabled={!review || review.approvedAmount == null || reviewError} onClick={() => act('payout')}>승인 금액 지급</button></>}
      {receipt.receiptStatus === 'REJECTED' && <p>거절 처리된 접수입니다.</p>}
      {receipt.receiptStatus === 'PAYMENT_COMPLETED' && <p className={styles.paymentSuccess}>지급이 완료된 접수입니다.</p>}
    </fieldset>
    {busy && <p role="status">처리 중입니다…</p>}{notice && <p role="status" className={styles.paymentSuccess}>{notice}</p>}{error && <p role="alert" className={styles.formError}>{error}</p>}
    {payout && <section className={styles.enrollment}><h3>지급 처리 결과</h3><dl className={styles.facts}><div><dt>지급 번호</dt><dd>#{payout.id}</dd></div><div><dt>지급 금액</dt><dd>{receiptAmount(payout.amount)}</dd></div><div><dt>지급 시각</dt><dd>{receiptTime(payout.paidAt)}</dd></div></dl></section>}
  </article>
}

function ManagerWorkspace({ managerId, working, setWorking }: { managerId: number; working: boolean; setWorking: (value: boolean) => void }) {
  const [receipts, setReceipts] = useState<Receipt[]>()
  const [error, setError] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const [filter, setFilter] = useState<ReceiptStatus | ''>('')
  const [selected, setSelected] = useState<number>()
  useEffect(() => {
    const controller = new AbortController()
    getManagerReceipts(managerId, controller.signal).then(data => { if (!controller.signal.aborted) { setReceipts(data); setError(false) } }).catch(() => { if (!controller.signal.aborted) setError(true) })
    return () => controller.abort()
  }, [managerId, attempt])
  async function refresh() {
    const data = await getManagerReceipts(managerId, new AbortController().signal)
    setReceipts(data); setError(false)
  }
  const current = receipts?.find(receipt => receipt.id === selected)
  const filtered = receipts?.filter(receipt => !filter || receipt.receiptStatus === filter)
  return <>
    <div className={styles.catalogHeading}><div><p className={styles.eyebrow}>CLAIMS MANAGEMENT</p><h1>보상 업무 현황</h1><p>배정된 접수를 확인하고 심사와 지급 업무를 처리하세요.</p></div><button className={styles.secondaryButton} disabled={working} onClick={() => setAttempt(value => value + 1)}>목록 새로고침</button></div>
    <div className={styles.metrics}>{(['RECEIVED', 'REVIEW_START', 'APPROVED', 'PAYMENT_COMPLETED'] as const).map(status => <button disabled={working} key={status} onClick={() => setFilter(status)} aria-pressed={filter === status}><span>{receiptStatusLabels[status]}</span><strong>{receipts ? receipts.filter(receipt => receipt.receiptStatus === status).length : '—'}<small> 건</small></strong></button>)}</div>
    {error && <p role="alert" className={styles.formError}>접수 목록을 불러오지 못했습니다. 담당자 번호를 확인하고 목록을 새로고침해 주세요.</p>}
    {!receipts && !error && <p role="status">배정된 접수를 불러오는 중입니다…</p>}
    {receipts && <div className={styles.workGrid}><section className={styles.workTable}><div className={styles.tableHeading}><h2>담당 접수 <small>{filtered?.length}건</small></h2><label>상태 <select value={filter} disabled={working} onChange={event => setFilter(event.target.value as ReceiptStatus | '')}><option value="">전체 접수</option>{Object.entries(receiptStatusLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label></div><div className={styles.tableScroll}><table><thead><tr><th>접수 번호</th><th>사고 장소</th><th>요청 금액</th><th>처리 상태</th></tr></thead><tbody>{filtered?.map(receipt => <tr key={receipt.id} data-selected={selected === receipt.id}><td><button disabled={working} onClick={() => setSelected(receipt.id)} aria-pressed={selected === receipt.id}>#{receipt.id} 상세</button></td><td>{receipt.crashPlace}</td><td>{receiptAmount(receipt.billAmount)}</td><td><span className={styles.badge} data-status={receipt.receiptStatus}>{receiptStatusLabels[receipt.receiptStatus]}</span></td></tr>)}</tbody></table></div>{!filtered?.length && <p className={styles.empty}>해당 상태의 접수가 없습니다.</p>}</section>
      {current ? <ReviewPanel key={`${managerId}-${current.id}`} managerId={managerId} receipt={current} refresh={refresh} setWorking={setWorking} /> : <aside className={styles.workPanel}><p className={styles.eyebrow}>CLAIM DETAIL</p><h2>접수를 선택해 주세요.</h2><p>목록에서 접수 번호를 선택하면<br />상세 내용과 처리할 업무가 표시됩니다.</p></aside>}
    </div>}
  </>
}
export default function ManagerPage() {
  const [managerId, setManagerId] = useState(1)
  const [draft, setDraft] = useState('1')
  const [working, setWorking] = useState(false)
  return <div className={`${styles.app} ${styles.managerApp}`}><aside className={styles.sidebar}><Link className={styles.brand} to="/products"><span className={styles.brandMark}>H</span> 한결보험</Link><p>보상 업무시스템</p><nav aria-label="담당자 메뉴"><a href="#manager-main" aria-current="page">접수·심사 관리</a><Link to="/products">고객 서비스로 이동 ↗</Link></nav><small>담당자에게 배정된 접수만 표시됩니다.</small></aside><div className={styles.managerBody}><header className={styles.managerHeader}><span>보상관리 / 접수·심사 관리</span><form onSubmit={event => { event.preventDefault(); if (!working && Number.isSafeInteger(Number(draft)) && Number(draft) > 0) setManagerId(Number(draft)) }}><label htmlFor="manager-id">담당자 번호</label><input id="manager-id" type="number" min="1" step="1" required disabled={working} value={draft} onChange={event => setDraft(event.target.value)} /><button disabled={working} type="submit">조회</button></form></header><main id="manager-main" className={styles.managerMain}><ManagerWorkspace key={managerId} managerId={managerId} working={working} setWorking={setWorking} /></main></div></div>
}
