'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');

function createMockElement(tag) {
  const listeners = {};
  const children = [];
  const attributes = {};
  return {
    tagName: tag.toUpperCase(),
    textContent: '',
    value: '',
    type: '',
    min: '',
    step: '',
    className: '',
    style: {},
    dataset: {},
    children,
    setAttribute(k, v) { attributes[k] = v; },
    getAttribute(k) { return attributes[k]; },
    addEventListener(type, fn) { (listeners[type] ||= []).push(fn); },
    click() { (listeners.click || []).forEach((fn) => fn({ target: this })); },
    append(...nodes) { children.push(...nodes); },
    appendChild(node) { children.push(node); return node; },
    remove() { this.removed = true; }
  };
}

global.document = {
  createElement: createMockElement,
  getElementById: () => null
};

const { createConsumptionSummary } = require('../js/recipes/recipe-book.js');

function sampleRecipe() {
  return {
    title: 'Omelete Simples',
    servings: 2,
    prepMinutes: 5,
    cookMinutes: 5,
    totalMinutes: 10,
    ingredients: [
      { name: 'Ovos', quantity: 4, unit: 'unidade', sourceIndex: 0 },
      { name: 'Sal', quantity: 5, unit: 'g', sourceIndex: 1 }
    ],
    steps: ['Bater os ovos com sal e cozinhar 5 minutos.']
  };
}

test('US-12: lists all recipe ingredients with prefilled editable quantities', () => {
  const panel = createConsumptionSummary(sampleRecipe(), () => {});
  assert.equal(panel.dataset.testid, 'consumption-summary');

  const list = panel.children.find((c) => c.dataset.testid === 'consumption-summary-list');
  assert.equal(list.children.length, 2);

  const inputs = list.children.map((li) => li.children.find((c) => c.dataset.testid === 'consumption-qty-input'));
  assert.equal(inputs[0].value, '4');
  assert.equal(inputs[1].value, '5');
});

test('US-12: forwards fine-tuned quantities on confirmation and excludes zeroed items', () => {
  let confirmed = null;
  const panel = createConsumptionSummary(sampleRecipe(), (adjusted) => {
    confirmed = adjusted;
  });

  const list = panel.children.find((c) => c.dataset.testid === 'consumption-summary-list');
  const inputs = list.children.map((li) => li.children.find((c) => c.dataset.testid === 'consumption-qty-input'));

  // Adjust eggs from 4 to 2, and set salt to 0
  inputs[0].value = '2';
  inputs[1].value = '0';

  const actions = panel.children.find((c) => c.tagName === 'DIV');
  const confirmBtn = actions.children.find((c) => c.dataset.testid === 'btn-confirm-summary');
  confirmBtn.click();

  assert.equal(confirmed.length, 1);
  assert.equal(confirmed[0].name, 'Ovos');
  assert.equal(confirmed[0].quantity, 2);
});