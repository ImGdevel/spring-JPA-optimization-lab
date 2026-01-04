import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const LIMIT = __ENV.LIMIT || 50;

export let options = {
  vus: __ENV.VUS ? Number(__ENV.VUS) : 20,
  duration: __ENV.DURATION || '1m',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<300'],
  },
};

export default function () {
  let res = http.get(`${BASE_URL}/api/benchmark/orders/paging?limit=${LIMIT}`);
  check(res, { 'status is 200': (r) => r.status === 200 });

  let res2 = http.get(`${BASE_URL}/api/benchmark/orders/hot-window?limit=${LIMIT}`);
  check(res2, { 'status is 200': (r) => r.status === 200 });

  sleep(1);
}
