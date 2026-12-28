const STATUS = {
  PENDING: ['En attente', 'warning'],
  ACCEPTED: ['Acceptée', 'info'],
  PREPARING: ['En préparation', 'info'],
  READY: ['Prête', 'success'],
  DELIVERY_ASSIGNED: ['Livreur assigné', 'info'],
  DELIVERED: ['Livrée', 'success'],
  REJECTED: ['Refusée', 'danger'],
  CANCELLED: ['Annulée', 'danger'],
  ASSIGNED: ['À récupérer', 'info'],
  PICKED_UP: ['Récupérée', 'warning'],
  ACTIVE: ['Actif', 'success'],
  DESACTIVE: ['Désactivé', 'danger'],
  INDISPONIBLE: ['Indisponible', 'muted'],
}

export function statusMeta(status) {
  return STATUS[status] || [String(status || 'Inconnu').replaceAll('_', ' '), 'muted']
}

export function formatMoney(value) {
  return `${Number(value || 0).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DT`
}
