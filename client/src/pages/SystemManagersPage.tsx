import axios from 'axios'
import { useEffect, useRef, useState, type FormEvent } from 'react'
import { getSystemManagers, updateManagerAssignment, type ManagerAssignment, type ManagerListPage, type ManagerTitle } from '../api/managers'
import { useManager } from '../contexts/ManagerContext'
import ManagerSidebar from './ManagerSidebar'
import ManagerWorkHeader from './ManagerWorkHeader'
import styles from './Products.module.css'

const gradeLabels = { GRADE_1: '1급', GRADE_2: '2급', GRADE_3: '3급' }

const titleLabels: Record<ManagerTitle, string> = {
  UNASSIGNED: '미발령',
  CLAIMS_ADJUSTER: '보상 담당자',
  CLAIMS_TEAM_LEADER: '보상팀장',
  CLAIMS_MANAGER: '보상부서장',
  PAYOUT_AUTHORIZER: '보험금 지급 승인권자',
  COMPLIANCE_AUDITOR: '준법·감사 담당자',
  SYSTEM_ADMIN: '시스템관리자',
}

function requestError(failure: unknown, fallback: string) {
  const status = axios.isAxiosError(failure) ? failure.response?.status : undefined
  if (status === 403) return '시스템관리자 직책의 업무자만 사용할 수 있습니다.'
  if (status === 404) return '담당자를 찾을 수 없습니다.'
  if (status === 400) return '현재 업무자 번호와 입력값을 확인해 주세요.'
  return fallback
}

function AssignmentEditor({ actorId, manager, onSaved }: {
  actorId: number
  manager: ManagerAssignment
  onSaved: (updated: ManagerAssignment) => void
}) {
  const [department, setDepartment] = useState(manager.department)
  const [title, setTitle] = useState(manager.title)
  const [clearanceLevel, setClearanceLevel] = useState(manager.clearanceLevel)
  const [saving, setSaving] = useState(false)
  const [feedback, setFeedback] = useState<{ message: string; error: boolean }>()
  const active = useRef<AbortController | null>(null)

  useEffect(() => () => active.current?.abort(), [])

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (active.current) return
    const trimmedDepartment = department.trim()
    if (!trimmedDepartment) {
      setFeedback({ message: '부서를 입력해 주세요.', error: true })
      return
    }

    if (actorId === manager.id && title !== 'SYSTEM_ADMIN'
      && !window.confirm('자신의 직책을 변경하면 시스템관리 접근 권한이 사라집니다. 저장할까요?')) return

    const request = new AbortController()
    active.current = request
    setSaving(true)
    setFeedback(undefined)
    try {
      const assignment = { department: trimmedDepartment, clearanceLevel, title }
      await updateManagerAssignment(actorId, manager.id, assignment, request.signal)
      if (request.signal.aborted) return
      setDepartment(trimmedDepartment)
      onSaved({ ...manager, ...assignment })
      setFeedback({ message: '담당자 설정을 저장했습니다.', error: false })
    } catch (failure) {
      if (!request.signal.aborted) {
        setFeedback({ message: requestError(failure, '담당자 설정을 저장하지 못했습니다.'), error: true })
      }
    } finally {
      active.current = null
      if (!request.signal.aborted) setSaving(false)
    }
  }

  return (
    <form className={styles.workPanel} onSubmit={save} aria-busy={saving}>
      <h2>담당자 #{manager.id} 설정</h2>
      <fieldset className={styles.formFields} disabled={saving}>
        <label htmlFor="system-manager-department">부서</label>
        <input id="system-manager-department" required maxLength={100} value={department}
          onChange={event => setDepartment(event.target.value)} />
        <label htmlFor="system-manager-title">직책</label>
        <select id="system-manager-title" value={title} onChange={event => setTitle(event.target.value as ManagerTitle)}>
          {Object.entries(titleLabels).map(([value, label]) => <option value={value} key={value}>{label}</option>)}
        </select>
        <label htmlFor="system-manager-clearance">인가등급</label>
        <select id="system-manager-clearance" value={clearanceLevel}
          onChange={event => setClearanceLevel(event.target.value as ManagerAssignment['clearanceLevel'])}>
          {Object.entries(gradeLabels).map(([grade, label]) => <option value={grade} key={grade}>{label}</option>)}
        </select>
        <button className={styles.button} type="submit">{saving ? '저장 중…' : '변경사항 저장'}</button>
      </fieldset>
      {feedback && <p role={feedback.error ? 'alert' : 'status'}
        className={feedback.error ? styles.formError : undefined}>{feedback.message}</p>}
    </form>
  )
}

