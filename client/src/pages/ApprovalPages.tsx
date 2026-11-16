import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import axios from 'axios'
import { approveApprovalLine, getApprovalRequestDetail, getPendingApprovalLines, rejectApprovalLine, type ApprovalLine, type ApprovalRequestDetail } from '../api/approvals'
import styles from './ApprovalPages.module.css'
import managerStyles from './Products.module.css'
import ManagerSidebar from './ManagerSidebar'
import { useManager } from '../contexts/ManagerContext'

const won = (value: number | null) => value === null ? '—' : `${value.toLocaleString('ko-KR')}원`
const time = (value: string | null) => value ? value.replace('T', ' ').slice(0, 16) : '—'
const approvalStatus: Record<string, string> = { PENDING: '결재 대기', APPROVED: '승인 완료', REJECTED: '반려', CANCELLED: '취소' }

function Shell({ children }: { children: React.ReactNode }) {
  const { managerId, setManagerId } = useManager()
  const [draft, setDraft] = useState(String(managerId))
  useEffect(() => setDraft(String(managerId)), [managerId])
  return <div className={`${managerStyles.app} ${managerStyles.managerApp} ${styles.app}`}>
    <ManagerSidebar active="approvals" />
    <div className={managerStyles.managerBody}>
      <header className={managerStyles.managerHeader}><span>보상관리 / 내 결재함</span><form onSubmit={event => { event.preventDefault(); const id = Number(draft); if (Number.isSafeInteger(id) && id > 0) setManagerId(id) }}><label htmlFor="approval-manager-id">담당자 번호</label><input id="approval-manager-id" type="number" min="1" step="1" required value={draft} onChange={event => setDraft(event.target.value)} /><button type="submit">조회</button></form></header>
      {children}
    </div>
  </div>
}

export function ApprovalListPage() {
  const { managerId } = useManager()
  const [lines, setLines] = useState<ApprovalLine[] | null>(null); const [error, setError] = useState(''); const [refreshing, setRefreshing] = useState(false)
  const load = useCallback(async () => { setRefreshing(true); setError(''); try { setLines(await getPendingApprovalLines(managerId)) } catch { setError('결재 대기 문서를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.') } finally { setRefreshing(false) } }, [managerId])
  useEffect(() => { void load() }, [load])
  return <Shell><main className={styles.layout}><p className={styles.crumb}>결재 관리 / 내 결재함</p><div className={styles.heading}><div><h1>내 결재함</h1><p>처리가 필요한 보험금 지급 결재 문서입니다.</p></div><button className={styles.refresh} disabled={refreshing} onClick={() => void load()}>{refreshing ? '새로고침 중…' : '새로고침'}</button></div><section className={styles.summary}><div className={styles.focus}><span>처리할 결재</span><strong>{lines?.length ?? '—'}건</strong></div><div><span>결재 담당자</span><strong>#{managerId}</strong></div><div><span>문서 유형</span><strong>보험금 지급</strong></div></section>{error && <p role="alert" className={styles.error}>{error}</p>}<section className={styles.card}>{lines === null ? <p className={styles.empty} role="status">결재 문서를 불러오는 중입니다…</p> : lines.length === 0 ? <p className={styles.empty}>현재 처리할 결재 문서가 없습니다.</p> : <table className={styles.table}><thead><tr><th>문서 번호</th><th>결재 유형</th><th>결재 단계</th><th>상태</th><th>결재선 ID</th></tr></thead><tbody>{lines.map(line => <tr key={line.id}><td><Link className={styles.docLink} to={`/manager/approval-requests/${line.approvalRequestId}`}>결재 문서 #{line.approvalRequestId}</Link></td><td>보험금 지급 결재</td><td>{line.stepOrder}차 결재</td><td><span className={styles.badge}>결재 대기</span></td><td className={styles.muted}>#{line.id}</td></tr>)}</tbody></table>}</section></main></Shell>
}

