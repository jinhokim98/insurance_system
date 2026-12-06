import { useState } from 'react'
import { Link, useLoaderData } from 'react-router-dom'
import type { getProducts } from '../api/products'
import styles from './Products.module.css'

export default function ProductListPage() {
  const products = useLoaderData<typeof getProducts>()
  const [query, setQuery] = useState('')
  const filtered = products.filter(product => `${product.name} ${product.description ?? ''}`.includes(query.trim()))
  return <>
    <section className={styles.hero}>
      <div><p className={styles.eyebrow}>쿠키보험 · 보험상품</p><h1>오늘의 안심이<br />내일의 일상이 되도록.</h1><p>나에게 필요한 보장을 살펴보고,<br />가입부터 보상까지 한곳에서 관리하세요.</p><a href="#product-catalog" className={styles.button}>나에게 맞는 보험 찾기 →</a></div>
      <div className={styles.heroGuide}><span className={styles.eyebrow}>MY INSURANCE</span><h2>보험이 필요할 때,<br />찾기 쉽고 이용하기 편하게.</h2><Link to="/contracts"><span>01　내 계약 확인·보험료 납입</span><span>↗</span></Link><Link to="/receipts/new"><span>02　사고 접수하기</span><span>↗</span></Link><Link to="/receipts"><span>03　보상 진행 현황 확인</span><span>↗</span></Link></div>
    </section>
    <section id="product-catalog" className={styles.catalogHeading}><div><p className={styles.eyebrow}>INSURANCE PRODUCTS</p><h2>내 생활에 맞는 보험</h2><p>보장 내용과 보험료를 확인하고 선택하세요.</p></div><label className={styles.search}>상품 검색<input type="search" placeholder="어떤 보험을 찾으세요?" value={query} onChange={event => setQuery(event.target.value)} /></label></section>
    <p className={styles.count}>전체 <strong>{filtered.length.toLocaleString('ko-KR')}</strong>개 상품</p>
    {!filtered.length ? <div className={styles.state}><h2>표시할 보험 상품이 없습니다.</h2><p>검색어를 확인하거나 나중에 다시 방문해 주세요.</p></div> : <ul className={styles.grid}>{filtered.map(product => <li key={product.id} className={styles.card}>
      <p className={styles.eyebrow}>쿠키보험</p><h2><Link to={`/products/${product.id}`}>{product.name}</Link></h2><p className={styles.summary}>{product.description || '등록된 상품 설명이 없습니다.'}</p>
      <dl className={styles.facts}><div><dt>보장 한도</dt><dd>{product.coverageLimit.toLocaleString('ko-KR')}원</dd></div><div><dt>보험료 (고정)</dt><dd>{product.premium.toLocaleString('ko-KR')}원</dd></div><div><dt>보장 기간</dt><dd>{product.coveragePeriodDays.toLocaleString('ko-KR')}일</dd></div></dl>
      <Link className={styles.button} to={`/products/${product.id}`} aria-label={`${product.name} 보장내용 확인`}>보장내용 확인 →</Link>
    </li>)}</ul>}
    <section className={styles.serviceGuide}><h2>보상서비스 이용 안내</h2><ol><li><strong>01 사고 접수</strong><p>계약을 선택하고 사고 내용을 알려주세요.</p></li><li><strong>02 보상 심사</strong><p>담당자가 접수 내용과 보장 여부를 확인합니다.</p></li><li><strong>03 결과 확인</strong><p>내 접수에서 심사 및 지급 상태를 확인하세요.</p></li></ol><Link to="/receipts">나의 보상 진행 현황 확인 →</Link></section>
  </>
}