function ManagerDirectory({ actorId, onSelfUpdated }: { actorId: number; onSelfUpdated: () => void }) {
  const [cursors, setCursors] = useState([0])
  const [page, setPage] = useState<ManagerListPage>()
  const [selection, setSelection] = useState<number>()
  const [error, setError] = useState('')
  const [attempt, setAttempt] = useState(0)
  const afterId = cursors[cursors.length - 1]

  useEffect(() => {
    const request = new AbortController()
    getSystemManagers(actorId, afterId, request.signal)
      .then(data => { if (!request.signal.aborted) setPage(data) })
      .catch(failure => {
        if (!request.signal.aborted) setError(requestError(failure, '담당자 목록을 불러오지 못했습니다.'))
      })
    return () => request.abort()
  }, [actorId, afterId, attempt])

  function goToPage(nextCursors: number[]) {
    setSelection(undefined)
    setPage(undefined)
    setError('')
    setCursors(nextCursors)
  }

  function showSaved(updated: ManagerAssignment) {
    if (updated.id === actorId) {
      onSelfUpdated()
      if (updated.title !== 'SYSTEM_ADMIN') {
        setPage(undefined)
        setSelection(undefined)
        setError('직책이 변경되어 시스템관리 접근 권한이 사라졌습니다.')
        return
      }
    }
    setPage(current => current && {
      ...current,
      managers: current.managers.map(manager => manager.id === updated.id ? updated : manager),
    })
  }

  if (error) {
    return (
      <>
        <p className={styles.formError} role="alert">{error}</p>
        <button className={styles.secondaryButton} type="button" onClick={() => {
          setError('')
          setAttempt(value => value + 1)
        }}>다시 시도</button>
      </>
    )
  }

  if (!page) return <p role="status">담당자 목록을 불러오는 중…</p>
  const selected = page.managers.find(manager => manager.id === selection)
  const nextAfterId = page.nextAfterId

  return (
    <div className={styles.workGrid}>
      <section className={styles.workTable} aria-label="담당자 목록">
        <div className={styles.tableScroll}>
          <table>
            <thead><tr><th scope="col">담당자</th><th scope="col">부서</th><th scope="col">직책</th><th scope="col">인가등급</th></tr></thead>
            <tbody>
              {page.managers.map(manager => (
                <tr key={manager.id} data-selected={manager.id === selection}>
                  <td><button type="button" aria-pressed={manager.id === selection}
                    onClick={() => setSelection(manager.id)}>#{manager.id} 수정</button></td>
                  <td>{manager.department}</td>
                  <td>{titleLabels[manager.title]}</td>
                  <td>{gradeLabels[manager.clearanceLevel]}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {page.managers.length === 0 && <p className={styles.empty}>표시할 담당자가 없습니다.</p>}
        {(cursors.length > 1 || nextAfterId !== null) && (
          <nav className={styles.tableHeading} aria-label="담당자 목록 페이지">
            <button type="button" className={styles.secondaryButton} disabled={cursors.length === 1}
              onClick={() => goToPage(cursors.slice(0, -1))}>이전</button>
            <span>{cursors.length} 페이지</span>
            <button type="button" className={styles.secondaryButton} disabled={nextAfterId === null}
              onClick={() => { if (nextAfterId !== null) goToPage([...cursors, nextAfterId]) }}>다음</button>
          </nav>
        )}
      </section>
      {selected && <AssignmentEditor key={selected.id} actorId={actorId} manager={selected} onSaved={showSaved} />}
    </div>
  )
}

export default function SystemManagersPage() {
  const { managerId } = useManager()
  const [profileVersion, setProfileVersion] = useState(0)

  return (
    <div className={`${styles.app} ${styles.managerApp}`}>
      <ManagerSidebar active="system-managers" />
      <div className={styles.managerBody}>
        <ManagerWorkHeader key={profileVersion} title="시스템관리" />
        <main id="manager-main" className={styles.managerMain}>
          <div className={styles.catalogHeading}><h1>담당자 관리</h1></div>
          <ManagerDirectory key={managerId} actorId={managerId} onSelfUpdated={() => setProfileVersion(value => value + 1)} />
        </main>
      </div>
    </div>
  )
}
