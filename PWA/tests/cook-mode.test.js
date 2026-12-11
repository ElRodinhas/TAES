const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const { getStepIngredients } = require('../js/recipes/recipe-book.js');

const recipe = {
  title: 'Arroz de Tomate', servings: 2, prepMinutes: 5, cookMinutes: 15, totalMinutes: 20,
  ingredients: [
    { name: 'Tomate', quantity: 300, unit: 'g', sourceIndex: 0 },
    { name: 'Azeite', quantity: 10, unit: 'ml', sourceIndex: 1 },
    { name: 'Arroz', quantity: 150, unit: 'g', sourceIndex: 2 },
    { name: 'Água', quantity: 300, unit: 'ml', sourceIndex: 3 }
  ],
  steps: ['Refogar 200 g de Tomate em 10 ml de Azeite.',
    'Juntar 150 g de Arroz e 300 ml de Água.',
    'Adicionar os restantes 100 g de Tomate.', 'Deixar repousar antes de servir.']
};

// Small DOM double exercises production event handlers without new dependencies.
function renderRecipe(input) {
  function element(tag) {
    return {
      tag, children: [], dataset: {}, attributes: {}, listeners: {}, hidden: false,
      style: {}, textContent: '', parent: null,
      get nextSibling() { return this.parent?.children[this.parent.children.indexOf(this) + 1] || null; },
      append(...nodes) {
        for (const node of nodes) {
          if (node.parent) node.parent.children.splice(node.parent.children.indexOf(node), 1);
          node.parent = this;
          this.children.push(node);
        }
      },
      insertBefore(node, reference) {
        this.append(node);
        if (!reference) return;
        this.children.pop();
        this.children.splice(this.children.indexOf(reference), 0, node);
      },
      replaceChildren() { this.children = []; },
      setAttribute(key, value) { this.attributes[key] = value; },
      addEventListener(type, fn) { this.listeners[type] = fn; },
      focus() { this.focused = true; }
    };
  }
  const context = vm.createContext({ document: {
    createElement: element,
    createTextNode(text) { const node = element('#text'); node.textContent = text; return node; }
  }, module: { exports: {} } });
  vm.runInContext(fs.readFileSync(require.resolve('../js/recipes/recipe-book.js'), 'utf8'), context);
  const root = context.module.exports.recipeDetails(input);
  const all = (node) => [node, ...node.children.flatMap(all)];
  const find = id => all(root).find(node => node.dataset.testid === id);
  const click = id => find(id).listeners.click();
  const shown = () => {
    const visit = node => node.hidden ? [] : [node, ...node.children.flatMap(visit)];
    return visit(root).filter(node => node.dataset.testid === 'cook-step');
  };
  const rows = () => all(find('cook-mode')).filter(node => node.dataset.testid === 'cook-step-ingredient');
  return { root, find, click, shown, rows };
}

describe('US-16 Step-by-step Cook Mode', () => {
  test('SCRUM-34: Extracts only each step ingredients and partial quantities', () => {
    assert.deepEqual(recipe.steps.map(step => getStepIngredients(recipe, step)), [
      [{ name: 'Tomate', quantity: '200', unit: 'g' }, { name: 'Azeite', quantity: '10', unit: 'ml' }],
      [{ name: 'Arroz', quantity: '150', unit: 'g' }, { name: 'Água', quantity: '300', unit: 'ml' }],
      [{ name: 'Tomate', quantity: '100', unit: 'g' }], []
    ]);
  });

  test('SCRUM-34: Matches names without case or accents and never guesses missing quantities', () => {
    assert.deepEqual(getStepIngredients(recipe, 'Juntar agua e TOMATE.'), [
      { name: 'Tomate', quantity: '', unit: '' }, { name: 'Água', quantity: '', unit: '' }
    ]);
    assert.deepEqual(getStepIngredients(recipe, 'Preparar o arrozal.'), []);
    assert.deepEqual(getStepIngredients(recipe, 'Usar 0,5 l de água.'), [
      { name: 'Água', quantity: '0,5', unit: 'l' }
    ]);
  });

  test('SCRUM-34: Carousel shows one step, clamps boundaries, updates and restores ingredients', () => {
    const before = JSON.stringify(recipe);
    const app = renderRecipe(recipe);
    assert.equal(app.find('cook-mode').hidden, true);
    app.click('start-cook-mode');
    const position = app.find('cook-step-position');
    const check = (index, ingredients) => {
      assert.equal(position.dataset.stepIndex, String(index));
      assert.equal(position.dataset.stepCount, '4');
      assert.equal(app.shown().length, 1);
      assert.equal(app.shown()[0].dataset.stepIndex, String(index));
      assert.equal(app.rows().length, ingredients);
      assert.equal(app.find('cook-previous').disabled, index === 1);
      assert.equal(app.find('cook-next').disabled, index === 4);
    };
    check(1, 2);
    app.click('cook-previous');
    check(1, 2);
    for (const [index, count] of [[2, 2], [3, 1], [4, 0]]) {
      app.click('cook-next'); check(index, count);
    }
    app.click('cook-next'); check(4, 0);
    for (const [index, count] of [[3, 1], [2, 2], [1, 2]]) {
      app.click('cook-previous'); check(index, count);
    }
    assert.equal(JSON.stringify(recipe), before);
  });

  test('SCRUM-34: Single-step recipes disable both directions and exiting restores overview', () => {
    const app = renderRecipe({ ...recipe, steps: ['Cortar 300 g de Tomate.'] });
    app.click('start-cook-mode');
    assert.equal(app.shown().length, 1);
    assert.equal(app.find('cook-previous').disabled, true);
    assert.equal(app.find('cook-next').disabled, true);
    assert.equal(app.rows().length, 1);
    app.click('exit-cook-mode');
    assert.equal(app.find('cook-mode').hidden, true);
    assert.equal(app.find('start-cook-mode').hidden, false);
    assert.equal(app.shown().length, 1);
    app.click('start-cook-mode');
    assert.equal(app.find('cook-step-position').dataset.stepIndex, '1');
  });

  test('SCRUM-34: Navigation keeps the same timer node and its state', () => {
    const app = renderRecipe({ ...recipe, steps: ['Cozer 150 g de Arroz durante 2 minutos.', 'Servir.'] });
    const timer = app.find('step-timer');
    app.click('start-cook-mode');
    app.click('cook-next');
    app.click('cook-previous');
    app.click('exit-cook-mode');
    assert.equal(app.find('step-timer'), timer);
  });
});
