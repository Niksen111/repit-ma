import { requestAliceLink } from './alice-api.ts'

export async function setupAlice(anchor: Element): Promise<void> {
  const panel = document.createElement('section')
  panel.className = 'alice-link'
  anchor.before(panel)
  const message = document.createElement('p')
  message.setAttribute('role', 'status')
  message.className = 'status'

  async function update(method: 'GET' | 'POST' | 'DELETE', code?: string) {
    const button = panel.querySelector('button')
    if (button) button.disabled = true
    message.textContent = ''
    try {
      const { enabled, linked } = await requestAliceLink(method, code)
      if (!enabled && !linked) return panel.remove()
      panel.innerHTML = `<h2>Алиса</h2>
        <p>Любой человек рядом с колонкой сможет узнать время уроков, имена и ники учеников.</p>
        ${linked
          ? `<p>${enabled ? 'Аккаунт подключён. Скажите «Алиса, спроси у Расписания Маши, какие уроки завтра».' : 'Навык временно недоступен. Привязка сохранена.'}</p><button class="secondary-button" type="button">Отключить Алису</button>`
          : `<form class="profile-form"><p>Скажите «Алиса, запусти навык Расписание Маши». Введите код со своей колонки в течение пяти минут.</p>
            <label>Код Алисы<input name="code" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" required autocomplete="one-time-code"></label>
            <button type="submit" class="primary-button">Подключить Алису</button></form>`}`
      if (linked) panel.querySelector('button')!.onclick = () => void update('DELETE')
      else panel.querySelector('form')!.onsubmit = event => {
        event.preventDefault()
        void update('POST', panel.querySelector('input')!.value)
      }
    } catch (error) {
      message.textContent = error instanceof Error ? error.message : 'Ошибка подключения Алисы'
      if (button) button.disabled = false
    }
    panel.append(message)
  }
  await update('GET')
}
