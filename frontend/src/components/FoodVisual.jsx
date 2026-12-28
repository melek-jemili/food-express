const EMOJI = {
  pizza: '🍕', burger: '🍔', burgerie: '🍔', sushi: '🍣', salade: '🥗',
  dessert: '🍰', cafe: '☕', café: '☕', boisson: '🧋', tacos: '🌮',
  pasta: '🍝', pâtes: '🍝', poulet: '🍗', seafood: '🦐', poisson: '🐟',
}

function colorFor(value) {
  let hash = 0
  for (const char of String(value || 'FoodExpress')) hash = (hash * 31 + char.charCodeAt(0)) | 0
  const hue = Math.abs(hash) % 360
  return `linear-gradient(135deg, hsl(${hue} 72% 77%), hsl(${(hue + 36) % 360} 78% 58%))`
}

export default function FoodVisual({ name, category, className = '' }) {
  const source = `${category || ''} ${name || ''}`.toLocaleLowerCase('fr')
  const emoji = Object.entries(EMOJI).find(([key]) => source.includes(key))?.[1] || '🍽️'
  return (
    <div className={`food-visual ${className}`} style={{ background: colorFor(name || category) }} aria-hidden="true">
      <span>{emoji}</span>
      <i />
      <i />
    </div>
  )
}
