/* Shared recipe storage/rendering and the saved-recipes page. Existing data stays unchanged. */
(() => {
  'use strict';
  const STORAGE_KEY = 'smartPantry.generatedRecipes.v1';
  const COLLECTIONS_KEY = 'smartPantry.collections.v1';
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

  function parseStepDurationSeconds(stepText) {
    if (typeof stepText !== 'string') return 0;
    let total = 0;
    const minMatch = stepText.match(/(\d+)\s*(?:minutos?|mins?|minutes?|m\b)/i);
    const secMatch = stepText.match(/(\d+)\s*(?:segundos?|secs?|seconds?|s\b)/i);
    if (minMatch) total += parseInt(minMatch[1], 10) * 60;
    if (secMatch) total += parseInt(secMatch[1], 10);
    return total;
  }

  function formatTimerSeconds(totalSeconds) {
    const safe = Math.max(0, Math.floor(totalSeconds));
    return `${String(Math.floor(safe / 60)).padStart(2, '0')}:${String(safe % 60).padStart(2, '0')}`;
  }

  function createStepTimer(totalSeconds) {
    let remaining = totalSeconds;
    let intervalId = null;
    const box = element('div');
    box.dataset.testid = 'step-timer';
    if (box.style) box.style.cssText = 'display:inline-flex;align-items:center;gap:8px;margin-left:10px;flex-wrap:wrap;';
    const display = element('strong', formatTimerSeconds(remaining));
    display.dataset.testid = 'step-timer-display';
    const startBtn = element('button', 'Iniciar');
    startBtn.type = 'button';
    startBtn.className = 'button button-secondary';
    startBtn.dataset.testid = 'btn-timer-start';
    const pauseBtn = element('button', 'Pausar');
    pauseBtn.type = 'button';
    pauseBtn.className = 'button button-secondary';
    pauseBtn.dataset.testid = 'btn-timer-pause';
    const resetBtn = element('button', 'Reiniciar');
    resetBtn.type = 'button';
    resetBtn.className = 'button button-secondary';
    resetBtn.dataset.testid = 'btn-timer-reset';
    const alertEl = element('span', 'Tempo terminado!');
    alertEl.dataset.testid = 'step-timer-alert';
    alertEl.setAttribute('role', 'alert');
    if (alertEl.style) alertEl.style.cssText = 'color:#b91c1c;font-weight:bold;';
    alertEl.hidden = true;
    const stopInterval = () => { if (intervalId !== null) { clearInterval(intervalId); intervalId = null; } };
    startBtn.addEventListener('click', () => {
      if (intervalId !== null || remaining <= 0) return;
      intervalId = setInterval(() => {
        remaining -= 1;
        display.textContent = formatTimerSeconds(remaining);
        if (remaining <= 0) { stopInterval(); alertEl.hidden = false; }
      }, 1000);
    });
    pauseBtn.addEventListener('click', stopInterval);
    resetBtn.addEventListener('click', () => {
      stopInterval();
      remaining = totalSeconds;
      display.textContent = formatTimerSeconds(remaining);
      alertEl.hidden = true;
    });
    box.append(display, startBtn, pauseBtn, resetBtn, alertEl);
    return box;
  }

  function createConsumptionSummary(recipe, onConfirm, onCancel) {
    const panel = element('section');
    panel.className = 'consumption-summary';
    panel.dataset.testid = 'consumption-summary';
    if (panel.style) {
      panel.style.cssText = 'margin-top:14px;padding:14px;border:1px solid #cbd5e1;border-radius:8px;background:#f8fafc;';
    }

    const title = element('h4', `Resumo de Consumo — ${recipe.title}`);
    title.dataset.testid = 'consumption-summary-title';
    const hint = element('p', 'Confirma ou ajusta as quantidades realmente utilizadas antes de atualizar a despensa:');

    const list = element('ul');
    list.dataset.testid = 'consumption-summary-list';
    if (list.style) list.style.cssText = 'list-style:none;padding:0;margin:10px 0;display:grid;gap:8px;';

    const rows = recipe.ingredients.map((item) => {
      const li = element('li');
      li.dataset.testid = 'consumption-summary-item';
      if (li.style) li.style.cssText = 'display:flex;align-items:center;gap:8px;flex-wrap:wrap;';

      const nameLabel = element('span', `${item.name} (${item.unit}):`);
      nameLabel.dataset.testid = 'consumption-item-name';

      const input = element('input');
      input.type = 'number';
      input.min = '0';
      input.step = 'any';
      input.value = String(item.quantity);
      input.setAttribute('aria-label', `Quantidade consumida de ${item.name}`);
      input.dataset.testid = 'consumption-qty-input';
      input.dataset.ingredientName = item.name;
      if (input.style) input.style.cssText = 'width:90px;padding:4px 6px;';

      li.append(nameLabel, input);
      list.append(li);
      return { ingredient: item, input };
    });

    const actions = element('div');
    if (actions.style) actions.style.cssText = 'display:flex;gap:8px;margin-top:12px;flex-wrap:wrap;';

    const confirmBtn = element('button', 'Confirmar Quantidades');
    confirmBtn.type = 'button';
    confirmBtn.className = 'button button-primary';
    confirmBtn.dataset.testid = 'btn-confirm-summary';
    confirmBtn.addEventListener('click', () => {
      const adjusted = rows
        .map(({ ingredient, input }) => {
          const parsed = Number(input.value);
          const quantity = Number.isFinite(parsed) && parsed >= 0 ? parsed : ingredient.quantity;
          return { ...ingredient, quantity };
        })
        .filter((item) => item.quantity > 0);

      if (typeof onConfirm === 'function') onConfirm(adjusted);
    });

    const cancelBtn = element('button', 'Fechar');
    cancelBtn.type = 'button';
    cancelBtn.className = 'button button-secondary';
    cancelBtn.dataset.testid = 'btn-cancel-summary';
    cancelBtn.addEventListener('click', () => {
      if (typeof onCancel === 'function') onCancel();
      else panel.remove();
    });

    actions.append(confirmBtn, cancelBtn);
    panel.append(title, hint, list, actions);
    return panel;
  }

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

  // Saved recipes contain plain-text steps. Match complete ingredient names
  // and explicit measurements; never substitute a recipe total for a step amount.
  function getStepIngredients(recipe, stepText) {
    const text = normalize(stepText);
    const escape = (value) => value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    return recipe.ingredients.flatMap((item) => {
      const name = normalize(item.name);
      if (!name) return [];
      const mention = new RegExp(`(^|[^\\p{L}\\p{N}])${escape(name)}(?![\\p{L}\\p{N}])`, 'u').exec(text);
      if (!mention) return [];
      const prefix = text.slice(0, mention.index + mention[1].length);
      const measurement = prefix.match(/(\d+(?:[.,]\d+)?(?:\s*\/\s*\d+)?)\s*(kg|g|mg|ml|l|un|unidades?|colheres? de (?:sopa|cha)|chavenas?)?\s*(?:de\s+|do\s+|da\s+)?$/u);
      return [{ name: item.name, quantity: measurement ? measurement[1] : '', unit: measurement ? (measurement[2] || '') : '' }];
    });
  }

  function createCookMode(recipe, overview, steps, headingTag, stepsHome) {
    const wrapper = element('div');
    const start = element('button', 'Cozinhar passo a passo');
    start.type = 'button';
    start.className = 'button button-primary';
    start.dataset.testid = 'start-cook-mode';
    const mode = element('section');
    mode.className = 'cook-mode';
    mode.dataset.testid = 'cook-mode';
    mode.setAttribute('aria-label', 'Modo de cozinha');
    mode.hidden = true;
    const position = element('p');
    position.dataset.testid = 'cook-step-position';
    position.setAttribute('aria-live', 'polite');
    position.tabIndex = -1;
    const ingredientList = element('ul');
    ingredientList.className = 'cook-ingredients';
    const empty = element('p', 'Este passo não indica ingredientes.');
    const navigation = element('div');
    navigation.className = 'cook-navigation';
    const button = (label, id) => {
      const node = element('button', label);
      node.type = 'button';
      node.className = 'button button-secondary';
      node.dataset.testid = id;
      return node;
    };
    const previous = button('Anterior', 'cook-previous');
    const next = button('Seguinte', 'cook-next');
    const exit = button('Voltar à receita', 'exit-cook-mode');
    navigation.append(previous, next);
    const panels = Array.from(steps.children);
    let active = 0;
    function render() {
      panels.forEach((panel, index) => { panel.hidden = index !== active; });
      position.textContent = `Passo ${active + 1} de ${panels.length}`;
      position.dataset.stepIndex = String(active + 1);
      position.dataset.stepCount = String(panels.length);
      previous.disabled = active === 0;
      next.disabled = active === panels.length - 1;
      ingredientList.replaceChildren();
      const ingredients = getStepIngredients(recipe, recipe.steps[active]);
      ingredients.forEach((item) => {
        const row = element('li');
        row.dataset.testid = 'cook-step-ingredient';
        const part = (text, id) => {
          const span = element('span', text);
          span.dataset.testid = id;
          return span;
        };
        row.append(part(item.quantity, 'cook-ingredient-quantity'), document.createTextNode(' '),
          part(item.unit, 'cook-ingredient-unit'), document.createTextNode(' '),
          part(item.name, 'cook-ingredient-name'));
        ingredientList.append(row);
      });
      empty.hidden = ingredients.length > 0;
    }
    start.addEventListener('click', () => {
      active = 0;
      // Move the existing steps so their timers retain their state.
      mode.insertBefore(steps, navigation);
      overview.forEach((node) => { node.hidden = true; });
      steps.hidden = false;
      start.hidden = true;
      mode.hidden = false;
      render();
      position.focus();
    });
    previous.addEventListener('click', () => {
      if (active > 0) { active -= 1; render(); position.focus(); }
    });
    next.addEventListener('click', () => {
      if (active < panels.length - 1) { active += 1; render(); position.focus(); }
    });
    exit.addEventListener('click', () => {
      stepsHome.insertBefore(steps, overview[2].nextSibling);
      panels.forEach((panel) => { panel.hidden = false; });
      mode.hidden = true;
      overview.forEach((node) => { node.hidden = false; });
      start.hidden = false;
      start.focus();
    });
    mode.append(position, element(headingTag, 'Ingredientes deste passo'), ingredientList, empty, navigation, exit);
    wrapper.append(start, mode);
    return wrapper;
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
      btn.addEventListener('click', () => {
        countEl.textContent = formatPreparationCount(options.onMarkPrepared());
        if (typeof options.onOpenConsumptionSummary === 'function') {
          options.onOpenConsumptionSummary(content);
        }
      });
      prepBar.append(btn);
    }
    content.append(prepBar);
    const ingredients = element('ul');
    recipe.ingredients.forEach((item) => ingredients.append(element('li', `${item.quantity.toLocaleString('pt-PT')} ${item.unit} de ${item.name}${item.sourceIndex === null ? ' — Em falta' : ''}`)));
    const steps = element('ol');
    recipe.steps.forEach((step, index) => {
      const li = element('li');
      li.dataset.testid = 'cook-step';
      li.dataset.stepIndex = String(index + 1);
      const text = element('span', step);
      text.dataset.testid = 'cook-step-text';
      li.append(text);
      const seconds = parseStepDurationSeconds(step);
      if (seconds > 0) li.append(createStepTimer(seconds));
      steps.append(li);
    });
    const overview = [element(headingTag, 'Ingredientes'), ingredients, element(headingTag, 'Preparação'), steps];
    content.append(createCookMode(recipe, overview, steps, headingTag, content), ...overview);
    content.append(element('p', 'Receita gerada por IA. Confirma os ingredientes e rótulos, sobretudo em caso de alergia.'));
    return content;
  }

  function updateSavedLink() {
    const link = $('saved-recipes-link');
    if (!link) return;
    const label = link.dataset.savedRecipesLabel || 'Receitas Guardadas';
    try { link.textContent = `${label} (${readSaved().length})`; }
    catch { link.textContent = label; }
  }

  function saveRecipe(recipe) {
    if (!isRecipe(recipe)) throw new Error('STORAGE');
    const saved = readSaved();
    if (!saved.some((item) => JSON.stringify(item) === JSON.stringify(recipe))) saved.push(recipe);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(saved));
    updateSavedLink();
  }

  const normalize = (text) => text.trim().toLocaleLowerCase('pt-PT').normalize('NFD').replace(/\p{M}/gu, '');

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

    const existing = collections.find(c => c.name.toLowerCase() === name.trim().toLowerCase());
    if (existing) {
      alert(`Já existe uma coleção chamada "${name.trim()}". Escolhe outro nome.`);
      return;
    }

    collections.push({ id: 'col-' + Date.now(), name: name.trim(), recipeIds: [] });
    saveCollections(collections);
  }


  function editCollection(oldName, newName) {
    if (!newName || !newName.trim()) return;
    const collections = readCollections();
    const collection = collections.find(c => c.name === oldName);
    if (collection) {
      collection.name = newName.trim();
      // Se a coleção editada era a que estava a filtrar, atualiza o filtro
      if (localStorage.getItem('smartPantry.activeCollectionFilter') === oldName) {
        localStorage.setItem('smartPantry.activeCollectionFilter', newName.trim());
      }
      saveCollections(collections);
    }
  }

  function deleteCollection(name) {
    const collections = readCollections();
    const filtered = collections.filter(c => c.name !== name);
    // Se a coleção apagada era a que estava a filtrar, remove o filtro
    if (localStorage.getItem('smartPantry.activeCollectionFilter') === name) {
      localStorage.removeItem('smartPantry.activeCollectionFilter');
    }
    saveCollections(filtered);
  }

  function renderCollections() {
    const container = $('collections-container');
    if (!container) return;

    const collections = readCollections();
    const activeFilter = localStorage.getItem('smartPantry.activeCollectionFilter');

    container.innerHTML = '';
    container.style.display = 'flex';
    container.style.flexWrap = 'wrap';
    container.style.gap = '10px';
    container.style.marginBottom = '15px';

    if (collections.length === 0) {
      container.innerHTML = '<p>Ainda não tens coleções. Cria uma para organizar as tuas receitas.</p>';
      return;
    }

    collections.forEach(col => {
      const wrapper = element('div');
      wrapper.dataset.collectionId = col.id;
      wrapper.style.display = 'inline-flex';
      wrapper.style.alignItems = 'center';
      wrapper.style.backgroundColor = '#f7f9f7';
      wrapper.style.border = '1px solid #e0e6df';
      wrapper.style.borderRadius = '8px';
      wrapper.style.padding = '4px 8px';
      wrapper.style.gap = '8px';

      if (activeFilter === col.name) {
        wrapper.style.backgroundColor = '#eaf3ed';
        wrapper.style.borderColor = '#8bb69b';
      }

      const viewMode = element('div');
      viewMode.style.display = 'inline-flex';
      viewMode.style.alignItems = 'center';
      viewMode.style.gap = '5px';

      const isActive = activeFilter === col.name;


      const btn = element('button', col.name);
      btn.className = 'collection-btn-text';
      btn.dataset.collectionName = col.name;
      btn.setAttribute('aria-pressed', String(isActive));
      btn.style.background = 'transparent';
      btn.style.border = 'none';
      btn.style.cursor = 'pointer';
      btn.style.padding = '5px 8px';
      btn.style.fontWeight = 'bold';
      btn.style.fontSize = '1rem';
      btn.style.color = activeFilter === col.name ? '#17352b' : '#24593e';
      btn.style.padding = '4px';

      btn.addEventListener('click', () => {
        localStorage.setItem('smartPantry.activeCollectionFilter', col.name);
        renderSaved();
        renderCollections();
      });
      viewMode.appendChild(btn);

      const editBtn = element('button', '✏️');
      editBtn.className = 'button button-small';
      editBtn.style.marginLeft = '5px';
      editBtn.style.background = 'transparent';
      editBtn.style.border = 'none';
      editBtn.style.cursor = 'pointer';
      editBtn.title = 'Editar coleção';
      editBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        viewMode.style.display = 'none';
        editMode.style.display = 'inline-flex';
        input.value = col.name;
        input.focus();
      });
      viewMode.appendChild(editBtn);

      // Botão Apagar
      const deleteBtn = element('button', '🗑️');
      deleteBtn.className = 'button button-small';
      deleteBtn.style.marginLeft = '5px';
      deleteBtn.style.background = 'transparent';
      deleteBtn.style.border = 'none';
      deleteBtn.style.cursor = 'pointer';
      deleteBtn.title = 'Apagar coleção';
      deleteBtn.addEventListener('click', (e) => {
        e.stopPropagation();
        if (confirm(`Tens a certeza que queres apagar a coleção "${col.name}"? As receitas não serão apagadas.`)) {
          deleteCollection(col.name);
        }
      });
      viewMode.appendChild(deleteBtn);

      const editMode = element('div');
      editMode.style.display = 'none';
      editMode.style.alignItems = 'center';
      editMode.style.gap = '5px';

      const input = element('input');
      input.type = 'text';
      input.value = col.name;
      input.style.padding = '5px';
      input.style.border = '1px solid #ccc';
      input.style.borderRadius = '4px';
      input.style.width = '120px';

      const saveBtn = element('button', 'Gravar');
      saveBtn.className = 'button button-primary button-small';
      saveBtn.addEventListener('click', () => {
        const newName = input.value.trim();
        if (newName && newName !== col.name) {
          editCollection(col.name, newName);
        } else {
          viewMode.style.display = 'inline-flex';
          editMode.style.display = 'none';
        }
      });

      const cancelBtn = element('button', 'Cancelar');
      cancelBtn.className = 'button button-secondary button-small';
      cancelBtn.addEventListener('click', () => {
        viewMode.style.display = 'inline-flex';
        editMode.style.display = 'none';
      });

      editMode.append(input, saveBtn, cancelBtn);
      wrapper.append(viewMode, editMode);
      container.appendChild(wrapper);
    });

    const clearBtn = element('button', 'Mostrar Todas');
    clearBtn.className = `button button-primary ${!activeFilter ? 'active-collection' : ''}`;
    if (clearBtn.style) clearBtn.style.margin = '5px';
    clearBtn.addEventListener('click', () => {
      localStorage.removeItem('smartPantry.activeCollectionFilter');
      renderSaved();
      renderCollections();
    });
    container.append(clearBtn);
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

          let summaryPanel = null;
          const content = recipeDetails(recipe, 'h3', {
            onMarkPrepared: () => markRecipePrepared(index),
            onOpenConsumptionSummary: (detailsEl) => {
              if (summaryPanel) summaryPanel.remove();
              summaryPanel = createConsumptionSummary(
                recipe,
                (adjustedIngredients) => {
                  updatePantryAfterConsumption(adjustedIngredients);
                  summaryPanel.remove();
                  summaryPanel = null;
                  if (typeof alert === 'function') alert('Consumo confirmado! A despensa foi atualizada.');
                },
                () => {
                  summaryPanel.remove();
                  summaryPanel = null;
                }
              );
              detailsEl.insertBefore(summaryPanel, detailsEl.children[2] || null);
            }
          });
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
          const collectionSelector = element('select');
          collectionSelector.className = 'collection-selector';
          if (collectionSelector.style) {
            collectionSelector.style.marginTop = '10px';
            collectionSelector.style.padding = '5px';
          }
          collectionSelector.dataset.recipeTitle = recipe.title;

          const defaultOption = element('option', 'Adicionar à coleção...');
          defaultOption.value = '';
          collectionSelector.append(defaultOption);

          collections.forEach(col => {
            const option = element('option', col.name);
            option.value = col.name;
            if (col.recipeIds.includes(recipe.title)) option.selected = true;
            collectionSelector.append(option);
          });

          collectionSelector.addEventListener('change', (e) => {
            const selectedCollection = e.target.value;
            const currentCollections = readCollections();

            currentCollections.forEach(col => {
              col.recipeIds = col.recipeIds.filter(title => title !== recipe.title);
            });

            if (selectedCollection) {
              const col = currentCollections.find(c => c.name === selectedCollection);
              if (col && !col.recipeIds.includes(recipe.title)) {
                col.recipeIds.push(recipe.title);
              }
            }
            saveCollections(currentCollections);
          });

          content.append(collectionSelector);

          card.append(summary, content);
          list.append(card);
        });
      }
    } catch {
      $('saved-status').textContent = 'Não foi possível ler as receitas guardadas neste dispositivo.';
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

    if (warnings.length > 0 && typeof alert === 'function') {
      alert(warnings.join('\n'));
    }

    if (typeof renderPantry === 'function') {
      renderPantry();
    }
  }

  const api = {
    getStepIngredients,
    isRecipe,
    saveRecipe,
    recipeDetails,
    getPreparationCount,
    formatPreparationCount,
    markRecipePrepared,
    parseStepDurationSeconds,
    formatTimerSeconds,
    createStepTimer,
    createConsumptionSummary,
    updatePantryAfterConsumption,
    createCollection,
    editCollection,
    deleteCollection,
    renderCollections
  };

  if (typeof window !== 'undefined') {
    window.SmartPantryRecipeBook = api;
    $('saved-search')?.addEventListener('input', renderSaved);
    window.addEventListener('storage', (event) => {
      if (event.key === STORAGE_KEY || event.key === null) { updateSavedLink(); renderSaved(); }
    });
    window.addEventListener('pageshow', updateSavedLink);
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
                if (typeof alert === 'function') alert('Consumo confirmado! A despensa foi atualizada.');
              }
            }
          });
        }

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
  }

  if (typeof module !== 'undefined' && module.exports) module.exports = api;
})();
