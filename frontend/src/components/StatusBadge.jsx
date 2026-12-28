import { statusMeta } from './status'

export default function StatusBadge({ status }) {
  const [label, tone] = statusMeta(status)
  return <span className={`status-badge status-${tone}`}>{label}</span>
}
