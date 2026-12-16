import { requestAliceLink } from './alice-api.ts'
import { getTeachers } from './auth-api.ts'

export async function setupAlice(anchor: Element): Promise<void> {
  if (!anchor.isConnected) return
  const panel = document.createElement('section')
  panel.className = 'alice-link'
  panel.innerHTML = `<h2>Алиса</h2>
    <div class="profile-form">
      <label>Преподаватель<select disabled><option value="">Выберите преподавателя</option></select></label>
    </div>
    <div class="alice-controls"></div>
    <p class="status" role="status"></p>`
  anchor.before(panel)
  const select = panel.querySelector('select')!
  const controls = panel.querySelector<HTMLElement>('.alice-controls')!
  const message = panel.querySelector<HTMLElement>('.status')!

  try {
    const teachers = await getTeachers()
    for (const teacher of teachers) {
      const label = teacher.name?.trim() ? `${teacher.name} (${teacher.username})` : teacher.username
      select.add(new Option(label, String(teacher.id)))
    }
    if (!teachers.length) {
      message.textContent = 'Нет аккаунтов преподавателей.'
      return
    }
    select.disabled = false
  } catch {
    message.textContent = 'Не удалось загрузить список преподавателей.'
    return
  }

  select.onchange = () => {
    controls.replaceChildren()
    message.textContent = ''
    if (select.value) void update(Number(select.value), 'GET')
  }

  async function update(teacherId: number, method: 'GET' | 'POST' | 'DELETE', code?: string) {
    const button = controls.querySelector('button')
    if (button) button.disabled = true
    select.disabled = true
    message.textContent = ''
    try {
      const { enabled, linked } = await requestAliceLink(teacherId, method, code)
      if (!enabled && !linked) {
        message.textContent = 'Навык не настроен на сервере.'
        return
      }
      if (linked) {
        controls.innerHTML = `<p>${enabled ? 'Расписание преподавателя подключено к Алисе.' : 'Навык временно недоступен. Привязка сохранена.'}</p>
          <button class="secondary-button" type="button">Отключить Алису</button>`
        controls.querySelector('button')!.onclick = () => void update(teacherId, 'DELETE')
      } else {
        controls.innerHTML = `<form class="profile-form">
          <p>Скажите «Алиса, запусти навык Расписание Маши». Код действует пять минут.</p>
          <p>Все рядом с колонкой смогут услышать время уроков, имена и ники учеников.</p>
          <label>Код Алисы<input name="code" inputmode="numeric" pattern="[0-9]{8}" maxlength="8" required autocomplete="one-time-code"></label>
          <button type="submit" class="primary-button">Подключить Алису</button></form>`
        controls.querySelector('form')!.onsubmit = event => {
          event.preventDefault()
          void update(teacherId, 'POST', controls.querySelector('input')!.value)
        }
      }
      if (method === 'DELETE') message.textContent = 'Алиса отключена.'
    } catch (error) {
      message.textContent = error instanceof Error ? error.message : 'Ошибка подключения Алисы'
    } finally {
      select.disabled = false
      if (button) button.disabled = false
    }
  }
}
