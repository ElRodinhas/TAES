const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const units = require('../js/shared/ingredient-units.js');
const { aplicarTransferenciaEmLote: transfer } = require('../js/shopping-list/shopping-list.js');
const read = file => fs.readFileSync(path.join(__dirname, '..', file), 'utf8');
const PANTRY = 'smartPantry_inventory';
const SHOPPING = 'smartPantry.shoppingList';

function boot(files) {
  const storage = new Map([[PANTRY, '[]'], [SHOPPING, '[]'], ['unrelated', 'keep']]);
  const fields = {};
  const events = {};
  const alerts = [];
  const get = id => fields[id] ||= {
    value: '', innerHTML: '', hidden: false, textContent: '',
    addEventListener(type, handler) { this[type] = handler; },
    reset() {}, focus() {}
  };
  const context = vm.createContext({
    document: {
      getElementById: get, createElement: () => ({ style: {} }),
      querySelectorAll(selector) {
        assert.equal(selector, '.btn-expiry-filter');
        return [];
      },
      addEventListener(type, handler) { (events[type] ||= []).push(handler); }
    },
    window: {}, navigator: {}, console, setTimeout() {},
    obterEstadoValidade: () => null,
    alert: message => alerts.push(message),
    localStorage: {
      getItem: key => storage.get(key) ?? null,
      setItem: (key, value) => storage.set(key, value)
    }
  });
  get('shopping-list-container').appendChild = () => {};
  for (const file of ['js/shared/ingredient-units.js', ...files]) vm.runInContext(read(file), context);
  return { context, storage, get, events, alerts,
    list: key => JSON.parse(storage.get(key)),
    seed: (key, items) => storage.set(key, JSON.stringify(items)) };
}

