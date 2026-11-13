import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useNavigation, useNavigate, useLocation } from 'react-router-dom'
import { getCustomers, type Customer } from '../api/customers'
import styles from './Products.module.css'

export interface CustomerSelection { customerId: number; customerName: string; selectCustomer: (id: number) => void }

export default function ProductLayout() {
  const navigation = useNavigation()
  const navigate = useNavigate()
  const location = useLocation()
  const [customerId, setCustomerId] = useState(() => {
    try {
      const saved = Number(localStorage.getItem('selectedCustomerId'))
      return [1, 2, 3].includes(saved) ? saved : 1
    } catch { return 1 }
  })
  const [open, setOpen] = useState(false)
  const [customers, setCustomers] = useState<Customer[]>([])
  const [customerError, setCustomerError] = useState(false)
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    getCustomers(controller.signal).then(data => {
      setCustomers(data)
      setCustomerError(false)
    }).catch(() => { if (!controller.signal.aborted) setCustomerError(true) })
    return () => controller.abort()
  }, [attempt])
  const customerName = customers.find(customer => customer.id === customerId)?.name || `고객 ${customerId}`
  const loading = navigation.state === 'loading'

  function selectCustomer(id: number) {
    setCustomerId(id)
    try { localStorage.setItem('selectedCustomerId', String(id)) } catch { /* Selection still works without storage. */ }
    setOpen(false)
    if (/^\/receipts\/\d+$/.test(location.pathname)) navigate("/receipts")
  }

  return (
    <div className={styles.app}>
      <a href="#main-content" className={styles.skipLink}>본문 바로가기</a>
      <div className={styles.utility}><span>일상을 지키는 든든한 선택</span><Link to="/manager">담당자 업무시스템 ↗</Link></div>
      <header className={styles.header}>
        <Link to="/products" className={styles.brand}><span className={styles.brandMark}>H</span> 한결보험</Link>
        <div className={styles.headerActions}>
          <nav aria-label="주 메뉴" className={styles.nav}>
            <NavLink to="/products">보험상품</NavLink>
            <NavLink to="/contracts">계약조회·납입</NavLink>
            <NavLink to="/receipts">보상서비스</NavLink>
          </nav>
          <div className={styles.profile} onKeyDown={event => { if (event.key === 'Escape') setOpen(false) }} onBlur={event => { if (!event.currentTarget.contains(event.relatedTarget)) setOpen(false) }}>
            <button type="button" className={styles.profileButton} aria-expanded={open} aria-controls="profile-panel" onClick={() => setOpen(!open)}>프로필 · {customerName} ▾</button>
            {open && <div id="profile-panel" className={styles.profilePanel}>
              <p>조회할 고객 선택</p>
              {[1, 2, 3].map(id => <button type="button" key={id} aria-pressed={id === customerId} onClick={() => selectCustomer(id)}>
                {customers.find(customer => customer.id === id)?.name || `고객 ${id}`} <span>#{id}{id === customerId ? ' · 선택됨' : ''}</span>
              </button>)}
              {customerError && <div role="status">고객 이름을 불러오지 못했습니다.<button type="button" onClick={() => setAttempt(value => value + 1)}>다시 시도</button></div>}
            </div>}
          </div>
        </div>
      </header>
      <main id="main-content" className={styles.main} aria-busy={loading}>
        {loading && <p role="status" className={styles.loading}>불러오는 중입니다…</p>}
        <Outlet context={{ customerId, customerName, selectCustomer } satisfies CustomerSelection} />
      </main>
      <footer className={styles.footer}><strong>한결보험</strong><p>보험상품 안내 · 계약 관리 · 사고 접수 및 보상</p><small>보험 업무 흐름을 구현한 학습용 프로젝트입니다. 실제 보험 가입 및 지급은 이루어지지 않습니다.</small></footer>
    </div>
  )
}
