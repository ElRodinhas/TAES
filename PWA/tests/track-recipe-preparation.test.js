const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const {
  isRecipe,
  getPreparationCount,
  formatPreparationCount
} = require('../js/recipes/recipe-book.js');

const recipeBookSource = fs.readFileSync(path.join(__dirname, '..', 'js/recipes/recipe-book.js'), 'utf8');

const receitaBase = {
  title: 'Arroz de Tomate',
  servings: 2,
  prepMinutes: 10,
  cookMinutes: 20,
  totalMinutes: 30,
  ingredients: [{ name: 'Tomate', quantity: 2, unit: 'un', sourceIndex: 0 }],
  steps: ['Cozinhar em lume brando durante 20 minutos.']
};

describe('US-14: Track recipe preparation', () => {
  test('SCRUM-32: Aceita receitas guardadas com ou sem cookedCount e rejeita valores negativos', () => {
    assert.equal(isRecipe(receitaBase), true);
    assert.equal(isRecipe({ ...receitaBase, cookedCount: 0 }), true);
    assert.equal(isRecipe({ ...receitaBase, cookedCount: 4 }), true);
    assert.equal(isRecipe({ ...receitaBase, cookedCount: -1 }), false);
    assert.equal(isRecipe({ ...receitaBase, cookedCount: 1.5 }), false);
  });

  test('SCRUM-32: Formata corretamente o contador no singular e no plural', () => {
    assert.equal(getPreparationCount(receitaBase), 0);
    assert.equal(formatPreparationCount(0), 'Preparada: 0 vezes');
    assert.equal(formatPreparationCount(1), 'Preparada: 1 vez');
    assert.equal(formatPreparationCount(5), 'Preparada: 5 vezes');
  });

  test('SCRUM-32: Incrementa e persiste o contador de preparação no localStorage', () => {
    const storage = new Map([
      ['smartPantry.generatedRecipes.v1', JSON.stringify([receitaBase])]
    ]);

    const context = vm.createContext({
      window: { addEventListener() {} },
      localStorage: {
        getItem: (k) => storage.get(k) ?? null,
        setItem: (k, v) => storage.set(k, v)
      }
    });

    vm.runInContext(recipeBookSource, context, { filename: 'js/recipes/recipe-book.js' });

    const primeira = context.window.SmartPantryRecipeBook.markRecipePrepared(0);
    assert.equal(primeira, 1);

    const segunda = context.window.SmartPantryRecipeBook.markRecipePrepared(0);
    assert.equal(segunda, 2);

    const guardado = JSON.parse(storage.get('smartPantry.generatedRecipes.v1'));
    assert.equal(guardado[0].cookedCount, 2);
  });
});