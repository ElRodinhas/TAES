/* Shared recipe storage/rendering and the saved-recipes page. Existing data stays unchanged. */
(() => {
  'use strict';
  const STORAGE_KEY = 'smartPantry.generatedRecipes.v1';
  const $ = (id) => (typeof document !== 'undefined' ? document.getElementById(id) : null);
  function element(tag, text) {
    const node = document.createElement(tag);
    if (text !== undefined) node.textContent = text;
    return node;
  }
  function isRecipe(recipe) {
    return recipe && typeof recipe.title === 'string' && Number.isInteger(recipe.servings) && recipe.servings >= 1 && recipe.servings <= 30 &&
      ['prepMinutes', 'cookMinutes', 'totalMinutes'].every((key) => Number.isInteger(recipe[key]) && recipe[key] >= 0) && recipe.totalMinutes > 0 &&
      (recipe.cookedCount === undefined || (Number.isInteger(recipe.cookedCount) && recipe.cookedCount >= 0)) &&
      Array.isArray(recipe.ingredients) && recipe.ingredients.length > 0 && recipe.ingredients.every((item) =>
        item && typeof item.name === 'string' && typeof item.quantity === 'number' && Number.isFinite(item.quantity) && item.quantity > 0 && typeof item.unit === 'string' && (item.sourceIndex === null || Number.isInteger(item.sourceIndex))) &&
      Array.isArray(recipe.steps) && recipe.steps.length > 0 && recipe.steps.every((step) => typeof step === 'string' && step.trim());
  }
  const getPreparationCount = (recipe) => (Number.isInteger(recipe?.cookedCount) && recipe.cookedCount >= 0 ? recipe.cookedCount : 0);
  const formatPreparationCount = (count) => `Preparada: ${count} ${count === 1 ? 'vez' : 'vezes'}`;
  function readSaved() {
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
    if (!Array.isArray(stored) || !stored.every(isRecipe)) throw new Error('STORAGE');
    return stored;
  }
  function markRecipePrepared(recipeIndex) {
    const saved = readSaved();
    if (!saved[recipeIndex]) throw new Error('NOT_FOUND');
    const nextCount = getPreparationCount(saved[recipeIndex]) + 1;
    saved[recipeIndex] = { ...saved[recipeIndex], cookedCount: nextCount };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(saved));
    return nextCount;
  }
  function recipeDetails(recipe, headingTag = 'h3', options = {}) {
    const content = element('div');
    content.className = 'recipe-details';
    content.append(element('p', `${recipe.servings} porções · Preparação: ${recipe.prepMinutes} min · Cozedura: ${recipe.cookMinutes} min · Total: ${recipe.totalMinutes} min`));
    const prepBar = element('p');
    const countEl = element('strong', formatPreparationCount(getPreparationCount(recipe)));
    countEl.dataset.testid = 'recipe-prep-count';
    prepBar.append(countEl);
    if (typeof options.onMarkPrepared === 'function') {
      const btn = element('button', 'Preparar');
      btn.type = 'button';
      btn.className = 'button button-secondary';
      if (btn.style) btn.style.marginLeft = '12px';
      btn.dataset.testid = 'btn-mark-prepared';
      btn.addEventListener('click', () => { countEl.textContent = formatPreparationCount(options.onMarkPrepared()); });
      prepBar.append(btn);
    }
    content.append(prepBar);
    const ingredients = element('ul');
    recipe.ingredients.forEach((item) => ingredients.append(element('li', `${item.quantity.toLocaleString('pt-PT')} ${item.unit} de ${item.name}${item.sourceIndex === null ? ' — Em falta' : ''}`)));
    const steps = element('ol');
    recipe.steps.forEach((step) => steps.append(element('li', step)));
    content.append(element(headingTag, 'Ingredientes'), ingredients, element(headingTag, 'Preparação'), steps);
    content.append(element('p', 'Receita gerada por IA. Confirma os ingredientes e rótulos, sobretudo em caso de alergia.'));
    return content;
  }
  function updateSavedLink() {
    const link = $('saved-recipes-link');
    if (!link) return;
    try { link.textContent = `Receitas Guardadas (${readSaved().length})`; }
    catch { link.textContent = 'Receitas Guardadas'; }
  }
  function saveRecipe(recipe) {
    if (!isRecipe(recipe)) throw new Error('STORAGE');
    const saved = readSaved();
    if (!saved.some((item) => JSON.stringify(item) === JSON.stringify(recipe))) saved.push(recipe);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(saved));
    updateSavedLink();
  }
  const normalize = (text) => text.trim().toLocaleLowerCase('pt-PT').normalize('NFD').replace(/\p{M}/gu, '');




  const COLLECTIONS_KEY = 'smartPantry.collections.v1';

  function readCollections() {
    try {
      return JSON.parse(localStorage.getItem(COLLECTIONS_KEY)) || [];
    } catch {
      return [];
    }
  }

  function saveCollections(collections) {
    localStorage.setItem(COLLECTIONS_KEY, JSON.stringify(collections));
    renderCollections();
    renderSaved();
  }

  function createCollection(name) {
    if (!name || !name.trim()) return;
    const collections = readCollections();
    collections.push({ id: 'col-' + Date.now(), name: name.trim(), recipeIds: [] });
    saveCollections(collections);
  }

  function renderCollections() {
    const container = $('collections-container');
    if (!container) return;

    const collections = readCollections();

    const activeFilter = localStorage.getItem('smartPantry.activeCollectionFilter');

    container.innerHTML = '';

    if (collections.length === 0) {
      container.innerHTML = '<p>Ainda não tens coleções. Cria uma para organizar as tuas receitas.</p>';
      return;
    }

    collections.forEach(col => {
      const btn = element('button', col.name);
      const isActive = activeFilter === col.name;

      btn.className = `button button-secondary collection-btn ${isActive ? 'active-collection' : ''}`;
      btn.dataset.collectionName = col.name;
      btn.style.margin = '5px';
      btn.addEventListener('click', () => {
        localStorage.setItem('smartPantry.activeCollectionFilter', col.name);
        renderSaved();
        renderCollections();
      });
      container.appendChild(btn);
    });

    const clearBtn = element('button', 'Mostrar Todas');
    clearBtn.className = `button button-primary ${!activeFilter ? 'active-collection' : ''}`;
    clearBtn.style.margin = '5px';
    clearBtn.addEventListener('click', () => {
      localStorage.removeItem('smartPantry.activeCollectionFilter');
      renderSaved();
      renderCollections();
    });
    container.appendChild(clearBtn);
  }

  function renderSaved() {
    const list = $('saved-recipes');
    if (!list) return;
    list.replaceChildren();
    try {
      const saved = readSaved();
      const query = normalize($('saved-search').value);
      let matches = saved.map((recipe, index) => ({ recipe, index })).filter(({ recipe }) => normalize(recipe.title).includes(query));

      const activeCollection = localStorage.getItem('smartPantry.activeCollectionFilter');
      if (activeCollection) {
        const collections = readCollections();
        const collection = collections.find(c => c.name === activeCollection);
        if (collection) {
          matches = matches.filter(({ recipe }) => collection.recipeIds.includes(recipe.title));
        }
      }

      $('saved-status').textContent = query ? `${matches.length} de ${saved.length} receitas` : `${saved.length} ${saved.length === 1 ? 'receita guardada' : 'receitas guardadas'}`;
      if (!saved.length) {
        list.append(element('p', 'Ainda não guardaste receitas. Procura ou gera uma receita para começar.'));
      } else if (!matches.length) {
        list.append(element('p', 'Não foram encontradas receitas com esse título.'));
      } else {
        matches.forEach(({ recipe, index }) => {
          const card = element('details');
          card.className = 'household-card saved-recipe';
          card.dataset.testid = 'saved-recipe';
          const summary = element('summary');
          summary.dataset.testid = 'saved-recipe-summary';
          summary.append(element('h2', recipe.title), element('p', `${recipe.servings} porções · ${recipe.totalMinutes} min`));
          const content = recipeDetails(recipe, 'h3', { onMarkPrepared: () => markRecipePrepared(index) });
          content.dataset.testid = 'saved-recipe-details';

          const consumeBtn = element('button', 'Confirmar Consumo');
          consumeBtn.className = 'button button-primary btn-confirm-consumption';
          consumeBtn.dataset.recipeTitle = recipe.title;
          if (consumeBtn.style) {
            consumeBtn.style.marginTop = '15px';
            consumeBtn.style.width = '100%';
          }
          content.append(consumeBtn);

          const collections = readCollections();
          const recipeCollections = collections.filter(c => c.recipeIds.includes(recipe.title));
          const collectionSelector = element('select');
          collectionSelector.className = 'collection-selector';
          collectionSelector.style.marginTop = '10px';
          collectionSelector.style.padding = '5px';
          collectionSelector.dataset.recipeTitle = recipe.title;

          const defaultOption = element('option', 'Adicionar à coleção...');
          defaultOption.value = '';
          collectionSelector.appendChild(defaultOption);

          collections.forEach(col => {
            const option = element('option', col.name);
            option.value = col.name;
            if (col.recipeIds.includes(recipe.title)) option.selected = true;
            collectionSelector.appendChild(option);
          });

          collectionSelector.addEventListener('change', (e) => {
            const selectedCollection = e.target.value;
            const collections = readCollections();

            collections.forEach(col => {
              col.recipeIds = col.recipeIds.filter(title => title !== recipe.title);
            });

            if (selectedCollection) {
              const col = collections.find(c => c.name === selectedCollection);
              if (col && !col.recipeIds.includes(recipe.title)) {
                col.recipeIds.push(recipe.title);
                saveCollections(collections);
              }
            }
            saveCollections(collections);
          });

          content.appendChild(collectionSelector);

          card.append(summary, content);
          list.append(card);
        });
      }
    } catch {
      $('saved-status').textContent = 'Não foi possível ler as receitas guardadas neste dispositivo.';
    }
  }
  const api = { isRecipe, saveRecipe, recipeDetails, getPreparationCount, formatPreparationCount, markRecipePrepared };
  if (typeof window !== 'undefined') {
    window.SmartPantryRecipeBook = api;
    $('saved-search')?.addEventListener('input', renderSaved);
    window.addEventListener('storage', (event) => { if (event.key === STORAGE_KEY || event.key === null) { updateSavedLink(); renderSaved(); } });
    updateSavedLink();
    renderSaved();
    if ($('saved-recipes') && 'serviceWorker' in navigator) navigator.serviceWorker.register('./service-worker.js').catch(() => { });

    if (typeof document !== 'undefined' && typeof document.addEventListener === 'function') {
      document.addEventListener('DOMContentLoaded', () => {
        const listContainer = $('saved-recipes');
        if (listContainer) {
          listContainer.addEventListener('click', (e) => {
            if (e.target.classList.contains('btn-confirm-consumption')) {
              const recipeTitle = e.target.dataset.recipeTitle;
              const saved = readSaved();
              const recipe = saved.find(r => r.title === recipeTitle);
              if (recipe && recipe.ingredients) {
                updatePantryAfterConsumption(recipe.ingredients);
                alert('Consumo confirmado! A despensa foi atualizada.');
              }
            }
          });
        }
      });
    }
  }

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

    if (warnings.length > 0) {
      alert(warnings.join('\n'));
    }

    if (typeof renderPantry === 'function') {
      renderPantry();
    }
  }

  if (typeof module !== 'undefined' && module.exports) module.exports = api;

  if (typeof window !== 'undefined') {
    document.addEventListener('DOMContentLoaded', () => {
      const createBtn = $('btn-create-collection');
      if (createBtn) {
        createBtn.addEventListener('click', () => {
          const input = $('new-collection-name');
          if (input && input.value.trim()) {
            createCollection(input.value);
            input.value = '';
          }
        });
      }
      renderCollections();
    });
  }

  api.createCollection = createCollection;
  api.renderCollections = renderCollections;

})();