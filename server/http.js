'use strict';

const http = require('node:http');
const fs = require('node:fs/promises');
const path = require('node:path');
const { RecipeError, requireValid } = require('./validation');
const { generateRecipe } = require('./gemini');

const DEFAULT_PWA_ROOT = path.join(__dirname, '..', 'PWA');
const MAX_REQUEST_BYTES = 20_000;

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json',
  '.webmanifest': 'application/manifest+json',
  '.png': 'image/png',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon'
};

function reply(response, status, body, headOnly = false) {
  const raw = Buffer.from(JSON.stringify(body));
  response.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Cache-Control': 'no-store',
    'Content-Length': raw.length
  });
  response.end(headOnly ? undefined : raw);
}

function isPrivatePath(root, target) {
  const relative = path.relative(root, target);
  return (
    relative === '..' ||
    relative.startsWith(`..${path.sep}`) ||
    path.isAbsolute(relative) ||
    relative.split(path.sep).some((part) => part.startsWith('.'))
  );
}

async function readJsonBody(request) {
  const contentType = request.headers['content-type']?.split(';')[0].trim();
  requireValid(contentType === 'application/json', 'INPUT', 400);

  const length = request.headers['content-length'];
  requireValid(
    length === undefined || (/^\d+$/.test(length) && Number(length) > 0 && Number(length) <= MAX_REQUEST_BYTES),
    'INPUT',
    400
  );

  let size = 0;
  const chunks = [];
  for await (const chunk of request.iterator({ destroyOnReturn: false })) {
    size += Buffer.byteLength(chunk);
    requireValid(size <= MAX_REQUEST_BYTES, 'INPUT', 400);
    chunks.push(Buffer.from(chunk));
  }

  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8'));
  } catch {
    throw new RecipeError('INPUT', 400);
  }
}

async function serveStaticFile(request, response, root, pathname) {
  let target = path.resolve(root, '.' + pathname);
  requireValid(!isPrivatePath(root, target), 'NOT_FOUND', 404);

  try {
    target = await fs.realpath(target);
    requireValid(!isPrivatePath(root, target), 'NOT_FOUND', 404);

    if ((await fs.stat(target)).isDirectory()) {
      target = await fs.realpath(path.join(target, 'index.html'));
    }
    requireValid(!isPrivatePath(root, target), 'NOT_FOUND', 404);

    const content = await fs.readFile(target);
    response.writeHead(200, {
      'Content-Type': MIME[path.extname(target)] || 'application/octet-stream',
      'Content-Length': content.length
    });
    response.end(request.method === 'HEAD' ? undefined : content);
  } catch (error) {
    if (error instanceof RecipeError) throw error;
    return reply(response, 404, { error: 'NOT_FOUND' });
  }
}

function createRequestHandler({ generate = generateRecipe, root = DEFAULT_PWA_ROOT, env = process.env } = {}) {
  return async (request, response) => {
    try {
      let pathname;
      try {
        pathname = decodeURIComponent(new URL(request.url, 'http://localhost').pathname);
      } catch {
        return reply(response, 400, { error: 'INPUT' });
      }

      if (request.method === 'POST' && pathname === '/api/generate-recipe') {
        const origin = request.headers.origin;
        const allowedOrigins = ['http://', 'https://'].map((scheme) => scheme + request.headers.host);
        if (origin && !allowedOrigins.includes(origin)) {
          return reply(response, 403, { error: 'ORIGIN' });
        }

        const input = await readJsonBody(request);
        return reply(response, 200, await generate(input));
      }

      if (!['GET', 'HEAD'].includes(request.method)) {
        return reply(response, 405, { error: 'METHOD' });
      }

      if (pathname === '/api/config') {
        // Discovery runs in the browser; expose only its configured key.
        return reply(response, 200, { spoonacularKey: env.SPOONACULAR_API_KEY || '' }, request.method === 'HEAD');
      }

      return await serveStaticFile(request, response, root, pathname);
    } catch (error) {
      request.resume();
      const status = error instanceof RecipeError ? error.status : 503;
      const code = error instanceof RecipeError ? error.code : 'UNAVAILABLE';
      return reply(response, status, { error: code });
    }
  };
}

function createServer(options) {
  const server = http.createServer(createRequestHandler(options));
  server.requestTimeout = 10000;
  server.headersTimeout = 10000;
  return server;
}

module.exports = { createRequestHandler, createServer };
