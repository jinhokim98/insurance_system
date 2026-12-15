import axios from 'axios'
import { useEffect, useId, useState, type FormEvent } from 'react'
import { getManagerProfile, type ManagerProfile } from '../api/managers'
import { useManager } from '../contexts/ManagerContext'
import styles from './Products.module.css'

const gradeLabels = { GRADE_1: '1급', GRADE_2: '2급', GRADE_3: '3급' }

function ManagerSelection({ managerId, onChange }: { managerId: number; onChange: (id: number) => void }) {
  const fieldId = useId()
  const [draft, setDraft] = useState(String(managerId))
  const [profile, setProfile] = useState<ManagerProfile>()
  const [error, setError] = useState('')

  useEffect(() => {
    const request = new AbortController()
    getManagerProfile(managerId, request.signal)
      .then(data => { if (!request.signal.aborted) setProfile(data) })
      .catch(failure => {
        if (request.signal.aborted) return
        const missing = axios.isAxiosError(failure) && failure.response?.status === 404
        setError(missing ? '등록된 업무자가 없습니다.' : '업무자 정보를 불러오지 못했습니다.')
      })
    return () => request.abort()
  }, [managerId])

  function selectManager(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const id = Number(draft)
    if (Number.isSafeInteger(id) && id > 0) onChange(id)
  }

  return (
    <div className={styles.managerSelection}>
      <form onSubmit={selectManager}>
        <label htmlFor={fieldId}>현재 업무자</label>
        <input id={fieldId} type="number" min="1" step="1" required value={draft}
          onChange={event => setDraft(event.target.value)} />
        <button type="submit">업무함 열기</button>
      </form>
      <div className={styles.managerProfile} role="status">
        {profile ? (
          <>#{managerId} · 직책 <strong>{profile.title}</strong> · 인가등급 <strong>{gradeLabels[profile.clearanceLevel]}</strong></>
        ) : (
          <>{error || '업무자 정보를 불러오는 중…'}</>
        )}
      </div>
    </div>
  )
}

export default function ManagerWorkHeader({ title }: { title: string }) {
  const { managerId, setManagerId } = useManager()

  return (
    <header className={styles.managerHeader}>
      <strong>보상관리 / {title}</strong>
      <ManagerSelection key={managerId} managerId={managerId} onChange={setManagerId} />
    </header>
  )
}
