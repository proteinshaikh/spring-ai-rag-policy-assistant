// The ids match the [data-theme] blocks in colours.css. '' is the default pair in :root.
export const THEMES = [
  { id: '', name: 'Spring leaves' },
  { id: 'blossom', name: 'Cherry blossom' },
  { id: 'sea', name: 'Clear water' },
  { id: 'gold', name: 'Golden flower' },
  { id: 'wisteria', name: 'Wisteria' },
  { id: 'sunset', name: 'Sunset' },
]

// The small script in index.html and learn.html sets the saved theme before the first paint.
export function currentTheme() {
  const id = document.documentElement.dataset.theme
  return THEMES.some((theme) => theme.id === id) ? id! : ''
}

export function saveTheme(id: string) {
  document.documentElement.dataset.theme = id
  try {
    localStorage.setItem('theme', id)
  } catch {
    // Storage can be blocked. The theme then lasts until the page closes.
  }
}
