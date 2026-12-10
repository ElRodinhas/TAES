package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.model.FailureHandling

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import io.cucumber.datatable.DataTable

class AddRecipeCardMissingIngredientsSteps {
    private static final String BASE_URL = 'http://localhost:8000/'
    private static final String SHOPPING_KEY = 'smartPantry.shoppingList'
    private static final String PANTRY_KEY = 'smartPantry_inventory'
    private List pantry

    private TestObject byCss(String selector) {
        TestObject object = new TestObject(selector)
        object.addProperty('css', ConditionType.EQUALS, selector)
        return object
    }

    private void store(String key, Object value) {
        WebUI.executeJavaScript('localStorage.setItem(arguments[0], arguments[1]);', [key, JsonOutput.toJson(value)])
    }

    private Object read(String key) {
        String value = (String) WebUI.executeJavaScript('return localStorage.getItem(arguments[0]);', [key])
        assert value != null : "Expected stored data at ${key}"
        return new JsonSlurper().parseText(value)
    }

    private List tableItems(DataTable table) {
        return table.asMaps(String, String).collect { row ->
            [name: row.name, quantity: new BigDecimal(row.quantity), unit: row.unit, checked: row.checked == 'true']
        }
    }

    @Before('@recipe-card-missing-ingredients')
    void openBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL + 'recipes.html')
        WebUI.executeJavaScript('localStorage.clear();', null)
    }

    @After('@recipe-card-missing-ingredients')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('discovery has a pantry containing Tomato and fixed recipe results')
    void prepareDiscovery() {
        pantry = [[id: 'discovery-tomato', name: 'Tomato', quantity: 3, unit: 'un', expiry: '2099-12-31']]
        store(PANTRY_KEY, pantry)
        store(SHOPPING_KEY, [])
        store('smartPantry.households.v1', [version: 1, activeHouseholdId: 'discovery-home', households: [
            [id: 'discovery-home', name: 'Discovery Household', servings: 2, lifestyle: 'omnivore', allergies: [], excludedIngredients: []]
        ]])
        WebUI.refresh()
        WebUI.waitForElementClickable(byCss('#btn-fetch-recipes'), 10)

        List recipes = [
            [id: 2301, title: 'Tomato rice', usedIngredients: [[name: 'Tomato']], missedIngredients: [
                [name: 'Onion', amount: 2, unit: 'un'], [name: 'Rice', amount: 200, unit: 'g']
            ]],
            [id: 2302, title: 'Tomato soup', usedIngredients: [[name: 'Tomato']], missedIngredients: [
                [name: 'Carrot', amount: 1, unit: 'un']
            ]],
            [id: 2303, title: 'Fresh tomato', usedIngredients: [[name: 'Tomato']], missedIngredients: []]
        ]
        recipes.each { it.image = './icons/icon-192.png' }
        WebUI.executeJavaScript('''
            const payload = JSON.parse(arguments[0]);
            const originalFetch = window.fetch.bind(window);
            window.fetch = function(input, options) {
                const url = new URL(typeof input === 'string' ? input : input.url, location.href);
                if (url.hostname === 'api.spoonacular.com' && url.pathname === '/recipes/complexSearch') {
                    return Promise.resolve({ok: true, json: () => Promise.resolve(payload)});
                }
                return originalFetch(input, options);
            };
        ''', [JsonOutput.toJson([results: recipes])])
    }

    @Given('the discovery shopping list contains:')
    void seedShoppingList(DataTable table) {
        store(SHOPPING_KEY, tableItems(table))
    }

    @When('I search the discovery catalogue')
    void search() {
        WebUI.click(byCss('#btn-fetch-recipes'))
        WebUI.waitForElementVisible(byCss('#recipes-list article'), 10)
        WebUI.verifyElementText(byCss('#recipe-count'), '3')
        for (String title : ['Tomato rice', 'Tomato soup', 'Fresh tomato']) {
            Boolean present = WebUI.executeJavaScript('''
                return Array.from(document.querySelectorAll('#recipes-list article h3'))
                    .some(h3 => h3.textContent.trim() === arguments[0]);
            ''', [title]) as Boolean
            assert present : "Expected recipe card '${title}' to be visible"
        }
    }

    @Then('the discovery card {string} shows missing ingredients {string}')
    void verifyMissing(String title, String ingredients) {
        String text = WebUI.executeJavaScript('''
            const card = Array.from(document.querySelectorAll('#recipes-list article'))
                .find(el => el.querySelector('h3')?.textContent.trim() === arguments[0]);
            const indicator = card ? Array.from(card.querySelectorAll('p')).find(p => p.textContent.includes('Falta:')) : null;
            return indicator ? indicator.textContent : null;
        ''', [title]) as String
        assert text != null : "Expected 'Falta:' indicator on card '${title}'"
        String cleaned = text.replaceFirst('(?s)^.*?Falta:\\s*', '').trim()
        assert cleaned.split(',').collect { it.trim() } == ingredients.split(',').collect { it.trim() }
    }

    @Then('each discovery card has one add-missing button')
    void verifyButtons() {
        for (String title : ['Tomato rice', 'Tomato soup', 'Fresh tomato']) {
            Boolean validButton = WebUI.executeJavaScript('''
                const card = Array.from(document.querySelectorAll('#recipes-list article'))
                    .find(el => el.querySelector('h3')?.textContent.trim() === arguments[0]);
                if (!card) return false;
                const buttons = Array.from(card.querySelectorAll('button'))
                    .filter(btn => btn.textContent.includes('Adicionar Ingredientes em Falta'));
                return buttons.length === 1 && !buttons[0].disabled && buttons[0].offsetParent !== null;
            ''', [title]) as Boolean
            assert validButton : "Expected exactly one enabled visible add-missing button on card '${title}'"
        }
    }

    @When('I click add missing once on the discovery card {string}')
    void transfer(String title) {
        Boolean clicked = WebUI.executeJavaScript('''
            const card = Array.from(document.querySelectorAll('#recipes-list article'))
                .find(el => el.querySelector('h3')?.textContent.trim() === arguments[0]);
            const btn = card ? Array.from(card.querySelectorAll('button'))
                .find(b => b.textContent.includes('Adicionar Ingredientes em Falta')) : null;
            if (!btn) return false;
            btn.click();
            return true;
        ''', [title]) as Boolean
        assert clicked : "Could not click add-missing button on card '${title}'"

        if (WebUI.waitForAlert(1, FailureHandling.OPTIONAL)) {
            WebUI.acceptAlert()
        }
    }

    @Then('the discovery shopping list contains exactly:')
    void verifyShoppingList(DataTable table) {
        List actual = (List) read(SHOPPING_KEY)
        List expected = tableItems(table)
        assert actual.size() == expected.size() : "Expected ${expected}, got ${actual}"
        assert actual.every { item -> expected.count { it == item } == 1 } : "Expected ${expected}, got ${actual}"
        assert actual.collect { it.name.trim().toLowerCase(Locale.ROOT) }.unique().size() == actual.size()
    }

    @Then('the discovery pantry is unchanged')
    void verifyPantry() {
        assert read(PANTRY_KEY) == pantry
    }

    @When('I open the shopping list view')
    void openShoppingPage() {
        WebUI.navigateToUrl(BASE_URL + 'shopping-list.html')
        WebUI.waitForElementVisible(byCss('#shopping-list-container'), 10)
    }

    @When('I reload the shopping list view')
    void reloadShoppingPage() {
        WebUI.refresh()
        WebUI.waitForElementVisible(byCss('#shopping-list-container'), 10)
    }

    @Then('the shopping list view shows exactly {string}')
    void verifyShoppingPage(String names) {
        List rows = WebUI.findWebElements(byCss('#shopping-list-container li'), 5)
        List actualNames = rows.collect { it.getText().readLines().first().split(' - ', 2).last().trim() }
        assert actualNames.sort() == names.split(',').collect { it.trim() }.sort()
    }

    @Then('the discovery card {string} shows nothing missing')
    void verifyNothingMissing(String title) {
        String text = WebUI.executeJavaScript('''
            const card = Array.from(document.querySelectorAll('#recipes-list article'))
                .find(el => el.querySelector('h3')?.textContent.trim() === arguments[0]);
            const indicator = card ? Array.from(card.querySelectorAll('p')).find(p => p.textContent.includes('Falta:')) : null;
            return indicator ? indicator.textContent : '';
        ''', [title]) as String
        assert text.contains('Nada!') : "Expected 'Nada!' on card '${title}', got '${text}'"
    }
}