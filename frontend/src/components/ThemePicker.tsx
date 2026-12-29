import { useState } from 'react'
import { currentTheme, saveTheme, THEMES } from '../theme'

export function ThemePicker() {
  const [selected, setSelected] = useState(currentTheme)

  function choose(id: string) {
    setSelected(id)
    saveTheme(id)
  }

  return (
    <fieldset className="themes">
      <legend>Pick your colours</legend>
      {THEMES.map(({ id, name }) => (
        // data-theme gives each label its own pair, so the circle shows that theme's colours.
        <label key={id} data-theme={id || 'leaves'} title={name}>
          <input type="radio" name="theme" checked={id === selected} onChange={() => choose(id)} />
          <span className="visually-hidden">{name}</span>
        </label>
      ))}
      <span className="theme-name" aria-hidden="true">
        {THEMES.find(({ id }) => id === selected)?.name}
      </span>
    </fieldset>
  )
}
