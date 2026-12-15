import axios from 'axios'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import {
  getCustomerAccessAudit,
  getCustomerAccessAudits,
  resetCustomerAccessAudits,
  type AuditSearch,
  type CustomerAccessAudit,
} from '../api/customerAccessAudits'
import { useManager } from '../contexts/ManagerContext'
import ManagerSidebar from './ManagerSidebar'
import ManagerWorkHeader from './ManagerWorkHeader'
import styles from './Products.module.css'
import auditStyles from './ManagerCustomerAccessAuditPage.module.css'

const pageSize = 30
const dateFormat = new Intl.DateTimeFormat('ko-KR', {
  timeZone: 'Asia/Seoul',
  dateStyle: 'medium',
  timeStyle: 'medium',
})
const outcomeLabels = { SUCCESS: '열람 성공', DENIED: '접근 거부' }

function AuditDetail({ audit }: { audit: CustomerAccessAudit }) {
  return (
    <section className={styles.workPanel} aria-labelledby="audit-detail-heading">
      <h2 id="audit-detail-heading">열람 기록 #{audit.id}</h2>
      <dl className={styles.facts}>
        <div><dt>시각</dt><dd>{dateFormat.format(new Date(audit.occurredAt))}</dd></div>
        <div><dt>담당자</dt><dd>{audit.actorUsername}</dd></div>
        <div><dt>고객 ID</dt><dd>{audit.targetCustomerId ?? '확인 불가'}</dd></div>
        <div><dt>행위</dt><dd>고객 상세 조회</dd></div>
        <div><dt>결과</dt><dd>{outcomeLabels[audit.outcome]}</dd></div>
        {audit.reason && <div><dt>거부 사유</dt><dd>열람 권한 부족</dd></div>}
        <div><dt>요청 ID</dt><dd><code>{audit.requestId}</code></dd></div>
      </dl>
    </section>
  )
}

export default function ManagerCustomerAccessAuditPage() {
  const { managerId } = useManager()
  return <AuditWorkspace key={managerId} managerId={managerId} />
}

