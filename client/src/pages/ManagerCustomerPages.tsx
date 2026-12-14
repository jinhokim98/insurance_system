import axios from 'axios'
import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLoaderData, useParams, useRevalidator, useSearchParams } from 'react-router-dom'
import { getAdminCustomer, type getCustomerSummaries, type CustomerDetail } from '../api/customers'
import ManagerSidebar from './ManagerSidebar'
import styles from './Products.module.css'

function CustomerWorkspace({ children }: { children: ReactNode }) {
  return (
    <div className={`${styles.app} ${styles.managerApp}`}>
      <ManagerSidebar active="customers" />
      <div className={styles.managerBody}>
        <header className={styles.managerHeader}><strong>보상관리 / 고객 조회</strong></header>
        <main id="manager-main" className={styles.managerMain}>{children}</main>
      </div>
    </div>
  )
}

export function ManagerCustomerListPage() {
  const { customers, page, hasNext } = useLoaderData<Awaited<ReturnType<typeof getCustomerSummaries>>>()

  return (
    <CustomerWorkspace>
      <div className={styles.catalogHeading}><h1>고객 조회</h1></div>
      <section className={styles.workTable} aria-label="고객 목록">
        {customers.length === 0 ? (
          <p className={styles.empty}>{page === 0 ? '등록된 고객이 없습니다.' : '이 페이지에 고객이 없습니다.'}</p>
        ) : (
          <div className={styles.tableScroll}>
            <table>
              <thead><tr><th scope="col">고객 번호</th><th scope="col">이름</th><th scope="col">상세</th></tr></thead>
              <tbody>
                {customers.map(customer => (
                  <tr key={customer.id}>
                    <td>#{customer.id}</td>
                    <td>{customer.name}</td>
                    <td>
                      <Link to={`${customer.id}?page=${page}`} aria-label={`${customer.name} 고객 상세 조회`}>상세 조회</Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {(page > 0 || hasNext) && (
          <nav className={styles.tableHeading} aria-label="고객 목록 페이지">
            {page > 0 && <Link className={styles.secondaryButton} to={`?page=${page - 1}`}>이전</Link>}
            <span>{page + 1} 페이지</span>
            {hasNext && <Link className={styles.secondaryButton} to={`?page=${page + 1}`}>다음</Link>}
          </nav>
        )}
      </section>
    </CustomerWorkspace>
  )
}

export function ManagerCustomerErrorPage() {
  const { revalidate, state } = useRevalidator()

  return (
    <CustomerWorkspace>
      <h1>고객 조회</h1>
      <p className={styles.formError} role="alert">고객 목록을 불러오지 못했습니다.</p>
      <button className={styles.secondaryButton} disabled={state !== 'idle'} onClick={() => void revalidate()}>
        다시 시도
      </button>
    </CustomerWorkspace>
  )
}

function CustomerDetail({ customerId }: { customerId: string }) {
  const [customer, setCustomer] = useState<CustomerDetail>()
  const [error, setError] = useState('')
  const [pending, setPending] = useState(false)
  const request = useRef<AbortController | null>(null)

  useEffect(() => () => request.current?.abort(), [])

  async function readCustomer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (request.current) return

    const form = event.currentTarget
    const credentials = new FormData(form)
    const username = String(credentials.get('username') ?? '').trim()
    const password = String(credentials.get('password') ?? '')
    if (!username || !password) return

    const controller = new AbortController()
    request.current = controller
    form.reset()
    setError('')
    setPending(true)
    try {
      const detail = await getAdminCustomer(customerId, { username, password }, controller.signal)
      if (!controller.signal.aborted) setCustomer(detail)
    } catch (error) {
      if (controller.signal.aborted) return
      const status = axios.isAxiosError(error) ? error.response?.status : undefined
      if (status === 401) setError('계정 또는 비밀번호를 확인해 주세요.')
      else if (status === 403) setError('고객 상세 정보를 열람할 권한이 없습니다.')
      else if (status === 404) setError('고객을 찾을 수 없습니다.')
      else setError('고객 상세 정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.')
    } finally {
      request.current = null
      if (!controller.signal.aborted) setPending(false)
    }
  }

  if (customer) {
    return (
      <section className={styles.workPanel} aria-label="고객 상세 정보">
        <dl className={styles.facts}>
          <div><dt>고객 번호</dt><dd>#{customer.id}</dd></div>
          <div><dt>이름</dt><dd>{customer.name}</dd></div>
          <div><dt>생년월일</dt><dd>{customer.birthDate}</dd></div>
          <div><dt>성별</dt><dd>{customer.gender === 'MALE' ? '남성' : '여성'}</dd></div>
          <div><dt>면허 발급일</dt><dd>{customer.licenseIssuedDate}</dd></div>
        </dl>
      </section>
    )
  }

  return (
    <form className={styles.workPanel} onSubmit={readCustomer} aria-busy={pending}>
      <fieldset className={styles.formFields} disabled={pending}>
        <legend>담당자 계정 확인</legend>
        <label htmlFor="customer-reviewer-username">계정</label>
        <input id="customer-reviewer-username" name="username" autoComplete="username" required />
        <label htmlFor="customer-reviewer-password">비밀번호</label>
        <input id="customer-reviewer-password" name="password" type="password" autoComplete="current-password" required />
        <button className={styles.button} type="submit">{pending ? '조회 중…' : '고객 상세 열람'}</button>
      </fieldset>
      {error && <p className={styles.formError} role="alert">{error}</p>}
    </form>
  )
}

export function ManagerCustomerDetailPage() {
  const { customerId = '' } = useParams()
  const [searchParams] = useSearchParams()

  return (
    <CustomerWorkspace>
      <div className={styles.catalogHeading}>
        <h1>고객 상세</h1>
        <Link className={styles.secondaryButton} to={`/manager/customers?${searchParams}`}>고객 목록</Link>
      </div>
      {/^[1-9]\d*$/.test(customerId)
        ? <CustomerDetail key={customerId} customerId={customerId} />
        : <p role="alert">고객 번호가 올바르지 않습니다.</p>}
    </CustomerWorkspace>
  )
}
