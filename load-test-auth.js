import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

const productsLatency = new Trend('products_latency');
const cartLatency = new Trend('cart_latency');
const endpointErrors = new Rate('endpoint_errors');

export const options = {
  vus: Number(__ENV.VUS || 1),
  duration: __ENV.DURATION || '30s',

  thresholds: {
    checks: ['rate==1'],
    http_req_failed: ['rate==0'],
    endpoint_errors: ['rate==0'],
  },
};

// Login once. The returned JWT is shared by all VUs.
export function setup() {
  const email = __ENV.LOGIN_EMAIL;
  const password = __ENV.LOGIN_PASSWORD;

  if (!email || !password) {
    throw new Error('LOGIN_EMAIL and LOGIN_PASSWORD are required');
  }

  const loginRes = http.post(
    `${BASE_URL}/users/login`,
    JSON.stringify({ email, password }),
    {
      headers: { 'Content-Type': 'application/json' },
      tags: { name: 'POST /users/login' },
    }
  );

  const loginOk = check(loginRes, {
    'Login returns HTTP 200': (r) => r.status === 200,
    'Login returns success true': (r) => {
      try {
        return r.json('success') === true;
      } catch (_) {
        return false;
      }
    },
    'Login returns JWT token': (r) => {
      try {
        return typeof r.json('data.token') === 'string' &&
          r.json('data.token').length > 0;
      } catch (_) {
        return false;
      }
    },
  });

  if (!loginOk) {
    throw new Error(
      `Login failed. HTTP status: ${loginRes.status}. Check credentials and backend logs.`
    );
  }

  return { token: loginRes.json('data.token') };
}

export default function (data) {
  const headers = {
    Authorization: `Bearer ${data.token}`,
    'Content-Type': 'application/json',
  };

  // Public products endpoint
  const productsRes = http.get(`${BASE_URL}/products`, {
    headers,
    tags: { name: 'GET /products' },
  });

  productsLatency.add(productsRes.timings.duration);

  const productsOk = check(productsRes, {
    'Products returns HTTP 200': (r) => r.status === 200,
    'Products response success true': (r) => {
      try {
        return r.json('success') === true;
      } catch (_) {
        return false;
      }
    },
  });

  endpointErrors.add(!productsOk);

  // Authenticated cart endpoint
  const cartRes = http.get(`${BASE_URL}/cart`, {
    headers,
    tags: { name: 'GET /cart' },
  });

  cartLatency.add(cartRes.timings.duration);

  const cartOk = check(cartRes, {
    'Cart returns HTTP 200': (r) => r.status === 200,
    'Cart response success true': (r) => {
      try {
        return r.json('success') === true;
      } catch (_) {
        return false;
      }
    },
  });

  endpointErrors.add(!cartOk);

  sleep(1);
}

// Export metrics only. Never serialize setup_data because it contains the JWT.
export function handleSummary(data) {
  return {
    'k6-summary-25vu.json': JSON.stringify(
      { metrics: data.metrics },
      null,
      2
    ),
  };
}
