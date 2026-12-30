// k6 load test. Run: docker run --rm -i --network host -e BASE=http://localhost:8080 -e KEY= grafana/k6 run - < infra/loadtest.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  vus: 5,
  duration: '1m',
  thresholds: { http_req_duration: ['p(95)<8000'], http_req_failed: ['rate<0.05'] },
};

const questions = [
  'How do I export my highlights?',
  'How much does Pro cost?',
  'What does error PW-1042 mean?',
  'How many devices can I use on the Free plan?',
  'How long is a Team invitation valid?',
];

export default function () {
  const q = questions[Math.floor(Math.random() * questions.length)];
  const headers = { 'Content-Type': 'application/json' };
  if (__ENV.KEY) headers['X-Api-Key'] = __ENV.KEY;
  const res = http.post(`${__ENV.BASE}/api/ask`,
    JSON.stringify({ conversationId: `load-${__VU}-${__ITER}`, question: q }), { headers });
  check(res, { 'status 200': (r) => r.status === 200 });
  sleep(1);
}