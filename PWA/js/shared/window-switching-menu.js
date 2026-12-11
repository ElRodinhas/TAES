/* Shared page navigation. Menu state is temporary and never touches saved data. */
(() => {
  'use strict';

  const header = document.querySelector('.header-inner');
  if (!header) return;

  const portuguese = document.documentElement.lang.startsWith('pt');
  const pages = [
    ['index.html', 'Profiles', 'Perfis'],
    ['pantry.html', 'Pantry', 'Despensa'],
    ['scan.html', 'Scanner / add product', 'Scanner / adicionar produto'],
    ['recipes.html', 'Find or generate recipes', 'Procurar ou gerar receitas'],
    ['saved-recipes.html', 'Saved recipes', 'Receitas Guardadas'],
    ['shopping-list.html', 'Shopping list', 'Lista de compras']
  ];
  const container = document.createElement('div');
  container.id = 'window-navigation';
  container.className = 'window-navigation';
  const toggle = document.createElement('button');
  toggle.type = 'button';
  toggle.className = 'button button-secondary navigation-toggle';
  toggle.dataset.testid = 'navigation-toggle';
  toggle.textContent = 'Menu';
  toggle.setAttribute('aria-controls', 'navigation-menu');

  const menu = document.createElement('nav');
  menu.id = 'navigation-menu';
  menu.className = 'navigation-menu';
  menu.dataset.testid = 'navigation-menu';
  menu.setAttribute('aria-label', portuguese ? 'Navegação da aplicação' : 'App navigation');

  const currentPage = window.location.pathname.split('/').pop() || 'index.html';
  // The profile page reveals navigation only after it finds a valid household.
  container.hidden = currentPage === 'index.html';
  for (const [page, english, translated] of pages) {
    const link = document.createElement('a');
    link.href = './' + page;
    link.textContent = portuguese ? translated : english;
    if (page === 'saved-recipes.html') {
      link.id = 'saved-recipes-link';
      link.dataset.testid = 'saved-recipes-link';
      link.dataset.savedRecipesLabel = link.textContent;
    }
    if (page === currentPage) link.setAttribute('aria-current', 'page');
    menu.append(link);
  }

  function setOpen(open) {
    menu.hidden = !open;
    toggle.setAttribute('aria-expanded', String(open));
  }

  setOpen(false);
  toggle.addEventListener('click', () => setOpen(menu.hidden));
  container.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && !menu.hidden) {
      setOpen(false);
      toggle.focus();
    }
  });
  document.addEventListener('click', (event) => {
    if (!container.contains(event.target)) setOpen(false);
  });
  // Returning through browser history may restore the page from memory.
  window.addEventListener('pageshow', () => setOpen(false));
  container.append(toggle, menu);
  header.append(container);

  // Every entry page can install the same offline app shell.
  if ('serviceWorker' in navigator) {
    navigator.serviceWorker.register('./service-worker.js').catch(() => {});
  }
})();
