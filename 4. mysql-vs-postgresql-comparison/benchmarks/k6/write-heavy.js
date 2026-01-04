import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export let options = {
  vus: __ENV.VUS ? Number(__ENV.VUS) : 10,
  duration: __ENV.DURATION || '1m',
  thresholds: {
    http_req_failed: ['rate<0.02'],
    http_req_duration: ['p(95)<500'],
  },
};

export default function () {
  // optimistic lock endpoint
  let res = http.get(`${BASE_URL}/api/benchmark/locks/optimistic`);
  check(res, { 'opt lock 200': (r) => r.status === 200 });

  // pessimistic lock endpoint
  let res2 = http.get(`${BASE_URL}/api/benchmark/locks/pessimistic`);
  check(res2, { 'pes lock 200': (r) => r.status === 200 });

  sleep(1);
}
