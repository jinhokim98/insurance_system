import { createContext, useContext, useState, type ReactNode } from 'react'

interface ManagerContextValue {
  managerId: number
  setManagerId: (managerId: number) => void
}

const ManagerContext = createContext<ManagerContextValue | null>(null)

export function ManagerProvider({ children }: { children: ReactNode }) {
  const [managerId, setManagerId] = useState(2)
  return <ManagerContext.Provider value={{ managerId, setManagerId }}>{children}</ManagerContext.Provider>
}

export function useManager() {
  const value = useContext(ManagerContext)
  if (!value) throw new Error('useManager must be used within ManagerProvider')
  return value
}
