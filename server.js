'use strict';

// Private application server. Only PWA/ is published; the root .env stays private.
const path = require('node:path');
const { DEFAULT_MODEL, OUTPUT_SCHEMA, SYSTEM_PROMPT } = require('./server/constants');
const { RecipeError, validateInput, validateOutput } = require('./server/validation');
const { generateRecipe } = require('./server/gemini');
const { createRequestHandler, createServer } = require('./server/http');

function loadConfig(file = path.join(__dirname, '.env')) {
  try {
    process.loadEnvFile(file);
  } catch (error) {
    if (error.code !== 'ENOENT') {
      throw new Error('Could not read .env. Check its permissions and encoding.');
    }
  }
}

function parsePort(args) {
  if (!args.length) return 8000;
  const isValidArgs = args.length === 2 && args[0] === '--port' && /^\d+$/.test(args[1]);
  const port = Number(args[1]);
  if (!isValidArgs || port < 1 || port > 65535) return null;
  return port;
}

if (require.main === module) {
  const port = parsePort(process.argv.slice(2));
  if (port === null) {
    console.error('Usage: node server.js [--port 8000]');
    process.exitCode = 1;
  } else {
    try {
      loadConfig();
      const server = createServer();
      server.on('error', () => {
        console.error('Could not start SmartPantry. Check that the port is available.');
        process.exitCode = 1;
      });
      server.listen(port, '127.0.0.1', () => console.log(`SmartPantry: http://localhost:${port}/`));
    } catch (error) {
      console.error(error.message);
      process.exitCode = 1;
    }
  }
}

module.exports = {
  DEFAULT_MODEL,
  OUTPUT_SCHEMA,
  SYSTEM_PROMPT,
  RecipeError,
  validateInput,
  validateOutput,
  generateRecipe,
  createRequestHandler,
  createServer,
  loadConfig
};