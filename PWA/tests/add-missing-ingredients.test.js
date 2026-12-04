const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const source = fs.readFileSync(path.join(__dirname, '..', 'recipes.js'), 'utf8');
let localStorage, context;

describe('US-11: Add Missing Ingredients to Shopping List', () => {
    
    beforeEach(() => {
        const store = new Map();
        localStorage = {
            getItem: key => store.get(key) ?? null,
            setItem: (key, value) => store.set(key, String(value))
        };
        context = vm.createContext({
            localStorage,
            alert() {},
            document: { addEventListener() {} }
        });
        vm.runInContext(source, context, { filename: 'recipes.js' });
    });

    test('SCRUM-29: Deve adicionar ingredientes em falta à lista de compras', () => {
        localStorage.setItem("smartPantry_inventory", JSON.stringify([]));
        
        const missedIngredients = [
            { name: "black beans", amount: 1, unit: "can" },
            { name: "onion", amount: 2, unit: "un" }
        ];

        const added = context.addMissingIngredientsToShoppingList(missedIngredients);
        
        const shoppingList = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        
        assert.strictEqual(added, 2);
        assert.strictEqual(shoppingList.length, 2);
        assert.strictEqual(shoppingList[0].name, "black beans");
    });

    test('SCRUM-29: Não deve adicionar ingredientes que já estão na despensa', () => {

        localStorage.setItem("smartPantry_inventory", JSON.stringify([{ name: "Tomato", quantity: 1 }]));
        
        const missedIngredients = [
            { name: "Tomato", amount: 1 },
            { name: "Onion", amount: 1 }
        ];

        const added = context.addMissingIngredientsToShoppingList(missedIngredients);
        
        const shoppingList = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        
        assert.strictEqual(added, 1); 
        assert.strictEqual(shoppingList.length, 1);
        assert.strictEqual(shoppingList[0].name, "Onion");
    });

    test('SCRUM-29: Não deve duplicar ingredientes que já estão na lista de compras', () => {
        localStorage.setItem("smartPantry_inventory", JSON.stringify([]));
        localStorage.setItem("smartPantry.shoppingList", JSON.stringify([{ name: "Milk", quantity: 1 }]));
        
        const missedIngredients = [{ name: "Milk", amount: 1 }];

        const added = context.addMissingIngredientsToShoppingList(missedIngredients);
        
        const shoppingList = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        
        assert.strictEqual(added, 0);
        assert.strictEqual(shoppingList.length, 1); 
    });
});
