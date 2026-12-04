const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert');

let store = {};
const localStorageMock = {
    getItem: (key) => store[key] || null,
    setItem: (key, value) => { store[key] = value.toString(); },
    clear: () => { store = {}; },
    removeItem: (key) => { delete store[key]; }
};
global.localStorage = localStorageMock;

function updatePantryAfterConsumption(usedIngredients) {
    let inventory = JSON.parse(localStorage.getItem('smartPantry_inventory')) || [];
    let warnings = [];

    usedIngredients.forEach(used => {
        const item = inventory.find(i => i.name.toLowerCase() === used.name.toLowerCase());
        if (item) {
            const remaining = item.quantity - parseFloat(used.quantity);
            if (remaining < 0) {
                warnings.push(`Not enough stock for ${used.name}`);
                item.quantity = 0;
            } else {
                item.quantity = remaining;
            }
        }
    });

    inventory = inventory.filter(i => i.quantity > 0);
    localStorage.setItem('smartPantry_inventory', JSON.stringify(inventory));
    
    return warnings;
}


describe('US-18: Automatic Pantry Update', () => {
    
    beforeEach(() => {
        localStorage.clear();
    });

    test('SCRUM-36: Decrementa as quantidades dos ingredientes usados', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'tomato', quantity: 3 },
            { name: 'chicken', quantity: 500 }
        ]));

        updatePantryAfterConsumption([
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

        updatePantryAfterConsumption([{ name: 'onion', quantity: 1 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        assert.strictEqual(inventory.length, 0);
    });

    test('SCRUM-36: Lida com quantidades fracionadas (ex: 0.5)', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'milk', quantity: 1.5 }
        ]));

        updatePantryAfterConsumption([{ name: 'milk', quantity: 0.5 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        const milk = inventory.find(i => i.name === 'milk');
        assert.strictEqual(milk.quantity, 1);
    });

    test('SCRUM-36: Alerta quando o stock é insuficiente', () => {
        localStorage.setItem('smartPantry_inventory', JSON.stringify([
            { name: 'tomato', quantity: 2 }
        ]));

        const warnings = updatePantryAfterConsumption([{ name: 'tomato', quantity: 5 }]);

        const inventory = JSON.parse(localStorage.getItem('smartPantry_inventory'));
        const tomato = inventory.find(i => i.name === 'tomato');

        assert.strictEqual(tomato, undefined);
        assert.strictEqual(warnings.length, 1);
        assert.strictEqual(warnings[0], 'Not enough stock for tomato');
    });
});