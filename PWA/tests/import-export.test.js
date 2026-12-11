const { test, describe } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

describe('US-20: Application state backup and restore', () => {
  describe('Export', () => {
    const source = fs.readFileSync(path.join(__dirname, '..', 'js/backup/import-export.js'), 'utf8');
    const PROFILE_KEY = 'smartPantry.households.v1';
    const PANTRY_KEY = 'smartPantry_inventory';
    const profiles = { version: 1, activeHouseholdId: 'guests', households: [
      { id: 'family', name: 'Família 🥕', servings: 4, lifestyle: 'omnivore', allergies: [], excludedIngredients: [] },
      { id: 'guests', name: 'Guests', servings: 2, lifestyle: 'vegan', allergies: ['Soy'], excludedIngredients: ['garlic'] }
    ] };
    const pantry = [{ id: 'rice', name: 'Rice', quantity: 2, barcode: '0012345678905', category: 'Grains', expiry: '2027-01-01', futureField: { unit: 'kg' } }];
    const seeded = () => new Map([[PROFILE_KEY, JSON.stringify(profiles)], [PANTRY_KEY, JSON.stringify(pantry)], ['unrelated', 'private value']]);

    function boot(storage = seeded(), options = {}) {
      const elements = new Map(['export-data', 'export-error', 'export-status', 'import-data', 'import-file'].map((id) => [id, {
        hidden: true, textContent: '', addEventListener(type, handler) { this[type] = handler; }
      }]));
      const downloads = [], blobs = [], revoked = [], timers = [], links = [];
      const context = vm.createContext({
        window: { localStorage: { getItem(key) {
          if (options.blockRead) throw new Error('Storage blocked');
          return storage.get(key) ?? null;
        } } },
        document: {
          getElementById: (id) => elements.get(id), body: { appendChild() {} },
          createElement() {
            const link = { click() {
              if (options.blockDownload) throw new Error('Download blocked');
              downloads.push({ href: this.href, filename: this.download });
            }, remove() { this.removed = true; } };
            links.push(link);
            return link;
          }
        },
        Blob, URL: { createObjectURL(blob) { blobs.push(blob); return 'blob:backup'; }, revokeObjectURL(url) { revoked.push(url); } },
        setTimeout(callback) { timers.push(callback); }
      });
      vm.runInContext(source, context);
      return { context, elements, downloads, blobs, revoked, timers, links,
        click() { elements.get('export-data').click(); } };
    }

    test('SCRUM-38: Download preserves all saved fields, active selection, Unicode and barcode zeros', async () => {
      const storage = seeded(), before = new Map(storage), app = boot(storage);
      app.click();
      assert.equal(app.downloads.length, 1);
      assert.match(app.downloads[0].filename, /^smartpantry-backup-.*\.json$/);
      assert.equal(app.blobs[0].type, 'application/json');
      const result = JSON.parse(await app.blobs[0].text());
      assert.equal(result.application, 'SmartPantry');
      assert.equal(result.schemaVersion, 1);
      assert.equal(new Date(result.exportedAt).toISOString(), result.exportedAt);
      assert.deepEqual(result.data, { profiles, pantryStock: pantry });
      assert.deepEqual(storage, before);
      assert.equal(app.links[0].removed, true);
      assert.deepEqual(app.revoked, []);
      app.timers[0]();
      assert.deepEqual(app.revoked, ['blob:backup']);
      assert.equal(app.elements.get('export-error').hidden, true);
      assert.match(app.elements.get('export-status').textContent, /Check your browser downloads/);
    });

    test('SCRUM-38: First launch exports documented empty values without saving them', async () => {
      const storage = new Map(), app = boot(storage);
      app.click();
      const result = JSON.parse(await app.blobs[0].text());
      assert.deepEqual(result.data, { profiles: { version: 1, households: [], activeHouseholdId: null }, pantryStock: [] });
      assert.equal(storage.size, 0);
    });

    test('SCRUM-38: Export reads fresh storage each time and includes new nested fields automatically', async () => {
      const storage = seeded(), app = boot(storage);
      app.click();
      storage.set(PANTRY_KEY, JSON.stringify([...pantry, { name: 'Beans', quantity: 5, extra: ['new'] }]));
      app.click();
      assert.deepEqual(JSON.parse(await app.blobs[1].text()).data.pantryStock, [...pantry, { name: 'Beans', quantity: 5, extra: ['new'] }]);
    });

    for (const key of [PROFILE_KEY, PANTRY_KEY]) {
      test(`SCRUM-38: Invalid JSON in ${key} blocks the entire download and can be retried`, () => {
        const storage = seeded();
        storage.set(key, '{broken');
        const before = new Map(storage), app = boot(storage);
        app.click();
        assert.equal(app.downloads.length, 0);
        assert.equal(app.blobs.length, 0);
        assert.equal(app.elements.get('export-error').hidden, false);
        assert.equal(app.elements.get('export-status').textContent, '');
        assert.deepEqual(storage, before);
        storage.delete(key);
        app.click();
        assert.equal(app.downloads.length, 1);
        assert.equal(app.elements.get('export-error').hidden, true);
      });
    }

    for (const option of ['blockRead', 'blockDownload']) {
      test(`SCRUM-38: ${option} shows an error and preserves saved data`, () => {
        const storage = seeded(), before = new Map(storage), app = boot(storage, { [option]: true });
        app.click();
        assert.equal(app.downloads.length, 0);
        assert.equal(app.elements.get('export-error').hidden, false);
        assert.deepEqual(storage, before);
        if (option === 'blockDownload') {
          assert.equal(app.links[0].removed, true);
          app.timers[0]();
          assert.deepEqual(app.revoked, ['blob:backup']);
        }
      });
    }
  });

  describe('Import', () => {
    const read = (name) => fs.readFileSync(path.join(__dirname, '..', name), 'utf8');
    const PROFILE_KEY = 'smartPantry.households.v1';
    const PANTRY_KEY = 'smartPantry_inventory';
    const profiles = { version: 1, activeHouseholdId: 'guests', households: [
      { id: 'family', name: 'Família 🥕', servings: 4, lifestyle: 'omnivore', allergies: [], excludedIngredients: [] },
      { id: 'guests', name: 'Guests', servings: 2, lifestyle: 'vegan', allergies: ['Soy'], excludedIngredients: ['garlic'], futureField: ['keep me'] }
    ] };
    const pantry = [{ id: 'rice', name: 'Rice', quantity: '2', barcode: '012345678905', category: 'Grains', expiry: '2027-01-01', extra: { unit: 'kg' } }];
    const backup = () => ({ application: 'SmartPantry', schemaVersion: 1, exportedAt: '2026-11-13T12:00:00.000Z', data: structuredClone({ profiles, pantryStock: pantry }) });
    const saved = () => new Map([[PROFILE_KEY, '{"old":"profiles"}'], [PANTRY_KEY, '[]'], ['unrelated', 'keep me']]);

    function boot(storage = saved(), options = {}) {
      const elements = new Map(), writes = [];
      let reloads = 0, confirmations = 0;
      function get(id) {
        if (!elements.has(id)) elements.set(id, {
          hidden: true, textContent: '', value: '', files: [], disabled: false,
          addEventListener(type, handler) { this[type] = handler; }
        });
        return elements.get(id);
      }
      const localStorage = {
        getItem(key) {
          if (options.blockRead) throw new Error('Storage blocked');
          return storage.get(key) ?? null;
        },
        setItem(key, value) {
          if (key === options.failKey || (options.failRollback && writes.length > 0)) throw new Error('Quota exceeded');
          writes.push(key);
          storage.set(key, value);
        },
        removeItem(key) { storage.delete(key); }
      };
      const context = vm.createContext({
        window: { localStorage, confirm() { confirmations++; return options.confirm !== false; }, location: { reload() { reloads++; } } },
        document: { getElementById: get }, console
      });
      for (const name of ['js/household/profiles.js', 'js/scanner/barcode-validation.js', 'js/backup/import-export.js']) vm.runInContext(read(name), context);
      return { context, storage, writes, get, api: context.window.SmartPantryExport,
        get reloads() { return reloads; }, get confirmations() { return confirmations; },
        async choose(content, rejectRead = false) {
          get('import-file').files = [{ async text() { if (rejectRead) throw new Error('Unreadable'); return content; } }];
          await get('import-file').change();
        }
      };
    }

    test('SCRUM-38: Real export/import round trip preserves all fields, active profile and unrelated data', async () => {
      const original = new Map([[PROFILE_KEY, JSON.stringify(profiles)], [PANTRY_KEY, JSON.stringify(pantry)]]);
      const source = boot(original);
      const json = JSON.stringify(source.api.createSnapshot(source.context.window.localStorage));
      const app = boot();
      await app.choose(json);
      assert.deepEqual(JSON.parse(app.storage.get(PROFILE_KEY)), profiles);
      assert.deepEqual(JSON.parse(app.storage.get(PANTRY_KEY)), pantry);
      assert.equal(app.storage.get('unrelated'), 'keep me');
      assert.equal(app.context.window.SmartPantryProfiles.readStoredState().activeHouseholdId, 'guests');
      assert.equal(app.reloads, 1);
      assert.equal(app.confirmations, 1);
      assert.equal(app.get('import-file').value, '');
      assert.equal(app.get('import-data').disabled, false);
    });

    test('SCRUM-38: Restore works on first launch, and an empty exported backup restores onboarding state', async () => {
      const app = boot(new Map());
      await app.choose(JSON.stringify(backup()));
      assert.deepEqual(JSON.parse(app.storage.get(PROFILE_KEY)), profiles);
      const empty = boot(new Map());
      await empty.choose(JSON.stringify(empty.api.createSnapshot(empty.context.window.localStorage)));
      assert.equal(empty.context.window.SmartPantryProfiles.readStoredState().households.length, 0);
      assert.equal(empty.reloads, 1, empty.get('import-error').textContent);
    });

    test('SCRUM-38: Cancelling confirmation and cancelling the file picker leave storage untouched', async () => {
      const app = boot(saved(), { confirm: false }), before = new Map(app.storage);
      await app.get('import-file').change();
      assert.equal(app.confirmations, 0);
      await app.choose(JSON.stringify(backup()));
      assert.deepEqual(app.storage, before);
      assert.equal(app.writes.length, 0);
      assert.equal(app.reloads, 0);
      assert.match(app.get('import-status').textContent, /cancelled/);
    });

    const invalidCases = [
      ['wrong application', (s) => { s.application = 'Other'; }],
      ['new schema version', (s) => { s.schemaVersion = 2; }],
      ['missing timestamp', (s) => { delete s.exportedAt; }],
      ['missing section', (s) => { delete s.data.pantryStock; }],
      ['unknown section', (s) => { s.data.futureFeature = []; }],
      ['invalid profile servings', (s) => { s.data.profiles.households[0].servings = 0; }],
      ['unknown active profile', (s) => { s.data.profiles.activeHouseholdId = 'missing'; }],
      ['duplicate profile id', (s) => { s.data.profiles.households[1].id = 'family'; }],
      ['invalid pantry shape', (s) => { s.data.pantryStock = {}; }],
      ['missing pantry name', (s) => { delete s.data.pantryStock[0].name; }],
      ['invalid quantity', (s) => { s.data.pantryStock[0].quantity = '2"><img src=x>'; }],
      ['zero quantity', (s) => { s.data.pantryStock[0].quantity = 0; }],
      ['impossible date', (s) => { s.data.pantryStock[0].expiry = '2026-02-30'; }],
      ['bad barcode check digit', (s) => { s.data.pantryStock[0].barcode = '012345678906'; }],
      ['numeric barcode', (s) => { s.data.pantryStock[0].barcode = 12345678905; }],
      ['duplicate pantry id', (s) => { s.data.pantryStock.push(s.data.pantryStock[0]); }],
      ['barcode belongs to different product', (s) => { s.data.pantryStock.push({ ...s.data.pantryStock[0], id: 'other', name: 'Beans' }); }]
    ];
    for (const [name, change] of invalidCases) {
      test(`SCRUM-38: Rejects ${name} before confirmation or writes`, async () => {
        const app = boot(), before = new Map(app.storage), snapshot = backup();
        change(snapshot);
        await app.choose(JSON.stringify(snapshot));
        assert.deepEqual(app.storage, before);
        assert.equal(app.writes.length, 0);
        assert.equal(app.confirmations, 0);
        assert.equal(app.reloads, 0);
        assert.equal(app.get('import-error').hidden, false);
      });
    }

    test('SCRUM-38: Malformed JSON, null and unreadable files report errors and allow another selection', async () => {
      const app = boot(), before = new Map(app.storage);
      for (const [content, failRead] of [['{bad', false], ['null', false], ['', true]]) {
        await app.choose(content, failRead);
        assert.equal(app.get('import-error').hidden, false);
        assert.equal(app.get('import-file').disabled, false);
        assert.deepEqual(app.storage, before);
      }
      await app.choose(JSON.stringify(backup()));
      assert.equal(app.get('import-error').hidden, true);
      assert.equal(app.reloads, 1);
    });

    for (const firstLaunch of [false, true]) {
      test(`SCRUM-38: Second storage write failure restores previous data (first launch: ${firstLaunch})`, async () => {
        const app = boot(firstLaunch ? new Map() : saved(), { failKey: PANTRY_KEY });
        const before = new Map(app.storage);
        await app.choose(JSON.stringify(backup()));
        assert.deepEqual(app.storage, before);
        assert.match(app.get('import-error').textContent, /previous data was restored/);
        assert.equal(app.reloads, 0);
      });
    }

    test('SCRUM-38: Blocked reads cause no writes, and rollback failure is reported explicitly', async () => {
      const blocked = boot(saved(), { blockRead: true }), before = new Map(blocked.storage);
      await blocked.choose(JSON.stringify(backup()));
      assert.deepEqual(blocked.storage, before);
      assert.equal(blocked.writes.length, 0);
      assert.equal(blocked.get('import-error').hidden, false);
      const failedRollback = boot(saved(), { failRollback: true });
      await failedRollback.choose(JSON.stringify(backup()));
      assert.match(failedRollback.get('import-error').textContent, /could not be fully restored/);
      assert.equal(failedRollback.reloads, 0);
    });

    test('SCRUM-38: Imported markup is displayed as pantry text rather than inserted as HTML', async () => {
      const app = boot(), snapshot = backup();
      snapshot.data.pantryStock[0].name = '<img src=x onerror="alert(1)">';
      snapshot.data.pantryStock[0].category = '<b>Grains</b>';
      snapshot.data.pantryStock[0].id = 'rice" onclick="alert(1)';
      await app.choose(JSON.stringify(snapshot));
      app.context.localStorage = app.context.window.localStorage;
      app.context.obterEstadoValidade = () => null;
      app.context.document.addEventListener = () => {};
      vm.runInContext(read('js/shared/ingredient-units.js'), app.context);
      vm.runInContext(read('js/pantry/pantry.js'), app.context);
      app.context.renderPantry();
      const html = app.get('pantry-list').innerHTML;
      assert.ok(html.includes('&lt;img src=x onerror=&quot;alert(1)&quot;&gt;'));
      assert.ok(html.includes('&lt;b&gt;Grains&lt;/b&gt;'));
      assert.ok(!html.includes('<img'));
      assert.ok(!html.includes('data-id="rice" onclick='));
    });

    test('SCRUM-62: Fractional pantry amounts and units survive backup export and import', async () => {
      const source = boot(new Map([[PROFILE_KEY, JSON.stringify(profiles)], [PANTRY_KEY, JSON.stringify([
        { ...pantry[0], quantity: 0.5, unit: 'kg' }
      ])]]));
      const snapshot = source.api.createSnapshot(source.context.window.localStorage);
      const target = boot();
      await target.choose(JSON.stringify(snapshot));
      assert.equal(target.reloads, 1);
      assert.deepEqual(JSON.parse(target.storage.get(PANTRY_KEY)), [{ ...pantry[0], quantity: 0.5, unit: 'kg' }]);
    });
  });
});
