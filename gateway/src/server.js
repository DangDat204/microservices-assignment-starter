const express = require('express');
const cors = require('cors');
const { createProxyMiddleware } = require('http-proxy-middleware');

const app = express();

const PORT = process.env.PORT || 8080;
const AUTH_SERVICE_URL = process.env.AUTH_SERVICE_URL || 'http://localhost:8081';
const AUTH_SERVICE_FALLBACK_URL = process.env.AUTH_SERVICE_FALLBACK_URL || 'http://host.docker.internal:8081';
const BOARD_SERVICE_URL = process.env.BOARD_SERVICE_URL || 'http://localhost:8082';
const BOARD_SERVICE_FALLBACK_URL = process.env.BOARD_SERVICE_FALLBACK_URL || 'http://host.docker.internal:8082';
const TASK_SERVICE_URL = process.env.TASK_SERVICE_URL || 'http://localhost:8083';
const TASK_SERVICE_FALLBACK_URL = process.env.TASK_SERVICE_FALLBACK_URL || 'http://host.docker.internal:8083';
const QUERY_SERVICE_URL = process.env.QUERY_SERVICE_URL || 'http://localhost:8084';
const QUERY_SERVICE_FALLBACK_URL = process.env.QUERY_SERVICE_FALLBACK_URL || 'http://host.docker.internal:8084';
const AI_SERVICE_URL = process.env.AI_SERVICE_URL || 'http://localhost:8085';
const AI_SERVICE_FALLBACK_URL = process.env.AI_SERVICE_FALLBACK_URL || 'http://host.docker.internal:8085';

const PROTECTED_PREFIXES = ['/api/boards', '/api/tasks', '/api/query'];

app.use(cors());

app.get('/health', (_req, res) => {
  res.status(200).json({ status: 'ok', service: 'gateway' });
});

function isProtectedPath(path) {
  return PROTECTED_PREFIXES.some((prefix) => path.startsWith(prefix));
}

function toUrlList(...urls) {
  return [...new Set(urls.filter(Boolean))];
}

const AUTH_UPSTREAMS = toUrlList(AUTH_SERVICE_URL, AUTH_SERVICE_FALLBACK_URL);
const BOARD_UPSTREAMS = toUrlList(BOARD_SERVICE_URL, BOARD_SERVICE_FALLBACK_URL);
const TASK_UPSTREAMS = toUrlList(TASK_SERVICE_URL, TASK_SERVICE_FALLBACK_URL);
const QUERY_UPSTREAMS = toUrlList(QUERY_SERVICE_URL, QUERY_SERVICE_FALLBACK_URL);
const AI_UPSTREAMS = toUrlList(AI_SERVICE_URL, AI_SERVICE_FALLBACK_URL);

async function validateToken(authorization) {
  for (const url of AUTH_UPSTREAMS) {
    try {
      const response = await fetch(`${url}/api/auth/validate`, {
        method: 'GET',
        headers: {
          Authorization: authorization
        }
      });

      if (response.ok) {
        return true;
      }
    } catch (_err) {
      // Try next auth upstream.
    }
  }

  return false;
}

async function withReachableUpstream(req, res, next, upstreams) {
  for (const url of upstreams) {
    try {
      const health = await fetch(`${url}/health`, { method: 'GET' });
      if (health.ok || health.status < 500) {
        req.upstreamTarget = url;
        return next();
      }

      const actuatorHealth = await fetch(`${url}/actuator/health`, { method: 'GET' });
      if (actuatorHealth.ok || actuatorHealth.status < 500) {
        req.upstreamTarget = url;
        return next();
      }
    } catch (_err) {
      // Try next upstream.
    }
  }

  req.upstreamTarget = upstreams[0];
  return next();
}

app.use(async (req, res, next) => {
  if (!isProtectedPath(req.path)) {
    return next();
  }

  const authorization = req.headers.authorization;
  if (!authorization || !authorization.startsWith('Bearer ')) {
    return res.status(401).json({ success: false, message: 'Missing or invalid Authorization header' });
  }

  try {
    const isValid = await validateToken(authorization);
    if (!isValid) {
      return res.status(503).json({ success: false, message: 'Auth service unavailable' });
    }

    return next();
  } catch (err) {
    return res.status(503).json({ success: false, message: 'Auth service unavailable' });
  }
});

const proxyOptions = {
  changeOrigin: true,
  xfwd: true,
  proxyTimeout: 10000,
  timeout: 10000,
  router: (req) => req.upstreamTarget,
  pathRewrite: (_path, req) => req.originalUrl,
  onError: (_err, _req, res) => {
    res.status(502).json({ success: false, message: 'Upstream service unavailable' });
  }
};

app.use('/api/auth', (req, res, next) => withReachableUpstream(req, res, next, AUTH_UPSTREAMS), createProxyMiddleware({ ...proxyOptions, target: AUTH_SERVICE_URL }));
app.use('/api/boards', (req, res, next) => withReachableUpstream(req, res, next, BOARD_UPSTREAMS), createProxyMiddleware({ ...proxyOptions, target: BOARD_SERVICE_URL }));
app.use('/api/tasks', (req, res, next) => withReachableUpstream(req, res, next, TASK_UPSTREAMS), createProxyMiddleware({ ...proxyOptions, target: TASK_SERVICE_URL }));
app.use('/api/query', (req, res, next) => withReachableUpstream(req, res, next, QUERY_UPSTREAMS), createProxyMiddleware({ ...proxyOptions, target: QUERY_SERVICE_URL }));
app.use('/api/ai', (req, res, next) => withReachableUpstream(req, res, next, AI_UPSTREAMS), createProxyMiddleware({ ...proxyOptions, target: AI_SERVICE_URL }));

app.use((_req, res) => {
  res.status(404).json({ success: false, message: 'Route not found in gateway' });
});

app.listen(PORT, () => {
  console.log(`Gateway listening on port ${PORT}`);
});
