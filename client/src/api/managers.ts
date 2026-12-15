import axios from 'axios'

const api = axios.create({ baseURL: '/api/managers', timeout: 10000 })

export interface ManagerProfile {
  title: string
  clearanceLevel: 'GRADE_1' | 'GRADE_2' | 'GRADE_3'
}

export async function getManagerProfile(managerId: number, signal: AbortSignal) {
  const { data } = await api.get<ManagerProfile>(`/${managerId}/profile`, { signal })
  return data
}
