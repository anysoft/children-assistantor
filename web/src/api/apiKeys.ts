import {api} from './http'

export type ApiKeyScope = string

export interface ApiKeyScopeOption {
  allowedRoles?: string[]
  category: string
  effect: string
  accountOnly: boolean
  code: ApiKeyScope
  label: string
  description: string
}

export interface ApiKeyView {
  id: string
  name: string
  prefix: string
  scopes: ApiKeyScope[]
  accountWide: boolean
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
  accountWide: boolean
  childIds: string[]
  expiresInDays: number
}

export const apiKeysApi = {
  list: () => api<ApiKeyView[]>({url: '/api/v1/me/api-keys'}),
  scopes: () => api<ApiKeyScopeOption[]>({url: '/api/v1/me/api-keys/scopes'}),
  create: (data: CreateApiKeyRequest) => api<{apiKey: ApiKeyView; secret: string}>({url: '/api/v1/me/api-keys', method: 'POST', data}),
  updatePermissions: (id: string, data: Pick<CreateApiKeyRequest, 'scopes' | 'childIds' | 'accountWide'>) =>
    api<void>({url: `/api/v1/me/api-keys/${id}/permissions`, method: 'PUT', data}),
  revoke: (id: string) => api<void>({url: `/api/v1/me/api-keys/${id}`, method: 'DELETE'}),
}
