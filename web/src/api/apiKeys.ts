import {api} from './http'

export type ApiKeyScope = 'CHILD_READ' | 'DAILY_READ' | 'DAILY_WRITE' | 'GROWTH_READ' | 'GROWTH_WRITE' | 'TASK_READ' | 'TASK_WRITE' | 'ALERT_READ' | 'ALERT_WRITE' | 'COURSE_READ'

export interface ApiKeyScopeOption {
  code: ApiKeyScope
  label: string
  description: string
}

export interface ApiKeyView {
  id: string
  name: string
  prefix: string
  scopes: ApiKeyScope[]
  childIds: string[]
  expiresAt: string
  createdAt: string
  lastUsedAt: string | null
  lastUsedIp: string | null
  revokedAt: string | null
  status: 'ACTIVE' | 'EXPIRED' | 'REVOKED'
}

export interface CreateApiKeyRequest {
  name: string
  scopes: ApiKeyScope[]
  childIds: string[]
  expiresInDays: number
}

export const apiKeysApi = {
  list: () => api<ApiKeyView[]>({url: '/api/v1/me/api-keys'}),
  scopes: () => api<ApiKeyScopeOption[]>({url: '/api/v1/me/api-keys/scopes'}),
  create: (data: CreateApiKeyRequest) => api<{apiKey: ApiKeyView; secret: string}>({url: '/api/v1/me/api-keys', method: 'POST', data}),
  revoke: (id: string) => api<void>({url: `/api/v1/me/api-keys/${id}`, method: 'DELETE'}),
}
