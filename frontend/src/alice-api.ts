import { getAuthorization } from './auth-api.ts'

interface AliceStatus {
  enabled: boolean
  linked: boolean
}

export async function requestAliceLink(method: 'GET' | 'POST' | 'DELETE', code?: string): Promise<AliceStatus> {
  const response = await fetch('/api/alice/link', {
    method,
    headers: { Authorization: getAuthorization() ?? '', 'Content-Type': 'application/json' },
    body: code === undefined ? undefined : JSON.stringify({ code }),
  })
  if (!response.ok) throw new Error(response.status === 400
    ? 'Проверьте код. Через пять минут запросите новый у Алисы.'
    : 'Не удалось получить данные подключения. Попробуйте ещё раз.')
  return response.json()
}