export function ApprovalDetailPage() {
  const { approvalRequestId = '' } = useParams(); const { managerId } = useManager(); const [detail, setDetail] = useState<ApprovalRequestDetail | null>(null); const [error, setError] = useState(''); const [comment, setComment] = useState(''); const [busy, setBusy] = useState(false); const lock = useRef(false)
  const load = useCallback(async () => { if (!/^\d+$/.test(approvalRequestId)) { setError('올바르지 않은 결재 문서 번호입니다.'); return } setError(''); try { setDetail(await getApprovalRequestDetail(managerId, Number(approvalRequestId))) } catch { setError('결재 문서를 불러오지 못했습니다.') } }, [approvalRequestId, managerId])
  useEffect(() => { void load() }, [load])
  const myLine = useMemo(() => detail?.approvalLines.find(line => line.managerId === managerId && line.status === 'PENDING'), [detail, managerId])
  async function process(action: 'approve' | 'reject') { if (!myLine || lock.current) return; if (action === 'reject' && !comment.trim()) { setError('반려 사유를 입력해 주세요.'); return } lock.current = true; setBusy(true); setError(''); try { if (action === 'approve') await approveApprovalLine(managerId, myLine.id, comment.trim() || undefined); else await rejectApprovalLine(managerId, myLine.id, comment.trim()); await load(); setComment('') } catch (err) { setError(axios.isAxiosError(err) && err.response?.status === 409 ? '결재 상태가 변경되었습니다. 최신 정보를 확인해 주세요.' : '처리에 실패했습니다. 다시 시도해 주세요.') } finally { lock.current = false; setBusy(false) } }
  if (!detail) return <Shell><main className={styles.layout}><Link className={styles.back} to="/manager/approval-lines">← 내 결재함</Link>{error ? <p role="alert" className={styles.error}>{error}</p> : <p className={styles.empty} role="status">결재 문서를 불러오는 중입니다…</p>}</main></Shell>
  const { approvalRequest: request, receipt, review, approvalLines } = detail
  return <Shell><main className={styles.layout}><p className={styles.crumb}>결재 관리 / 내 결재함 / 결재 문서 #{request.id}</p><div className={styles.heading}><Link className={styles.back} to="/manager/approval-lines">← 내 결재함</Link><span className={styles.badge}>{approvalStatus[request.status] ?? request.status}</span></div>{error && <p role="alert" className={styles.error}>{error}</p>}<div className={styles.detailGrid}><article className={styles.paper}><header className={styles.paperTop}><span className={styles.eyebrow}>PAYOUT APPROVAL</span><h1>보험금 지급 결재 요청</h1><p className={styles.muted}>문서 #{request.id} · 요청자 담당자 #{request.requestedByManagerId} · {time(request.createdAt)}</p><div className={styles.amount}>{won(request.amount)}</div></header><section className={styles.section}><h2>사고 접수 정보</h2><dl className={styles.facts}><div><dt>접수 번호</dt><dd>#{receipt.id}</dd></div><div><dt>계약 번호</dt><dd>#{receipt.contractId}</dd></div><div><dt>사고 일시</dt><dd>{time(receipt.crashTime)}</dd></div><div><dt>사고 장소</dt><dd>{receipt.crashPlace}</dd></div><div><dt>청구 금액</dt><dd>{won(receipt.billAmount)}</dd></div><div><dt>접수 상태</dt><dd>{receipt.receiptStatus}</dd></div></dl><h2 style={{ marginTop: 25 }}>사고 경위</h2><p className={styles.note}>{receipt.crashDetail}</p></section><section className={styles.section}><h2>심사 결과</h2><dl className={styles.facts}><div><dt>심사 결정</dt><dd>{review.decision === 'APPROVED' ? '승인' : '거절'}</dd></div><div><dt>승인 금액</dt><dd>{won(review.approvedAmount)}</dd></div><div><dt>심사 담당자</dt><dd>담당자 #{review.managerId}</dd></div><div><dt>심사 완료</dt><dd>{time(review.reviewedAt)}</dd></div></dl><h2 style={{ marginTop: 25 }}>심사 의견</h2><p className={styles.note}>{review.reason || '등록된 심사 의견이 없습니다.'}</p></section></article><aside className={styles.side}><section className={styles.sideCard}><h2>결재 진행 현황</h2><ol className={styles.flow}>{approvalLines.slice().sort((a, b) => a.stepOrder - b.stepOrder).map(line => <li key={line.id} className={line.status.toLowerCase()}><strong>{line.stepOrder}차 결재 · 담당자 #{line.managerId}</strong><small>{line.status === 'PENDING' ? '결재 대기' : `${line.status === 'APPROVED' ? '승인' : '반려'} · ${time(line.processedAt)}`}{line.comment ? ` · ${line.comment}` : ''}</small></li>)}</ol></section>{myLine ? <section className={styles.sideCard} aria-busy={busy}><h2>결재 처리</h2><textarea className={styles.comment} value={comment} disabled={busy} onChange={event => setComment(event.target.value)} placeholder="결재 의견을 입력하세요. 반려 시 필수입니다." aria-label="결재 의견"/><div className={styles.actions}><button className={styles.reject} disabled={busy} onClick={() => void process('reject')}>{busy ? '처리 중…' : '반려'}</button><button className={styles.approve} disabled={busy} onClick={() => void process('approve')}>{busy ? '처리 중…' : '승인'}</button></div></section> : <section className={styles.sideCard}><h2>결재 처리</h2><p className={styles.muted}>현재 담당자가 처리할 결재 단계가 없습니다.</p><button className={styles.refresh} onClick={() => void load()}>최신 정보 확인</button></section>}</aside></div></main></Shell>
}
