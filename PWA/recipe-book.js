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
    recipe.steps.forEach((step) => {
      const li = element('li', step);
      const seconds = parseStepDurationSeconds(step);
      if (seconds > 0) li.append(createStepTimer(seconds));
      steps.append(li);
    });
    content.append(element(headingTag, 'Ingredientes'), ingredients, element(headingTag, 'Preparação'), steps);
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
  function renderSaved() {
    const list = $('saved-recipes');
    if (!list) return;
    list.replaceChildren();
    try {
      const saved = readSaved();
      const query = normalize($('saved-search').value);
      const matches = saved.map((recipe, index) => ({ recipe, index })).filter(({ recipe }) => normalize(recipe.title).includes(query));
      $('saved-status').textContent = query ? `${matches.length} de ${saved.length} receitas` : `${saved.length} ${saved.length === 1 ? 'receita guardada' : 'receitas guardadas'}`;
      if (!saved.length) list.append(element('p', 'Ainda não guardaste receitas. Procura ou gera uma receita para começar.'));
      else if (!matches.length) list.append(element('p', 'Não foram encontradas receitas com esse título.'));
      else matches.forEach(({ recipe, index }) => {
        const card = element('details');
        card.className = 'household-card saved-recipe';
        card.dataset.testid = 'saved-recipe';
        const summary = element('summary');
        summary.dataset.testid = 'saved-recipe-summary';
        summary.append(element('h2', recipe.title), element('p', `${recipe.servings} porções · ${recipe.totalMinutes} min`));
        const content = recipeDetails(recipe, 'h3', { onMarkPrepared: () => markRecipePrepared(index) });
        content.dataset.testid = 'saved-recipe-details';
        card.append(summary, content);
        list.append(card);
      });
    } catch { $('saved-status').textContent = 'Não foi possível ler as receitas guardadas neste dispositivo.'; }
  }
  const api = { isRecipe, saveRecipe, recipeDetails, getPreparationCount, formatPreparationCount, markRecipePrepared, parseStepDurationSeconds, formatTimerSeconds, createStepTimer };
  if (typeof window !== 'undefined') {
    window.SmartPantryRecipeBook = api;
    $('saved-search')?.addEventListener('input', renderSaved);
    window.addEventListener('storage', (event) => { if (event.key === STORAGE_KEY || event.key === null) { updateSavedLink(); renderSaved(); } });
    // The shared menu is created by a deferred script after this script runs.
    window.addEventListener('pageshow', updateSavedLink);
    updateSavedLink();
    renderSaved();
    if ($('saved-recipes') && 'serviceWorker' in navigator) navigator.serviceWorker.register('./service-worker.js').catch(() => {});
  }
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
})();