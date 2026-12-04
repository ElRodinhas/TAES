const { test, describe, beforeEach } = require('node:test');
const assert = require('node:assert');

let store = {};
const localStorageMock = {
    getItem: (key) => store[key] || null,
    setItem: (key, value) => { store[key] = value.toString(); },
    clear: () => { store = {}; },
    removeItem: (key) => { delete store[key]; }
};
global.localStorage = localStorageMock;

const COLLECTIONS_KEY = 'smartPantry.collections.v1';
const RECIPES_KEY = 'smartPantry.generatedRecipes.v1';

function readCollections() {
    try {
        return JSON.parse(localStorage.getItem(COLLECTIONS_KEY)) || [];
    } catch {
        return [];
    }
}

function saveCollections(collections) {
    localStorage.setItem(COLLECTIONS_KEY, JSON.stringify(collections));
}

function createCollection(name) {
    if (!name || !name.trim()) return;
    const collections = readCollections();
    collections.push({ id: 'col-' + Date.now(), name: name.trim(), recipeIds: [] });
    saveCollections(collections);
}

function addRecipeToCollection(recipeTitle, collectionName) {
    const collections = readCollections();
    const collection = collections.find(c => c.name === collectionName);
    if (collection && !collection.recipeIds.includes(recipeTitle)) {
        collection.recipeIds.push(recipeTitle);
        saveCollections(collections);
    }
}

function removeRecipeFromCollection(recipeTitle, collectionName) {
    const collections = readCollections();
    const collection = collections.find(c => c.name === collectionName);
    if (collection) {
        collection.recipeIds = collection.recipeIds.filter(id => id !== recipeTitle);
        saveCollections(collections);
    }
}

function filterRecipesByCollection(recipes, collectionName) {
    const collections = readCollections();
    const collection = collections.find(c => c.name === collectionName);
    if (!collection) return recipes;
    return recipes.filter(r => collection.recipeIds.includes(r.title));
}


describe('US-13: Save and organize recipes', () => {

    beforeEach(() => {
        localStorage.clear();
    });

    test('SCRUM-31: deve criar uma nova coleção', () => {
        createCollection('Carnes');
        const collections = readCollections();
        assert.strictEqual(collections.length, 1);
        assert.strictEqual(collections[0].name, 'Carnes');
        assert.deepStrictEqual(collections[0].recipeIds, []);
    });

    test('SCRUM-31: deve adicionar uma receita a uma coleção', () => {
        createCollection('Carnes');
        addRecipeToCollection('Arroz de tomate', 'Carnes');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.strictEqual(collection.recipeIds.length, 1);
        assert.strictEqual(collection.recipeIds[0], 'Arroz de tomate');
    });

    test('SCRUM-31: não deve adicionar a mesma receita duas vezes à mesma coleção', () => {
        createCollection('Carnes');
        addRecipeToCollection('Arroz de tomate', 'Carnes');
        addRecipeToCollection('Arroz de tomate', 'Carnes');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.strictEqual(collection.recipeIds.length, 1);
    });

    test('SCRUM-31: deve remover uma receita de uma coleção', () => {
        createCollection('Carnes');
        addRecipeToCollection('Arroz de tomate', 'Carnes');
        removeRecipeFromCollection('Arroz de tomate', 'Carnes');
        const collections = readCollections();
        const collection = collections.find(c => c.name === 'Carnes');
        assert.strictEqual(collection.recipeIds.length, 0);
    });

    test('SCRUM-31: deve filtrar receitas por coleção', () => {
        // Criar duas receitas de teste
        const recipes = [
            { title: 'Arroz de tomate' },
            { title: 'Batatas cozidas' }
        ];
        
        createCollection('Carnes');
        addRecipeToCollection('Arroz de tomate', 'Carnes');
        
        const filtered = filterRecipesByCollection(recipes, 'Carnes');
        assert.strictEqual(filtered.length, 1);
        assert.strictEqual(filtered[0].title, 'Arroz de tomate');
    });
});