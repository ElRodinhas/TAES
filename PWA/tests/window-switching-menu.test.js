const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

const pwa = path.join(__dirname, '..');
const source = fs.readFileSync(path.join(pwa, 'window-switching-menu.js'), 'utf8');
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
  vm.runInNewContext(source, context, { filename: 'window-switching-menu.js' });
  const container = header.children[0];
  const [toggle, menu] = container.children;
  return { document, window, container, toggle, menu };
}

describe('US-25: Window switching menu', () => {
  for (const page of pages) {
    test(`SCRUM-60: ${page}: all destinations are real links and the current page is identified`, () => {
      const app = boot(page);
      const links = app.menu.children;
      assert.deepEqual(links.map(link => link.href), pages.map(page => './' + page));
      assert.ok(links.every(link => link.tag === 'a' && link.textContent.trim() && !link.target));
      assert.deepEqual(links.filter(link => link.attributes['aria-current'] === 'page').map(link => link.href), ['./' + page]);
      const html = fs.readFileSync(path.join(pwa, page), 'utf8');
      assert.match(html, /<script src="\.\/window-switching-menu\.js" defer><\/script>/);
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
    for (const file of [...pages, 'window-switching-menu.js']) {
      assert.ok(context.files.includes('./' + file), `${file} missing from offline shell`);
      assert.ok(fs.existsSync(path.join(pwa, file)));
    }
  });
});
