'use strict';

const { setTimeout: sleep } = require('node:timers/promises');
const { DEFAULT_MODEL, OUTPUT_SCHEMA, SYSTEM_PROMPT } = require('./constants');
const { RecipeError, isObject, requireValid, validateInput, validateOutput } = require('./validation');

const MAX_RESPONSE_BYTES = 1_000_000;
const RETRYABLE_STATUSES = [500, 502, 503, 504];
const CONFIG_ERROR_STATUSES = [400, 401, 403, 404];
const BLOCKED_FINISH_REASONS = ['SAFETY', 'RECITATION', 'PROHIBITED_CONTENT'];

async function readEnvelope(body) {
  requireValid(body !== null);
  const chunks = [];
  let size = 0;

  for await (const chunk of body) {
    size += chunk.length;
    requireValid(size <= MAX_RESPONSE_BYTES);
    chunks.push(chunk);
  }

  try {
    return JSON.parse(Buffer.concat(chunks).toString('utf8'));
  } catch {
    throw new RecipeError('INVALID_RECIPE', 502);
  }
}

function extractRecipeJson(envelope) {
  if (envelope?.promptFeedback?.blockReason || (Array.isArray(envelope?.candidates) && envelope.candidates.length === 0)) {
    throw new RecipeError('BLOCKED');
  }

  const candidate = envelope?.candidates?.[0];
  requireValid(isObject(candidate));

  if (candidate.finishReason !== 'STOP') {
    const code = BLOCKED_FINISH_REASONS.includes(candidate.finishReason) ? 'BLOCKED' : 'INVALID_RECIPE';
    throw new RecipeError(code);
  }

  const parts = candidate.content?.parts;
  requireValid(Array.isArray(parts) && parts.every((part) => isObject(part) && (part.thought || typeof part.text === 'string')));

  try {
    const rawText = parts.filter((part) => !part.thought).map((part) => part.text || '').join('');
    return JSON.parse(rawText);
  } catch {
    throw new RecipeError('INVALID_RECIPE', 502);
  }
}

async function generateRecipe(
  input,
  {
    key = process.env.GEMINI_API_KEY,
    model = process.env.GEMINI_MODEL || DEFAULT_MODEL,
    fetchImpl = globalThis.fetch,
    sleeper = sleep,
    timeoutMs = 25000
  } = {}
) {
  const data = validateInput(input);
  requireValid(typeof key === 'string' && key.trim().length > 0 && /^[a-zA-Z0-9._-]+$/.test(model), 'NOT_CONFIGURED', 503);

  const payload = {
    systemInstruction: { parts: [{ text: SYSTEM_PROMPT }] },
    contents: [{ parts: [{ text: JSON.stringify(data) }] }],
    generationConfig: {
      responseMimeType: 'application/json',
      responseJsonSchema: OUTPUT_SCHEMA,
      maxOutputTokens: 8192
    }
  };

  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      const response = await fetchImpl(`https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': key },
        body: JSON.stringify(payload),
        signal: AbortSignal.timeout(timeoutMs)
      });

      if (!response.ok) {
        await response.body?.cancel();
        if (RETRYABLE_STATUSES.includes(response.status) && attempt === 0) {
          await sleeper(1000);
          continue;
        }
        const code = response.status === 429
          ? 'QUOTA'
          : CONFIG_ERROR_STATUSES.includes(response.status) ? 'NOT_CONFIGURED' : 'UNAVAILABLE';
        throw new RecipeError(code, response.status === 429 ? 429 : 503);
      }

      const envelope = await readEnvelope(response.body);
      const output = extractRecipeJson(envelope);
      return validateOutput(output, data);
    } catch (error) {
      if (error instanceof RecipeError) throw error;
      if (attempt === 0) {
        await sleeper(1000);
        continue;
      }
      const isTimeout = ['AbortError', 'TimeoutError'].includes(error.name);
      throw new RecipeError(isTimeout ? 'TIMEOUT' : 'UNAVAILABLE', isTimeout ? 504 : 503);
    }
  }
}

module.exports = { generateRecipe };