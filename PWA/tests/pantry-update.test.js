const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert');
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

function recipe(title, ingredients) {
    return {
        title, servings: 2, prepMinutes: 10, cookMinutes: 20, totalMinutes: 30,
        ingredients: ingredients.map((item, sourceIndex) => ({ ...item, unit: 'un', sourceIndex })),
        steps: ['Corta e cozinha os ingredientes.']
    };
}

// Invoke the production click handler that calls the private consumption function.
function confirmConsumption(ingredients) {
    const title = 'Receita de teste';
    localStorage.setItem('smartPantry.generatedRecipes.v1', JSON.stringify([recipe(title, ingredients)]));
    fields.get('saved-recipes').handlers.click({
        target: {
            classList: { contains: name => name === 'btn-confirm-consumption' },
            dataset: { recipeTitle: title }
        }
    });
}

describe('US-18: Automatic Pantry Update', () => {
    
    beforeEach(() => {
        boot();
    });

    test('SCRUM-36: Decrementa as quantidades dos ingredientes usados', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'tomato', quantity: 3 },
            { name: 'chicken', quantity: 500 }
        ]));

        confirmConsumption([
            { name: 'tomato', quantity: 2 },
            { name: 'chicken', quantity: 200 }
        ]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        const tomato = inventory.find(i => i.name === 'tomato');
        const chicken = inventory.find(i => i.name === 'chicken');

        assert.strictEqual(tomato.quantity, 1);
        assert.strictEqual(chicken.quantity, 300);
    });

    test('SCRUM-36: Remove o item quando a quantidade chega a zero', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'onion', quantity: 1 }
        ]));

        confirmConsumption([{ name: 'onion', quantity: 1 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        assert.strictEqual(inventory.length, 0);
    });

    test('SCRUM-36: Lida com quantidades fracionadas (ex: 0.5)', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'milk', quantity: 1.5 }
        ]));

        confirmConsumption([{ name: 'milk', quantity: 0.5 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        const milk = inventory.find(i => i.name === 'milk');
        assert.strictEqual(milk.quantity, 1);
    });

    test('SCRUM-36: Alerta quando o stock é insuficiente', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'tomato', quantity: 2 }
        ]));

        confirmConsumption([{ name: 'tomato', quantity: 5 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        const tomato = inventory.find(i => i.name === 'tomato');

        assert.strictEqual(tomato, undefined);
        assert.strictEqual(alerts.filter(message => message.startsWith('Not enough stock')).length, 1);
        assert.strictEqual(alerts[0], 'Not enough stock for tomato');
    });
});
