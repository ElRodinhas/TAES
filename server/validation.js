'use strict';

const { UNITS, ALLERGENS, MEAT, RECIPE_SCHEMA } = require('./constants');

const LIFESTYLES = ['omnivore', 'vegetarian', 'vegan', 'pescatarian'];
const INPUT_KEYS = ['ingredients', 'servings', 'lifestyle', 'allergies', 'excludedIngredients', 'allowMissing'];

class RecipeError extends Error {
  constructor(code, status = 422) {
    super(code);
    this.code = code;
    this.status = status;
  }
}

const isObject = (value) => value !== null && typeof value === 'object' && !Array.isArray(value);

const validText = (value, limit = 200) =>
  typeof value === 'string' && value.trim().length > 0 && value.length <= limit;

const exactKeys = (obj, keys) =>
  isObject(obj) && Object.keys(obj).length === keys.length && keys.every((key) => Object.hasOwn(obj, key));

const normalize = (text) => text.toLowerCase().normalize('NFD').replace(/\p{M}/gu, '');

function requireValid(condition, code = 'INVALID_RECIPE', status = 502) {
  if (!condition) throw new RecipeError(code, status);
}

function containsWord(text, term) {
  const escaped = normalize(term).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return new RegExp(`(?<![\\p{L}\\p{N}_])${escaped}(?![\\p{L}\\p{N}_])`, 'u').test(normalize(text));
}

function checkRestrictions(text, data) {
  const forbidden = [
    ...data.excludedIngredients,
    ...data.allergies.flatMap((allergy) => ALLERGENS[allergy])
  ];

  if (['vegetarian', 'vegan', 'pescatarian'].includes(data.lifestyle)) {
    forbidden.push(...MEAT);
  }
  if (['vegetarian', 'vegan'].includes(data.lifestyle)) {
    forbidden.push(...ALLERGENS.Fish, ...ALLERGENS.Shellfish);
  }
  if (data.lifestyle === 'vegan') {
    forbidden.push(...ALLERGENS.Milk, ...ALLERGENS.Eggs, 'mel', 'honey');
  }

  if (forbidden.some((word) => containsWord(text, word))) {
    throw new RecipeError('RESTRICTION');
  }
}

function validateInput(data) {
  requireValid(isObject(data), 'INPUT', 400);
  requireValid(Array.isArray(data.ingredients) && data.ingredients.length >= 1 && data.ingredients.length <= 40, 'INPUT', 400);

  for (const item of data.ingredients) {
    const validAvailable = item.available === undefined || (typeof item.available === 'string' && item.available.length <= 100);
    requireValid(isObject(item) && validText(item.name, 100) && validAvailable, 'INPUT', 400);
  }

  requireValid(Number.isInteger(data.servings) && data.servings >= 1 && data.servings <= 30, 'INPUT', 400);
  requireValid(LIFESTYLES.includes(data.lifestyle), 'INPUT', 400);

  for (const key of ['allergies', 'excludedIngredients']) {
    const list = data[key];
    requireValid(Array.isArray(list) && list.length <= 40 && list.every((item) => validText(item, 100)), 'INPUT', 400);
  }

  requireValid(data.allergies.every((allergy) => Object.hasOwn(ALLERGENS, allergy)), 'INPUT', 400);
  requireValid(typeof data.allowMissing === 'boolean', 'INPUT', 400);

  data.ingredients.forEach((item) => checkRestrictions(item.name, data));

  return Object.fromEntries(INPUT_KEYS.map((key) => [key, data[key]]));
}

function validateOutput(output, data) {
  requireValid(exactKeys(output, ['status', 'recipe']));

  if (output.status === 'no_recipe') {
    requireValid(output.recipe === null);
    return output;
  }

  requireValid(output.status === 'ready');
  const recipe = output.recipe;
  requireValid(exactKeys(recipe, Object.keys(RECIPE_SCHEMA.properties)));
  requireValid(validText(recipe.title) && Number.isInteger(recipe.servings) && recipe.servings === data.servings);

  for (const key of ['prepMinutes', 'cookMinutes', 'totalMinutes']) {
    requireValid(Number.isInteger(recipe[key]) && recipe[key] >= 0 && recipe[key] <= 2880);
  }
  requireValid(recipe.totalMinutes >= Math.max(1, recipe.prepMinutes, recipe.cookMinutes));

  requireValid(Array.isArray(recipe.ingredients) && recipe.ingredients.length >= 1 && recipe.ingredients.length <= 60);

  const usedIndices = new Set();
  for (const item of recipe.ingredients) {
    requireValid(exactKeys(item, ['name', 'quantity', 'unit', 'sourceIndex']));
    requireValid(validText(item.name, 100) && UNITS.includes(item.unit) && Number.isFinite(item.quantity) && item.quantity > 0);

    if (item.sourceIndex === null) {
      requireValid(data.allowMissing);
    } else {
      const index = item.sourceIndex;
      requireValid(Number.isInteger(index) && index >= 0 && index < data.ingredients.length && !usedIndices.has(index));
      requireValid(item.name === data.ingredients[index].name);
      usedIndices.add(index);
    }

    checkRestrictions(item.name, data);
  }

  requireValid(usedIndices.size > 0);
  requireValid(
    Array.isArray(recipe.steps) &&
    recipe.steps.length >= 1 &&
    recipe.steps.length <= 40 &&
    recipe.steps.every((step) => validText(step, 2000))
  );

  checkRestrictions([recipe.title, ...recipe.steps].join(' '), data);
  return output;
}

module.exports = { RecipeError, isObject, requireValid, validateInput, validateOutput };