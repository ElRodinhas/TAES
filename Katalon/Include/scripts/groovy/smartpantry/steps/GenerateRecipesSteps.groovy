package smartpantry.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject

/** Browser tests stub the recipe endpoint; live API checks are in PWA/tests/recipe-api.spike.js. */
import static smartpantry.steps.BrowserTestSupport.byTestId
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class GenerateRecipesSteps {
    private void openNavigationMenu() {
        TestObject toggle = byTestId('navigation-toggle')
        waitUntilVisible(toggle, 10)
        if (WebUI.getAttribute(toggle, 'aria-expanded') != 'true') WebUI.click(toggle)
        waitUntilVisible(byTestId('navigation-menu'), 10)
    }

    @Given('the generator has an active vegan profile for 2 portions and pantry tomatoes')
    void seedGenerator() {
        navigateTo('recipes.html')
        WebUI.executeJavaScript('''
            localStorage.setItem('smartPantry.households.v1', JSON.stringify({version:1,activeHouseholdId:'demo',households:[
                {id:'demo',name:'Casa',servings:2,lifestyle:'vegan',allergies:['Peanuts'],excludedIngredients:['cogumelos']}
            ]}));
            localStorage.setItem('smartPantry_inventory', JSON.stringify([{name:'tomate',quantity:300,unit:'g'}]));
            localStorage.removeItem('smartPantry.generatedRecipes.v1');
        ''', null)
        WebUI.refresh()
        waitUntilVisible(byTestId('generate-recipe'), 10)
        WebUI.verifyElementAttributeValue(byTestId('generation-servings'), 'value', '2', 5)
    }

    private void mockService(String mode) {
        WebUI.executeJavaScript('''
            window.__generationCalls = [];
            const mode = arguments[0];
            const realFetch = window.fetch.bind(window);
            window.fetch = async (url, options) => {
                if (!String(url).includes('api/generate-recipe')) return realFetch(url, options);
                const data = JSON.parse(options.body);
                window.__generationCalls.push(data);
                if (mode !== 'ready' && mode !== 'missing') {
                    return {ok:false,json:async()=>({error:mode})};
                }
                if (mode === 'missing' && !data.allowMissing) {
                    return {ok:true,json:async()=>({status:'no_recipe',recipe:null})};
                }
                const ingredients = data.ingredients.map((item,index)=>({name:item.name,quantity:100,unit:'g',sourceIndex:index}));
                if (data.allowMissing) ingredients.push({name:'azeite',quantity:10,unit:'ml',sourceIndex:null});
                return {ok:true,json:async()=>({status:'ready',recipe:{title:'Arroz de tomate',servings:data.servings,
                    prepMinutes:5,cookMinutes:10,totalMinutes:15,ingredients,steps:['Corta o tomate.','Junta o arroz e aquece.']}})};
            };
        ''', Arrays.asList(mode))
    }

    @Given('the recipe service returns a structured recipe')
    void structuredService() { mockService('ready') }

    @When('I reload the recipe discovery page')
    void reloadRecipeDiscovery() { WebUI.refresh() }

    @Then('the catalogue search appears before AI generation')
    void verifyDiscoveryOrder() {
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const catalogue = document.getElementById('recipes-screen');
            const generator = document.getElementById('generation-screen');
            return Boolean(catalogue && generator &&
                (catalogue.compareDocumentPosition(generator) & Node.DOCUMENT_POSITION_FOLLOWING));
        ''', null), true)
    }

    @Given('the recipe service cannot use only the supplied ingredients')
    void noRecipeService() { mockService('missing') }

    @Given('the recipe service fails with {string}')
    void failedService(String code) { mockService(code) }

    @Given('the generator has no household profile')
    void noProfile() {
        WebUI.executeJavaScript("localStorage.removeItem('smartPantry.households.v1')", null)
        WebUI.refresh()
        mockService('ready')
    }

    @When('I select pantry tomatoes and enter leftover rice')
    void enterIngredients() {
        WebUI.check(byTestId('generation-pantry-0'))
        WebUI.setText(byTestId('leftover-name'), 'arroz cozido')
        WebUI.setText(byTestId('leftover-amount'), '200 g')
        WebUI.click(byTestId('add-leftover'))
    }

    @When('I request a recipe for {int} portions')
    void generateRecipe(int servings) {
        WebUI.setText(byTestId('generation-servings'), servings.toString())
        WebUI.click(byTestId('generate-recipe'))
        WebUI.verifyElementAttributeValue(byTestId('generate-form'), 'aria-busy', 'false', 10)
    }

    @Then('the generation request includes both ingredients and the profile restrictions')
    void verifyRequest() {
        Boolean correct = WebUI.executeJavaScript('''
            const d = window.__generationCalls[0];
            return window.__generationCalls.length===1 && d.ingredients.length===2 && d.ingredients[0].name==='tomate' &&
                d.ingredients[1].name==='arroz cozido' && d.ingredients[1].available==='200 g' && d.servings===3 &&
                d.lifestyle==='vegan' && d.allergies[0]==='Peanuts' && d.excludedIngredients[0]==='cogumelos' && d.allowMissing===false;
        ''', null)
        WebUI.verifyEqual(correct, true)
    }

    @Then('a Portuguese recipe shows times, {int} portions, measurements and numbered steps')
    void verifyRecipe(int servings) {
        waitUntilVisible(byTestId('save-generated-recipe'), 10)
        String content = WebUI.getText(byTestId('generated-recipe'))
        for (String expected : ['Arroz de tomate', servings + ' porções', 'Preparação: 5 min', 'Cozedura: 10 min', 'Total: 15 min', '100 g de tomate']) {
            WebUI.verifyEqual(content.contains(expected), true)
        }
        WebUI.verifyEqual(WebUI.executeJavaScript("return document.querySelectorAll('#generated-recipe ol li').length", null), 2)
    }

    @When('I save the generated recipe')
    void saveRecipe() { WebUI.click(byTestId('save-generated-recipe')) }

    @When('I save the generated recipe and reload')
    void saveAndReload() {
        saveRecipe()
        WebUI.refresh()
        openNavigationMenu()
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipes-link')), 'Receitas Guardadas (1)')
        WebUI.verifyEqual(WebUI.executeJavaScript("return document.getElementById('saved-recipes') === null", null), true)
    }

    @When('I open the saved recipes page')
    void openSavedPage() {
        openNavigationMenu()
        WebUI.click(byTestId('saved-recipes-link'))
        waitUntilVisible(byTestId('saved-search'), 10)
    }

    @Then('the saved recipe is still available without contacting the recipe service')
    void verifySaved() {
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipes')).contains('Arroz de tomate'), true)
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            return performance.getEntriesByType('resource').filter(entry =>
                new URL(entry.name).pathname.includes('/api/generate-recipe')).length;
        ''', null), 0)
    }

	@Given('I open the saved recipes page with no saved recipes')
	void openEmptySavedRecipesPage() {
		navigateTo('saved-recipes.html')
		waitUntilVisible(byTestId('saved-recipes'), 10)
	}

    @Given('the device has several saved recipes')
    void seedSavedRecipes() {
        navigateTo('saved-recipes.html')
        WebUI.executeJavaScript('''
            const recipe = {servings:2,prepMinutes:5,cookMinutes:10,totalMinutes:15,
                ingredients:[{name:'tomate',quantity:200,unit:'g',sourceIndex:0}],
                steps:['Corta o tomate.','Aquece e serve.']};
            localStorage.setItem('smartPantry.generatedRecipes.v1', JSON.stringify(
                ['Arroz de tomate','Sopa de legumes','Grão com legumes'].map(title => ({...recipe,title}))));
        ''', null)
        WebUI.refresh()
        waitUntilVisible(byTestId('saved-search'), 10)
    }

    @Then('saved recipe details are collapsed initially')
    void verifyCompactCards() {
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const cards = [...document.querySelectorAll('[data-testid="saved-recipe"]')];
            return cards.length === 3 && cards.every(card => card.tagName === 'DETAILS' && !card.open);
        ''', null), true)
        WebUI.verifyElementNotVisible(byTestId('saved-recipe-details'))
    }

    @When('I search saved recipes for {string}')
    void searchSavedRecipes(String query) { WebUI.setText(byTestId('saved-search'), query) }

    @Then('only the saved recipe {string} is listed')
    void verifySearch(String title) {
        WebUI.verifyEqual(WebUI.executeJavaScript("return document.querySelectorAll('[data-testid=\"saved-recipe\"]').length", null), 1)
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipe-summary')).contains(title), true)
    }

    @When('I expand the saved recipe')
    void expandSavedRecipe() { WebUI.click(byTestId('saved-recipe-summary')) }

    @Then('the saved ingredients and numbered instructions are visible')
    void verifyExpandedRecipe() {
        WebUI.verifyElementVisible(byTestId('saved-recipe-details'))
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipe-details')).contains('200 g de tomate'), true)
        WebUI.verifyEqual(WebUI.executeJavaScript("return document.querySelectorAll('#saved-recipes ol li').length", null), 2)
    }

    @Then('an empty saved recipes message is visible')
    void verifySavedEmpty() {
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipes')).contains('Ainda não guardaste receitas'), true)
    }

    @Then('a no matching saved recipes message is visible')
    void verifyNoSavedMatches() {
        WebUI.verifyEqual(WebUI.getText(byTestId('saved-recipes')).contains('Não foram encontradas receitas'), true)
    }

    @Then('the generator asks permission to suggest missing ingredients')
    void verifyConsent() {
        waitUntilVisible(byTestId('missing-consent'), 10)
        WebUI.verifyEqual(WebUI.executeJavaScript('return window.__generationCalls.length', null), 1)
        WebUI.verifyEqual(WebUI.getText(byTestId('generated-recipe')), '')
    }

    @When('I allow missing ingredients')
    void allowMissing() { WebUI.click(byTestId('allow-missing')) }

    @Then('the recipe marks the missing ingredients')
    void verifyMissing() {
        waitUntilVisible(byTestId('save-generated-recipe'), 10)
        WebUI.verifyEqual(WebUI.getText(byTestId('generated-recipe')).contains('azeite — Em falta'), true)
        WebUI.verifyEqual(WebUI.executeJavaScript('return window.__generationCalls[1].allowMissing', null), true)
    }

    @Then('the generator shows an error and preserves my ingredients')
    void verifyFailure() {
        WebUI.verifyNotEqual(WebUI.getText(byTestId('generation-message')), '')
        WebUI.verifyElementChecked(byTestId('generation-pantry-0'), 5)
        WebUI.verifyEqual(WebUI.getText(byTestId('leftover-list')).contains('arroz cozido'), true)
        WebUI.verifyEqual(WebUI.getText(byTestId('generated-recipe')), '')
        WebUI.verifyElementClickable(byTestId('generate-recipe'))
    }

    @Then('the generator shows an error without calling the service')
    void verifyNoCall() {
        WebUI.verifyNotEqual(WebUI.getText(byTestId('generation-message')), '')
        WebUI.verifyEqual(WebUI.executeJavaScript('return window.__generationCalls.length', null), 0)
    }

    @When('recipe saving is unavailable on this device')
    void breakStorage() {
        WebUI.executeJavaScript('''
            const original = Storage.prototype.setItem;
            Storage.prototype.setItem = function(key, value) {
                if (key === 'smartPantry.generatedRecipes.v1') throw new Error('quota');
                return original.call(this, key, value);
            };
        ''', null)
    }

    @Then('the generator reports that the recipe could not be saved')
    void verifyStorageError() {
        WebUI.verifyEqual(WebUI.getText(byTestId('generation-message')).contains('Não foi possível guardar'), true)
        WebUI.verifyEqual(WebUI.executeJavaScript("return localStorage.getItem('smartPantry.generatedRecipes.v1')", null), null)
    }
}