describe('SCRUM-62: Adicionar unidades de medida', () => {
  test('SCRUM-62: Quantity parsing rejects missing, nonnumeric, nonfinite and nonpositive values', () => {
    for (const value of ['', ' ', null, undefined, true, [], {}, 0, -0.5, NaN, Infinity, '2kg']) {
      assert.ok(Number.isNaN(units.quantity(value)), String(value));
    }
    assert.equal(units.quantity('0.25'), 0.25);
  });

  test('SCRUM-62: Legacy units, litre alias and custom recipe units retain their meaning', () => {
    assert.equal(units.normalize(undefined), 'un');
    assert.equal(units.normalize('L'), 'l');
    assert.match(units.options('cup'), /value="cup" selected/);
    assert.match(units.options('"<script>'), /&quot;&lt;script&gt;/);
    assert.doesNotMatch(units.options('"<script>'), /<script>/);
    assert.notEqual(units.label('tsp'), units.label('tbsp'));
  });

  for (const unit of ['un', 'g', 'kg', 'ml', 'l', 'tsp', 'tbsp']) {
    test(`SCRUM-62: Pantry entry persists fractional quantity and ${unit}`, () => {
      const app = boot(['js/scanner/barcode-validation.js', 'js/scanner/scanner.js']);
      app.get('productName').value = 'Farinha';
      app.get('productCategory').value = 'Mercearia';
      app.get('productQty').value = '0.5';
      app.get('productUnit').value = unit;
      app.context.window.saveProduct({ preventDefault() {} });
      assert.equal(app.list(PANTRY)[0].quantity, 0.5);
      assert.equal(app.list(PANTRY)[0].unit, unit);
    });
  }

  test('SCRUM-62: Pantry entry rejects invalid amounts without mutating stock', () => {
    const app = boot(['js/scanner/barcode-validation.js', 'js/scanner/scanner.js']);
    app.get('productName').value = 'Farinha';
    const before = app.storage.get(PANTRY);
    for (const amount of ['', '0', '-0.5', 'Infinity', '1kg']) {
      app.get('productQty').value = amount;
      app.context.window.saveProduct({ preventDefault() {} });
      assert.equal(app.storage.get(PANTRY), before);
      assert.equal(app.get('form-msg').className, 'error');
    }
  });

  test('SCRUM-62: Pantry additions merge only matching units, treating missing units as un', () => {
    for (const [oldUnit, newUnit, count, quantity] of [
      ['g', 'kg', 2, 0.25], ['kg', 'kg', 1, 0.75], [undefined, 'un', 1, 0.75], ['L', 'l', 1, 0.75]
    ]) {
      const app = boot(['js/scanner/barcode-validation.js', 'js/scanner/scanner.js']);
      app.seed(PANTRY, [{ name: 'Farinha', quantity: 0.5, unit: oldUnit }]);
      app.get('productName').value = 'Farinha';
      app.get('productQty').value = '0.25';
      app.get('productUnit').value = newUnit;
      app.context.window.saveProduct({ preventDefault() {} });
      assert.equal(app.list(PANTRY).length, count);
      assert.equal(app.list(PANTRY).at(-1).quantity, quantity);
      assert.equal(app.list(PANTRY).at(-1).unit, newUnit);
    }
  });

  test('SCRUM-62: Shopping entry and editing persist decimals and unit through real event handlers', () => {
    const app = boot(['js/shopping-list/shopping-list.js']);
    app.events.DOMContentLoaded[0]();
    app.get('input-item-name').value = 'Farinha';
    app.get('input-item-qty').value = '0.5';
    app.get('input-item-unit').value = 'kg';
    app.get('btn-add-item').click();
    assert.deepEqual(app.list(SHOPPING), [{ name: 'Farinha', quantity: 0.5, unit: 'kg', checked: false }]);
    app.get('edit-item-name-0').value = 'Farinha';
    app.get('edit-item-qty-0').value = '1.5';
    app.get('edit-item-unit-0').value = 'tbsp';
    app.context.saveEdit(0);
    assert.equal(app.list(SHOPPING)[0].quantity, 1.5);
    assert.equal(app.list(SHOPPING)[0].unit, 'tbsp');
    const before = app.storage.get(SHOPPING);
    app.get('edit-item-qty-0').value = '-0.5';
    app.context.saveEdit(0);
    assert.equal(app.storage.get(SHOPPING), before);
    assert.equal(app.alerts.length, 1);
  });

  test('SCRUM-62: Pantry rendering and editing handle legacy units and decimal amounts', () => {
    const app = boot(['js/pantry/pantry.js']);
    app.seed(PANTRY, [{ id: 'flour', name: 'Farinha', quantity: 6 }]);
    app.events.DOMContentLoaded[0]();
    assert.match(app.get('pantry-list').innerHTML, /data-testid="ingredient-amount">6 un</);
    const inputs = {
      'input[name="edit-quantity"]': { value: '0.75' }, '[name="edit-unit"]': { value: 'kg' }
    };
    const card = { getAttribute: () => 'flour', querySelector: selector => inputs[selector] };
    const target = { closest: () => card, classList: { contains: name => name === 'btn-save-edit' } };
    app.get('pantry-list').click({ target });
    assert.equal(app.list(PANTRY)[0].quantity, 0.75);
    assert.equal(app.list(PANTRY)[0].unit, 'kg');
    assert.match(app.get('pantry-list').innerHTML, /ingredient-amount">0.75 kg</);
    inputs['input[name="edit-quantity"]'].value = '';
    const before = app.storage.get(PANTRY);
    app.get('pantry-list').click({ target });
    assert.equal(app.storage.get(PANTRY), before);
  });

  test('SCRUM-62: Batch transfer preserves fractions and separates differing units without mutating inputs', () => {
    const shopping = [{ name: 'Farinha', quantity: 0.5, unit: 'kg', checked: true }];
    const inventory = [{ name: 'Farinha', quantity: 500, unit: 'g', category: 'Mercearia', expiry: '' }];
    const before = JSON.stringify({ shopping, inventory });
    const config = { originalIndex: 0, name: 'Farinha', quantity: '0.5', unit: 'kg', category: 'Mercearia' };
    const result = transfer(shopping, inventory, [config]);
    assert.equal(result.inventory.length, 2);
    assert.equal(result.inventory[1].quantity, 0.5);
    assert.equal(result.inventory[1].unit, 'kg');
    assert.equal(result.shoppingList.length, 0);
    assert.equal(JSON.stringify({ shopping, inventory }), before);
    assert.throws(() => transfer(shopping, inventory, [{ ...config, quantity: '-0.5' }]), /Quantidade inválida/);
    assert.equal(JSON.stringify({ shopping, inventory }), before);
    const merged = transfer(shopping, result.inventory, [{ ...config, quantity: '0.25' }]);
    assert.equal(merged.inventory.length, 2);
    assert.equal(merged.inventory[1].quantity, 0.75);
  });

  test('SCRUM-62: Batch transfer form starts with the saved unit and confirms decimal values through the DOM', () => {
    const app = boot(['js/shopping-list/shopping-list.js']);
    app.seed(SHOPPING, [{ name: 'Farinha', quantity: 0.5, unit: 'kg', checked: true }]);
    app.context.abrirTransferenciaEmLote();
    const html = app.get('batch-transfer-items').innerHTML;
    assert.match(html, /id="batch-qty-0"[^>]+value="0.5"/);
    assert.match(html, /id="batch-unit-0"[\s\S]*?value="kg" selected/);
    app.context.document.querySelectorAll = () => [{ getAttribute: name =>
      ({ 'data-original-index': '0', 'data-name': 'Farinha' })[name] }];
    app.get('batch-qty-0').value = '0.75';
    app.get('batch-unit-0').value = 'kg';
    app.get('batch-category-0').value = 'Mercearia';
    app.get('batch-expiry-0').value = '2099-12-31';
    app.context.confirmarTransferenciaEmLote();
    assert.equal(app.list(PANTRY)[0].quantity, 0.75);
    assert.equal(app.list(PANTRY)[0].unit, 'kg');
    assert.deepEqual(app.list(SHOPPING), []);
    assert.equal(app.storage.get('unrelated'), 'keep');
  });
});
