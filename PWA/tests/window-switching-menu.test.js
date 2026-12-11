const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const pwa = path.join(__dirname, '..');
const source = fs.readFileSync(path.join(pwa, 'js/shared/window-switching-menu.js'), 'utf8');
const pages = ['index.html', 'pantry.html', 'scan.html', 'recipes.html', 'saved-recipes.html', 'shopping-list.html'];

// Run production handlers with a small DOM, following the profile tests.
function boot(page = 'pantry.html', lang = 'en') {
  function element(tag) {
    return {
      tag, children: [], dataset: {}, attributes: {}, listeners: {}, hidden: false,
      append(...children) { this.children.push(...children); },
      setAttribute(key, value) { this.attributes[key] = value; },
      addEventListener(type, handler) { this.listeners[type] = handler; },
      contains(target) { return this === target || this.children.some(child => child.contains(target)); },
      focus() { document.activeElement = this; }
    };
  }
  const header = element('div');
  const document = {
    documentElement: { lang }, activeElement: null, listeners: {},
    querySelector: selector => selector === '.header-inner' ? header : null,
    createElement: element,
    addEventListener(type, handler) { this.listeners[type] = handler; }
  };
  const window = {
    location: { pathname: '/' + page }, listeners: {},
    addEventListener(type, handler) { this.listeners[type] = handler; }
  };
  // Navigation must work even when device storage is unavailable or blocked.
  const blockedStorage = { get() { throw new Error('Navigation accessed saved device data'); } };
  Object.defineProperty(window, 'localStorage', blockedStorage);
  const context = { document, window, navigator: {} };
  Object.defineProperty(context, 'localStorage', blockedStorage);
  vm.runInNewContext(source, context, { filename: 'js/shared/window-switching-menu.js' });
  const container = header.children[0];
  const [toggle, menu] = container.children;
  return { document, window, container, toggle, menu };
}

