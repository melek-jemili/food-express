// Test de charge : k6 run -e BASE_URL=http://foodexpress.local k8s/loadtest/k6.js
// ATTENTION : cree de vraies commandes (compte client1). Lancer d'abord le script de seed des restaurants.
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [{ duration: '1m', target: 20 }, { duration: '3m', target: 50 }, { duration: '1m', target: 0 }],
  thresholds: { http_req_failed: ['rate<0.05'] },
};
const BASE = __ENV.BASE_URL || 'http://foodexpress.local';
const JSON_H = { 'Content-Type': 'application/json' };

export function setup() {
  const r = http.post(`${BASE}/api/auth/login`, JSON.stringify({ email: 'client1@foodexpress.test', password: 'password' }), { headers: JSON_H });
  return { token: r.json('accessToken') };
}

export default function (data) {
  const h = { headers: { ...JSON_H, Authorization: `Bearer ${data.token}` } };
  const list = http.get(`${BASE}/api/restaurants`, h);
  check(list, { 'restaurants 200': (r) => r.status === 200 });
  const restaurants = list.json();
  if (restaurants.length) {
    const r0 = restaurants[0];
    const detail = http.get(`${BASE}/api/restaurants/${r0.id}`, h);
    const dishes = detail.json('dishes') || [];
    if (dishes.length && Math.random() < 0.3) {
      http.post(`${BASE}/api/orders`, JSON.stringify({ restaurantId: r0.id, deliveryAddress: 'Test charge', items: [{ dishId: dishes[0].id, quantity: 1 }] }), h);
    }
  }
  http.get(`${BASE}/api/orders/my-orders`, h);
  sleep(1);
}
