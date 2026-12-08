const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const source = fs.readFileSync(path.join(__dirname, '..', 'recipe-book.js'), 'utf8');
let localStorage, fields, alerts;

function element(tag = '') {
    return {
        tag, children: [], dataset: {}, style: {}, value: '', textContent: '', handlers: {},
        append(...nodes) { this.children.push(...nodes); },
        replaceChildren(...nodes) { this.children = nodes; },
        setAttribute(name, value) { this[name] = value; },
        addEventListener(type, handler) { this.handlers[type] = handler; }
    };
}

function boot() {
    const store = new Map();
    localStorage = {
        getItem: key => store.get(key) ?? null,
        setItem: (key, value) => store.set(key, String(value)),
        removeItem: key => store.delete(key)
    };
    fields = new Map(['saved-recipes', 'saved-search', 'saved-status', 'collections-container']
        .map(id => [id, element()]));
    alerts = [];
    const documentHandlers = {};
    const context = vm.createContext({
        localStorage,
        alert: message => alerts.push(message),
        window: { addEventListener() {} },
        navigator: {},
        document: {
            getElementById: id => fields.get(id) ?? null,
            createElement: element,
            addEventListener(type, handler) { documentHandlers[type] = handler; }
        }
    });
    vm.runInContext(source, context, { filename: 'recipe-book.js' });
    documentHandlers.DOMContentLoaded();
    return context.window.SmartPantryRecipeBook;
}

function recipe(title, ingredients = [{ name: 'tomate', quantity: 100, unit: 'g', sourceIndex: 0 }]) {
    return {
        title, servings: 2, prepMinutes: 10, cookMinutes: 20, totalMinutes: 30,
        ingredients, steps: ['Corta e cozinha os ingredientes.']
    };
}

const COLLECTIONS_KEY = 'smartPantry.collections.v1';
let api;

// Read persisted results, leaving collection mutations to the application.
function readCollections() {
    return JSON.parse(localStorage.getItem(COLLECTIONS_KEY));
}

function assignRecipe(title, collectionName) {
    const card = fields.get('saved-recipes').children.find(node =>
        node.dataset.testid === 'saved-recipe' && node.children[0].children[0].textContent === title);
    assert.ok(card, `Expected a rendered recipe card for ${title}`);
    const selector = card.children[1].children.find(node => node.tag === 'select');
    assert.ok(selector, 'Expected the production collection selector');
    selector.handlers.change({ target: { value: collectionName } });
}

describe('US-13: Save and organize recipes', () => {

    beforeEach(() => {
        api = boot();
        api.saveRecipe(recipe('Arroz de tomate'));
    });

    test('SCRUM-31: Deve criar uma nova coleção', () => {
        api.createCollection('Carnes');
        const collections = readCollections();
        assert.equal(collections.length, 1);
        assert.equal(collections[0].name, 'Carnes');
        assert.deepEqual(collections[0].recipeIds, []);
    });

    test('SCRUM-31: Deve adicionar uma receita a uma coleção', () => {
        api.createCollection('Carnes');
        assignRecipe('Arroz de tomate', 'Carnes');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.equal(collection.recipeIds.length, 1);
        assert.equal(collection.recipeIds[0], 'Arroz de tomate');
    });

    test('SCRUM-31: Não deve adicionar a mesma receita duas vezes à mesma coleção', () => {
        api.createCollection('Carnes');
        assignRecipe('Arroz de tomate', 'Carnes');
        assignRecipe('Arroz de tomate', 'Carnes');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.equal(collection.recipeIds.length, 1);
    });

    test('SCRUM-31: Deve remover uma receita de uma coleção', () => {
        api.createCollection('Carnes');
        assignRecipe('Arroz de tomate', 'Carnes');
        assignRecipe('Arroz de tomate', '');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.equal(collection.recipeIds.length, 0);
    });

    test('SCRUM-31: Deve filtrar receitas por coleção', () => {
        api.saveRecipe(recipe('Batatas cozidas'));
        
        api.createCollection('Carnes');
        assignRecipe('Arroz de tomate', 'Carnes');
        
        const button = fields.get('collections-container').children.find(node => node.dataset.collectionName === 'Carnes');
        button.handlers.click();

        const cards = fields.get('saved-recipes').children;
        assert.equal(cards.length, 1);
        assert.equal(cards[0].children[0].children[0].textContent, 'Arroz de tomate');
        assert.equal(localStorage.getItem('smartPantry.activeCollectionFilter'), 'Carnes');
    });
});
