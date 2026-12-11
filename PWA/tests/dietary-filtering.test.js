const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const {
  construirUrlReceitas,
  receitaAdequadaAoPerfil,
  filtrarReceitasPorPerfil
} = require('../js/recipes/recipes.js');

const recipesSource = fs.readFileSync(path.join(__dirname, '..', 'js/recipes/recipes.js'), 'utf8');

const receitasExemplo = [
  {
    id: 1,
    title: 'Pasta Margherita',
    image: 'margherita.jpg',
    vegan: false,
    vegetarian: true,
    usedIngredients: [{ name: 'linguine pasta' }, { name: 'mozzarella cheese' }, { name: 'tomatoes' }],
    missedIngredients: [{ name: 'basil' }]
  },
  {
    id: 2,
    title: 'Penne Arrabiata',
    image: 'arrabiata.jpg',
    vegan: true,
    vegetarian: true,
    usedIngredients: [{ name: 'penne' }, { name: 'tomato' }],
    missedIngredients: [{ name: 'garlic' }, { name: 'parsley' }]
  },
  {
    id: 3,
    title: 'Simple Tomato Basil Salad',
    image: 'salad.jpg',
    vegan: true,
    vegetarian: true,
    usedIngredients: [{ name: 'tomato' }],
    missedIngredients: [{ name: 'basil' }, { name: 'olive oil' }]
  }
];

describe('US-10: Dietary filtering', () => {
  test('SCRUM-28: Constrói o URL do findByIngredients com ingredientes e chave de teste; as restrições são filtradas localmente', () => {
    const perfil = {
      lifestyle: 'vegan',
      allergies: ['Milk', 'Peanuts'],
      excludedIngredients: ['garlic', 'mushrooms']
    };

    const url = new URL(construirUrlReceitas('tomato,red%20pepper', perfil, 'test-spoonacular-key'));
    assert.equal(url.origin, 'https://api.spoonacular.com');
    assert.equal(url.pathname, '/recipes/findByIngredients');
    assert.equal(url.searchParams.get('ingredients'), 'tomato,red pepper');
    assert.equal(url.searchParams.get('apiKey'), 'test-spoonacular-key');
    assert.equal(url.searchParams.get('number'), '50');
    assert.equal(url.searchParams.get('ranking'), '2');
    assert.equal(url.searchParams.get('ignorePantry'), 'true');
    assert.equal(url.searchParams.has('diet'), false);
    assert.equal(url.searchParams.has('intolerances'), false);
    assert.equal(url.searchParams.has('excludeIngredients'), false);
  });

  test('SCRUM-28: Omite o parâmetro diet quando o perfil é omnivore', () => {
    const url = new URL(construirUrlReceitas('chicken,rice', {
      lifestyle: 'omnivore',
      allergies: [],
      excludedIngredients: []
    }, 'test-spoonacular-key'));
    assert.equal(url.searchParams.has('diet'), false);
    assert.equal(url.searchParams.has('intolerances'), false);
    assert.equal(url.searchParams.has('excludeIngredients'), false);
  });

  test('SCRUM-28: Oculta receitas que contêm um alergénio do perfil ativo', () => {
    const perfilAlergiaLeite = { lifestyle: 'omnivore', allergies: ['Milk'], excludedIngredients: [] };
    const filtradas = filtrarReceitasPorPerfil(receitasExemplo, perfilAlergiaLeite);

    assert.deepEqual(filtradas.map((r) => r.title), ['Penne Arrabiata', 'Simple Tomato Basil Salad']);
  });

  test('SCRUM-28: oculta receitas não-vegan quando o perfil ativo tem dieta vegan', () => {
    const perfilVegan = { lifestyle: 'vegan', allergies: [], excludedIngredients: [] };
    const receitaComMel = {
      id: 4,
      title: 'Glazed Carrots',
      usedIngredients: [{ name: 'carrots' }],
      missedIngredients: [{ name: 'honey' }]
    };

    const filtradas = filtrarReceitasPorPerfil([...receitasExemplo, receitaComMel], perfilVegan);
    assert.deepEqual(filtradas.map((r) => r.title), ['Penne Arrabiata', 'Simple Tomato Basil Salad']);
  });

  test('SCRUM-28: Oculta receitas que contêm um ingrediente excluído pelo utilizador', () => {
    const perfilSemAlho = { lifestyle: 'omnivore', allergies: [], excludedIngredients: ['Garlic'] };
    const filtradas = filtrarReceitasPorPerfil(receitasExemplo, perfilSemAlho);

    assert.deepEqual(filtradas.map((r) => r.title), ['Pasta Margherita', 'Simple Tomato Basil Salad']);
  });

  test('SCRUM-28: Procura e renderiza apenas receitas seguras no DOM a partir do perfil guardado', async () => {
    const storage = new Map([
      ['smartPantry_inventory', JSON.stringify([{ name: 'tomato', quantity: 2, expiry: '2026-12-31' }])],
      ['smartPantry.households.v1', JSON.stringify({
        version: 1,
        activeHouseholdId: 'p1',
        households: [{
          id: 'p1',
          name: 'Perfil Vegan Sem Alho',
          servings: 2,
          lifestyle: 'vegan',
          allergies: ['Milk'],
          excludedIngredients: ['garlic']
        }]
      })]
    ]);

    const lista = { innerHTML: '', children: [], appendChild(el) { this.children.push(el); } };
    const countEl = { textContent: '0' };
    const msgEl = { textContent: '', className: '', hidden: true };
    const loadingEl = { style: { display: 'none' } };
    const btnEl = { disabled: false, addEventListener() {} };

    const fields = {
      'recipes-list': lista,
      'recipe-count': countEl,
      'recipe-msg': msgEl,
      'loading-recipes': loadingEl,
      'btn-fetch-recipes': btnEl
    };

    const requestedUrls = [];
    const context = vm.createContext({
      URLSearchParams,
      console,
      estaQuaseAExpirar: () => false,
      document: {
        getElementById: (id) => fields[id] || null,
        createElement: () => ({ style: {}, className: '', innerHTML: '' }),
        addEventListener() {}
      },
      localStorage: {
        getItem: (k) => storage.get(k) ?? null,
        setItem: (k, v) => storage.set(k, v)
      },
      window: {},
      fetch: async (url) => {
        requestedUrls.push(url);
        if (url === '/api/config') {
          return { ok: true, json: async () => ({ spoonacularKey: 'test-spoonacular-key' }) };
        }
        const request = new URL(url);
        assert.equal(request.origin, 'https://api.spoonacular.com');
        assert.equal(request.pathname, '/recipes/findByIngredients');
        return { ok: true, json: async () => receitasExemplo };
      }
    });

    vm.runInContext(recipesSource, context, { filename: 'js/recipes/recipes.js' });
    await context.procurarReceitas();

    assert.equal(requestedUrls.length, 2);
    assert.equal(requestedUrls[0], '/api/config');
    const searchUrl = new URL(requestedUrls[1]);
    assert.equal(searchUrl.searchParams.get('ingredients'), 'tomato');
    assert.equal(searchUrl.searchParams.get('apiKey'), 'test-spoonacular-key');
    assert.equal(msgEl.hidden, true);
    assert.equal(loadingEl.style.display, 'none');
    assert.equal(btnEl.disabled, false);
    assert.equal(countEl.textContent, 1);
    assert.equal(lista.children.length, 1);
    assert.match(lista.children[0].innerHTML, /Simple Tomato Basil Salad/);
  });
});