describe('US-25: Window switching menu', () => {
  for (const page of pages) {
    test(`SCRUM-60: ${page}: All destinations are real links and the current page is identified`, () => {
      const app = boot(page);
      const links = app.menu.children;
      assert.deepEqual(links.map(link => link.href), pages.map(page => './' + page));
      assert.ok(links.every(link => link.tag === 'a' && link.textContent.trim() && !link.target));
      assert.deepEqual(links.filter(link => link.attributes['aria-current'] === 'page').map(link => link.href), ['./' + page]);
      const html = fs.readFileSync(path.join(pwa, page), 'utf8');
      assert.match(html, /<script src="\.\/js\/shared\/window-switching-menu\.js" defer><\/script>/);
      assert.match(html, /class="header-inner"/);
    });
  }

  test('SCRUM-60: Opening, closing and reopening work with storage blocked', () => {
    const { toggle, menu } = boot();
    assert.equal(toggle.type, 'button');
    assert.equal(toggle.attributes['aria-controls'], menu.id);
    assert.equal(menu.hidden, true);
    assert.equal(toggle.attributes['aria-expanded'], 'false');
    for (const open of [true, false, true]) {
      toggle.listeners.click();
      assert.equal(menu.hidden, !open);
      assert.equal(toggle.attributes['aria-expanded'], String(open));
    }
  });

  test('SCRUM-60: Escape restores focus; outside clicks and history restoration close the menu', () => {
    const app = boot();
    app.toggle.listeners.click();
    app.document.listeners.click({ target: app.menu.children[0] });
    assert.equal(app.menu.hidden, false);
    app.container.listeners.keydown({ key: 'Tab' });
    assert.equal(app.menu.hidden, false);
    app.container.listeners.keydown({ key: 'Escape' });
    assert.equal(app.menu.hidden, true);
    assert.equal(app.document.activeElement, app.toggle);
    app.toggle.listeners.click();
    app.document.listeners.click({ target: {} });
    assert.equal(app.menu.hidden, true);
    app.toggle.listeners.click();
    app.window.listeners.pageshow();
    assert.equal(app.menu.hidden, true);
    assert.equal(app.toggle.attributes['aria-expanded'], 'false');
  });

  test('SCRUM-60: The root URL identifies profiles and Portuguese pages use Portuguese labels', () => {
    assert.equal(boot('').menu.children[0].attributes['aria-current'], 'page');
    const app = boot('shopping-list.html', 'pt-PT');
    assert.equal(app.menu.attributes['aria-label'], 'Navegação da aplicação');
    assert.equal(app.menu.children[5].textContent, 'Lista de compras');
  });

  test('SCRUM-60: Every menu destination and the shared script belong to the offline shell', () => {
    const context = { self: { addEventListener() {} } };
    vm.runInNewContext(fs.readFileSync(path.join(pwa, 'service-worker.js'), 'utf8') + '\nthis.files = APP_FILES;', context);
    for (const file of [...pages, 'js/shared/window-switching-menu.js']) {
      assert.ok(context.files.includes('./' + file), `${file} missing from offline shell`);
      assert.ok(fs.existsSync(path.join(pwa, file)));
    }
  });

  describe('Onboarding navigation', () => {
    const profileSource = fs.readFileSync(path.join(__dirname, '..', 'js/household/profiles.js'), 'utf8');
    const appSource = fs.readFileSync(path.join(__dirname, '..', 'js/household/app.js'), 'utf8');
    const KEY = 'smartPantry.households.v1';

    function bootProfiles(storage = new Map(), failWrites = false) {
      function element() {
        return {
          value: '',
          hidden: false,
          textContent: '',
          dataset: {},
          children: [],
          listeners: {},
          checkedAllergies: [],
          appendChild(child) { this.children.push(child); },
          replaceChildren(...children) { this.children = children; },
          addEventListener(type, handler) { this.listeners[type] = handler; },
          setAttribute() {},
          reset() {},
          focus() {},
          querySelectorAll(selector) {
            if (selector === 'input[name="allergies"]') {
              return ['Milk', 'Eggs', 'Peanuts', 'Tree nuts', 'Wheat', 'Soy', 'Fish', 'Shellfish', 'Sesame']
                .map((val) => ({ value: val, checked: false }));
            }
            if (selector === 'input[name="allergies"]:checked') {
              return this.checkedAllergies.map((val) => ({ value: val }));
            }
            return [];
          }
        };
      }

      const fields = new Map();
      const get = (id) => {
        if (!fields.has(id)) fields.set(id, element());
        return fields.get(id);
      };

      const context = vm.createContext({
        document: { getElementById: get, createElement: element },
        window: {
          localStorage: {
            getItem: (key) => storage.get(key) ?? null,
            setItem(key, value) {
              if (failWrites) throw new Error('Storage blocked');
              storage.set(key, value);
            }
          },
          scrollTo() {},
          crypto: { randomUUID: () => 'new-profile-id' }
        },
        navigator: {}
      });

      vm.runInContext(profileSource, context, { filename: 'js/household/profiles.js' });
      vm.runInContext(appSource, context, { filename: 'js/household/app.js' });

      return {
        get,
        storage,
        submitForm({ name, servings, lifestyle = 'omnivore', allergies = [], excluded = '' }) {
          get('household-name').value = name;
          get('serving-count').value = String(servings);
          get('dietary-lifestyle').value = lifestyle;
          get('household-form').checkedAllergies = allergies;
          get('excluded-ingredients').value = excluded;
          get('household-form').listeners.submit({ preventDefault() {} });
        }
      };
    }

    function seeded(households, activeHouseholdId = 'family') {
      return new Map([
        [KEY, JSON.stringify({ version: 1, households, activeHouseholdId })]
      ]);
    }

    test('US-25: Required onboarding hides navigation until the first profile is successfully saved', () => {
      for (const storage of [new Map(), seeded([]), new Map([[KEY, 'invalid JSON']]), seeded([{ id: 'invalid' }])]) {
        const app = bootProfiles(storage);
        assert.equal(app.get('window-navigation').hidden, true);
        app.submitForm({ name: 'Home', servings: '' });
        assert.equal(app.get('window-navigation').hidden, true);
        app.submitForm({ name: 'Home', servings: 2 });
        assert.equal(app.get('window-navigation').hidden, false);
        assert.equal(bootProfiles(storage).get('window-navigation').hidden, false);
      }
    });

    test('US-25: A failed first-profile save keeps navigation hidden', () => {
      const app = bootProfiles(new Map(), true);
      app.submitForm({ name: 'Home', servings: 2 });
      assert.equal(app.get('form-error').hidden, false);
      assert.equal(app.get('window-navigation').hidden, true);
    });

  });

  describe('Saved-recipe menu count', () => {
    const discoverySource = fs.readFileSync(path.join(__dirname, '..', 'js/recipes/generated-recipes.js'), 'utf8');
    const bookSource = fs.readFileSync(path.join(__dirname, '..', 'js/recipes/recipe-book.js'), 'utf8');
    const SAVED = 'smartPantry.generatedRecipes.v1';
    const recipe = { title: 'Arroz de tomate', servings: 3, prepMinutes: 5, cookMinutes: 10, totalMinutes: 15,
      ingredients: [{ name: 'tomate', quantity: 100, unit: 'g', sourceIndex: 0 }], steps: ['Corta o tomate.', 'Junta o arroz.'] };
    const tick = () => new Promise((resolve) => setImmediate(resolve));

    // Exercise real event handlers with the same minimal DOM approach as the profile tests.
    function bootDiscovery({ storage = new Map(), reply = () => ({ status: 'ready', recipe }), online = true, household = true, failWrites = false, failReads = false, page = 'discovery', deferredMenu = false } = {}) {
      function element(tag = '') {
        return {
          tag, open: false, value: '', hidden: false, disabled: false, checked: false, textContent: '', dataset: {}, children: [], listeners: {}, style: {}, attributes: {},
          append(...children) { this.children.push(...children); },
          replaceChildren(...children) { this.children = children; },
          addEventListener(type, handler) { this.listeners[type] = handler; },
          setAttribute(key, value) { this.attributes[key] = value; },
          querySelectorAll(selector) {
            const all = this.children.flatMap((child) => [child, ...child.querySelectorAll('*')]);
            if (selector === 'input:checked') return all.filter((child) => child.tag === 'input' && child.checked);
            if (selector === 'input, button') return all.filter((child) => ['input', 'button'].includes(child.tag));
            return all;
          }
        };
      }
      const fields = new Map();
      let menuReady = !deferredMenu;
      const get = (id) => {
        if (id === 'saved-recipes-link' && !menuReady) return null;
        if (page === 'discovery' && ['saved-recipes', 'saved-search', 'saved-status'].includes(id)) return null;
        if (page === 'saved' && id === 'saved-recipes-link') return null;
        if (!fields.has(id)) fields.set(id, element());
        return fields.get(id);
      };
      const active = household ? { id: 'home', name: 'Casa', servings: 2, lifestyle: 'vegan', allergies: ['Peanuts'], excludedIngredients: ['cogumelos'] } : null;
      const calls = [];
      const windowListeners = {};
      const localStorage = { getItem: (key) => { if (failReads) throw new Error('unavailable'); return storage.get(key) ?? null; }, setItem(key, value) { if (failWrites) throw new Error('full'); storage.set(key, value); } };
      const context = vm.createContext({
        document: { getElementById: get, createElement: element, createTextNode: (text) => Object.assign(element(), { textContent: text }) },
        window: { SmartPantryProfiles: { readStoredState: () => ({ households: active ? [active] : [], activeHouseholdId: active?.id }), renderSwitcher() {} },
          addEventListener: (type, handler) => { const previous = windowListeners[type]; windowListeners[type] = (event) => { previous?.(event); handler(event); }; } },
        localStorage, navigator: { onLine: online }, AbortController, setTimeout, clearTimeout,
        fetch: async (url, options) => {
          const data = JSON.parse(options.body);
          calls.push(data);
          const result = await reply(data);
          return { ok: !result.error, json: async () => result };
        }
      });
      vm.runInContext(bookSource, context);
      if (page === 'discovery') vm.runInContext(discoverySource, context);
      const app = {
        get, storage, calls, active, windowListeners,
        mountMenu(label) {
          menuReady = true;
          get('saved-recipes-link').dataset.savedRecipesLabel = label;
          windowListeners.pageshow();
        },
        click(id) { get(id).listeners.click(); },
        add(name = 'arroz cozido', amount = '200 g') { get('leftover-name').value = name; get('leftover-amount').value = amount; app.click('add-leftover'); },
        async submit(servings = '3') { get('generation-servings').value = servings; get('generate-form').listeners.submit({ preventDefault() {} }); await tick(); },
        text(node) { return node.textContent + node.children.map((child) => app.text(child)).join(' '); }
      };
      return app;
    }

    test('US-25: Discovery menu shows a saved-recipe count, updated after saving without rendering the collection', async () => {
      const app = bootDiscovery();
      assert.equal(app.get('saved-recipes-link').textContent, 'Receitas Guardadas (0)');
      app.add();
      await app.submit();
      const save = app.get('generated-recipe').children[0].children.find((child) => child.dataset.testid === 'save-generated-recipe');
      save.listeners.click();
      assert.equal(app.get('saved-recipes-link').textContent, 'Receitas Guardadas (1)');
      save.listeners.click();
      assert.equal(JSON.parse(app.storage.get(SAVED)).length, 1);
      assert.equal(app.get('saved-recipes'), null);
    });

    test('US-25: Saved-recipe menu count initializes after the deferred menu mounts and keeps its language', () => {
      const storage = new Map([[SAVED, JSON.stringify([recipe])]]);
      const before = new Map(storage);
      const app = bootDiscovery({ storage, deferredMenu: true });
      assert.equal(app.get('saved-recipes-link'), null);
      app.mountMenu('Saved recipes');
      assert.equal(app.get('saved-recipes-link').textContent, 'Saved recipes (1)');
      assert.deepEqual(storage, before);
    });

  });
});
