import ManagerPage from './pages/ManagerPage'
import SystemManagersPage from './pages/SystemManagersPage'
import ManagerCustomerAccessAuditPage from './pages/ManagerCustomerAccessAuditPage'
import { getReceipt } from './api/receipts'
import ReceiptListPage from './pages/ReceiptListPage'
import ReceiptDetailPage from './pages/ReceiptDetailPage'
import ReceiptCreatePage from './pages/ReceiptCreatePage'
import ReceiptErrorPage from './pages/ReceiptErrorPage'
import { createBrowserRouter, redirect } from 'react-router-dom'
import { getProduct, getProducts } from './api/products'
import { getContract } from './api/contracts'
import ContractDetailPage from './pages/ContractDetailPage'
import ContractErrorPage from './pages/ContractErrorPage'
import ContractsPage from './pages/ContractsPage'
import ProductLayout from './pages/ProductLayout'
import ProductListPage from './pages/ProductListPage'
import ProductDetailPage from './pages/ProductDetailPage'
import ProductErrorPage from './pages/ProductErrorPage'
import { getCustomerSummaries } from './api/customers'
import { ManagerCustomerDetailPage, ManagerCustomerErrorPage, ManagerCustomerListPage } from './pages/ManagerCustomerPages'
import { ApprovalDetailPage, ApprovalListPage } from './pages/ApprovalPages'

export const router = createBrowserRouter([
  { path: "/manager", Component: ManagerPage },
  { path: '/manager/system/managers', Component: SystemManagersPage },
  { path: '/manager/customer-access-audits', Component: ManagerCustomerAccessAuditPage },
  { path: "/manager/approval-lines", Component: ApprovalListPage },
  { path: "/manager/approval-requests/:approvalRequestId", Component: ApprovalDetailPage },
  {
    path: '/manager/customers',
    Component: ManagerCustomerListPage,
    loader: ({ request }) => {
      const page = Number(new URL(request.url).searchParams.get('page') ?? '0')
      return getCustomerSummaries(request.signal, Number.isInteger(page) && page >= 0 && page <= 2147483647 ? page : 0)
    },
    ErrorBoundary: ManagerCustomerErrorPage,
    HydrateFallback: () => <p role="status">고객 목록을 불러오는 중입니다…</p>,
  },
  { path: '/manager/customers/:customerId', Component: ManagerCustomerDetailPage },
  {
    path: '/',
    Component: ProductLayout,
    children: [
      { index: true, loader: () => redirect('/products') },
      {
        path: 'products',
        Component: ProductListPage,
        loader: ({ request }) => getProducts(request.signal),
        ErrorBoundary: ProductErrorPage,
        HydrateFallback: () => <p role="status">상품을 불러오는 중입니다…</p>,
      },
      {
        path: 'products/:productId',
        Component: ProductDetailPage,
        loader: ({ params, request }) => {
          const id = params.productId ?? ''
          if (!/^[1-9]\d*$/.test(id)) {
            throw new Response('상품을 찾을 수 없습니다.', { status: 404 })
          }
          return getProduct(id, request.signal)
        },
        ErrorBoundary: ProductErrorPage,
        HydrateFallback: () => <p role="status">상품을 불러오는 중입니다…</p>,
      },
      {
        path: 'contracts/:contractId',
        Component: ContractDetailPage,
        loader: ({ params, request }) => {
          const id = params.contractId ?? ''
          if (!/^[1-9]\d*$/.test(id)) throw new Response('계약을 찾을 수 없습니다.', { status: 404 })
          return getContract(id, request.signal)
        },
        ErrorBoundary: ContractErrorPage,
        HydrateFallback: () => <p role="status">계약을 불러오는 중입니다…</p>,
      },
      { path: 'contracts', Component: ContractsPage },
      { path: 'receipts', Component: ReceiptListPage },
      { path: 'receipts/new', Component: ReceiptCreatePage },
      {
        path: 'receipts/:receiptId', Component: ReceiptDetailPage,
        loader: ({ params, request }) => {
          const id = params.receiptId ?? ''
          if (!/^[1-9]\d*$/.test(id)) throw new Response('접수를 찾을 수 없습니다.', { status: 404 })
          return getReceipt(id, request.signal)
        },
        ErrorBoundary: ReceiptErrorPage,
        HydrateFallback: () => <p role="status">접수를 불러오는 중입니다…</p>,
      },
      { path: '*', Component: ProductErrorPage },
    ],
  },
])
