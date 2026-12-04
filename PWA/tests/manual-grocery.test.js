const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

// Load the real shopping-list handlers; only browser dependencies are simulated.
let localStorage, fields, context;

describe('US-22: Manual Grocery Management', () => {
    
    beforeEach(() => {
        const store = new Map();
        localStorage = {
            getItem: key => store.get(key) ?? null,
            setItem: (key, value) => store.set(key, String(value))
        };
        fields = new Map();
        context = vm.createContext({
            localStorage,
            alert() {},
            document: {
                addEventListener() {},
                getElementById: id => fields.get(id) ?? null
            }
        });
        for (const file of ['ingredient-units.js', 'shopping-list.js']) {
            vm.runInContext(fs.readFileSync(path.join(__dirname, '..', file), 'utf8'), context, { filename: file });
        }
    });

    test('SCRUM-40: Deve adicionar um novo item à lista', () => {
        context.addItem("Pão", 2);
        const list = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        
        assert.strictEqual(list.length, 1);
        assert.strictEqual(list[0].name, "Pão");
        assert.strictEqual(list[0].quantity, 2);
    });

    test('SCRUM-40: Deve editar o nome e a quantidade de um item existente', () => {
        context.addItem("Pão", 2);
        fields.set('edit-item-name-0', { value: 'Pão de Forma' });
        fields.set('edit-item-qty-0', { value: '1' });
        fields.set('edit-item-unit-0', { value: 'un' });
        context.saveEdit(0);
        
        const list = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        assert.strictEqual(list[0].name, "Pão de Forma");
        assert.strictEqual(list[0].quantity, 1);
    });

    test('SCRUM-40: Deve remover um item da lista', () => {
        context.addItem("Pão", 2);
        context.addItem("Leite", 1);
        context.removeItem(0); // Remove o Pão
        
        const list = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        assert.strictEqual(list.length, 1);
        assert.strictEqual(list[0].name, "Leite");
    });

    test('SCRUM-40: Deve marcar um item como comprado', () => {
        context.addItem("Pão", 2);
        context.toggleItem(0, { checked: true, nextElementSibling: { style: {} } });
        
        const list = JSON.parse(localStorage.getItem("smartPantry.shoppingList"));
        assert.strictEqual(list[0].checked, true);
    });
});