function AuditWorkspace({ managerId }: { managerId: number }) {
  const [date, setDate] = useState('')
  const [actorUsername, setActorUsername] = useState('')
  const [customerId, setCustomerId] = useState('')
  const [result, setResult] = useState<{ search: AuditSearch; rows: CustomerAccessAudit[] }>()
  const [detail, setDetail] = useState<CustomerAccessAudit>()
  const [busy, setBusy] = useState('열람내역 조회 중…')
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const request = useRef<AbortController | null>(null)

  useEffect(() => {
    const controller = new AbortController()
    request.current = controller
    const criteria = { page: 0, size: pageSize }
    getCustomerAccessAudits(criteria, managerId, controller.signal)
      .then(rows => { if (!controller.signal.aborted) setResult({ search: criteria, rows }) })
      .catch(() => { if (!controller.signal.aborted) setError('열람내역을 불러오지 못했습니다. 다시 조회해 주세요.') })
      .finally(() => {
        if (!controller.signal.aborted) { request.current = null; setBusy('') }
      })
    return () => { controller.abort(); request.current?.abort() }
  }, [managerId])

  async function run(
    label: string,
    operation: (signal: AbortSignal) => Promise<void>,
    isReset = false,
  ) {
    if (request.current) return
    setError('')
    setNotice('')
    const controller = new AbortController()
    request.current = controller
    setBusy(label)
    try {
      await operation(controller.signal)
    } catch (failure) {
      if (controller.signal.aborted) return
      const status = axios.isAxiosError(failure) ? failure.response?.status : undefined
      if (status === 400) setError('현재 업무자와 조회 조건을 확인해 주세요.')
      else if (status === 403) setError(isReset
        ? '전체 삭제에는 local 프로필과 감사 담당자 권한이 필요합니다.'
        : '열람내역을 조회할 권한이 없습니다.')
      else if (status === 404) setError('열람 기록을 찾을 수 없습니다. 목록을 다시 조회해 주세요.')
      else setError('요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.')
    } finally {
      request.current = null
      if (!controller.signal.aborted) setBusy('')
    }
  }

  async function search(criteria: AuditSearch) {
    await run('열람내역 조회 중…', async (signal) => {
      setDetail(undefined)
      const rows = await getCustomerAccessAudits(criteria, managerId, signal)
      if (!signal.aborted) setResult({ search: criteria, rows })
    })
  }

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setResult(undefined)
    setDetail(undefined)
    void search({ date: date || undefined, actorUsername: actorUsername.trim() || undefined, customerId: customerId.trim() || undefined, page: 0, size: pageSize })
  }

  function selectAudit(id: number) {
    void run('상세 기록 조회 중…', async (signal) => {
      setDetail(undefined)
      const audit = await getCustomerAccessAudit(id, managerId, signal)
      if (!signal.aborted) setDetail(audit)
    })
  }

  function reset() {
    if (!window.confirm('조회 조건과 관계없이 고객정보 열람내역을 모두 삭제할까요?')) return
    void run('열람내역 삭제 중…', async (signal) => {
      await resetCustomerAccessAudits(managerId, signal)
      if (signal.aborted) return
      setResult({ search: { page: 0, size: pageSize }, rows: [] })
      setDetail(undefined)
      setNotice('고객정보 열람내역을 모두 삭제했습니다.')
    }, true)
  }

  return (
    <div className={`${styles.app} ${styles.managerApp}`}>
      <ManagerSidebar active="customer-audits" />
      <div className={styles.managerBody}>
        <ManagerWorkHeader title="고객정보 열람내역" />
        <main id="manager-main" className={styles.managerMain} aria-busy={Boolean(busy)}>
          <div className={styles.catalogHeading}><h1>고객정보 열람내역</h1></div>
          <div className={auditStyles.workspace}>
          <section className={auditStyles.filters} aria-label="조회 필터">
          <form className={styles.workPanel} onSubmit={submitSearch}>
            <fieldset className={styles.formFields} disabled={Boolean(busy)}>
              <legend>조회 조건</legend>
              <label htmlFor="audit-date">날짜 (한국 시간)</label>
              <input id="audit-date" type="date" value={date} onChange={event => setDate(event.target.value)} />
              <label htmlFor="audit-actor">업무 담당자 (선택)</label>
              <input id="audit-actor" placeholder="예: manager:2" value={actorUsername}
                onChange={event => setActorUsername(event.target.value)} />
              <label htmlFor="audit-customer-id">고객 ID (선택)</label>
              <input id="audit-customer-id" inputMode="numeric" pattern="[1-9][0-9]*" value={customerId}
                onChange={event => setCustomerId(event.target.value)} />
              <div className={auditStyles.actions}>
                <button className={styles.button} type="submit">조회</button>
                <button className={styles.secondaryButton} type="button" onClick={() => {
                  setDate(''); setActorUsername(''); setCustomerId('')
                  void search({ page: 0, size: pageSize })
                }}>필터 초기화</button>

              </div>
            </fieldset>
          </form>
          </section>
          <div className={auditStyles.results}>
          {busy && <p role="status">{busy}</p>}
          {error && <p className={styles.formError} role="alert">{error}</p>}
          {notice && <p role="status">{notice}</p>}
          {result && (
            <div className={auditStyles.resultStack}>
              <section className={styles.workTable} aria-label="고객정보 열람내역 목록">
                <div className={styles.tableHeading}>
                  <h2>{result.search.date || '전체'} 열람내역{result.search.actorUsername && ` · ${result.search.actorUsername}`}{result.search.customerId && ` · 고객 #${result.search.customerId}`}</h2>
                  <div className={auditStyles.tableActions}><small>최신순</small>                <button className={styles.secondaryButton} type="button" disabled={Boolean(busy)} onClick={reset}>
                  전체 삭제 (테스트용)
                </button></div>
                </div>
                {result.rows.length === 0 ? <p className={styles.empty}>조회된 열람 기록이 없습니다.</p> : (
                  <div className={styles.tableScroll}>
                    <table>
                      <thead><tr><th scope="col">로그 ID</th><th scope="col">시각</th><th scope="col">담당자</th><th scope="col">고객 ID</th><th scope="col">결과</th></tr></thead>
                      <tbody>
                        {result.rows.map(audit => (
                          <tr key={audit.id} data-selected={detail?.id === audit.id}>
                            <td><button type="button" disabled={Boolean(busy)} aria-pressed={detail?.id === audit.id}
                              onClick={() => selectAudit(audit.id)}>#{audit.id} 상세</button></td>
                            <td>{dateFormat.format(new Date(audit.occurredAt))}</td>
                            <td>{audit.actorUsername}</td>
                            <td>{audit.targetCustomerId ?? '—'}</td>
                            <td>{outcomeLabels[audit.outcome]}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
                <div className={styles.tableHeading}>
                  <button className={styles.secondaryButton} disabled={Boolean(busy) || result.search.page === 0}
                    onClick={() => void search({ ...result.search, page: result.search.page - 1 })}>이전</button>
                  <span>{result.search.page + 1} 페이지</span>
                  <button className={styles.secondaryButton} disabled={Boolean(busy) || result.rows.length < pageSize}
                    onClick={() => void search({ ...result.search, page: result.search.page + 1 })}>다음</button>
                </div>
              </section>
              {detail && <AuditDetail audit={detail} />}
            </div>
          )}
          </div>
          </div>
        </main>
      </div>
    </div>
  )
}
