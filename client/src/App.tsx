import { RouterProvider } from 'react-router-dom'
import { router } from './router'
import { ManagerProvider } from './contexts/ManagerContext'

export default function App() {
  return <ManagerProvider><RouterProvider router={router} /></ManagerProvider>
}
