import { Link } from 'react-router-dom'
import styles from './Products.module.css'

export default function ManagerSidebar({ active }: { active: 'claims' | 'approvals' | 'customers' | 'customer-audits' | 'system-managers' }) {
  return <aside className={styles.sidebar}>
    <Link className={styles.brand} to="/products"><span className={styles.brandMark}>C</span> 쿠키보험</Link>
    <p>보상 업무시스템</p>
    <nav aria-label="담당자 메뉴">
      <Link to="/manager" aria-current={active === 'claims' ? 'page' : undefined}>접수·심사 관리</Link>
      <Link to="/manager/approval-lines" aria-current={active === 'approvals' ? 'page' : undefined}>내 결재함</Link>
      <Link to="/manager/customers" aria-current={active === 'customers' ? 'page' : undefined}>고객 조회</Link>
      <Link to="/manager/customer-access-audits" aria-current={active === 'customer-audits' ? 'page' : undefined}>고객정보 열람내역 조회</Link>
      <Link to="/manager/system/managers" aria-current={active === 'system-managers' ? 'page' : undefined}>시스템관리</Link>
      <Link to="/products">고객 서비스로 이동 ↗</Link>
    </nav>
  </aside>
}
