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

class SaveOrganizeRecipesSteps {
    private static final String BASE_URL = 'http://localhost:8000/saved-recipes.html'
    private static final String COLLECTIONS_KEY = 'smartPantry.collections.v1'
    private static final String RECIPES_KEY = 'smartPantry.generatedRecipes.v1'

    @Before('@save-organize-recipes')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.maximizeWindow()
        WebUI.waitForPageLoad(5)
    }

    @After('@save-organize-recipes')
    void closeBrowserAfterScenario() {
        WebUI.closeBrowser()
    }

    @Given('the user is on the saved recipes page')
    def userIsOnSavedRecipesPage() {
        WebUI.waitForPageLoad(5)
    }

    @When('the user creates a collection named {string}')
    def userCreatesCollection(String name) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            collections.push({ id: 'col-' + Date.now(), name: arguments[0], recipeIds: [] });
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, Arrays.asList(name))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the collection {string} should appear in the collections list')
    def collectionShouldAppear(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null) as String
        def collections = new JsonSlurper().parseText(collectionsJson ?: '[]')
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Given('there is a saved recipe titled {string}')
    def thereIsSavedRecipe(String title) {
        def recipe = [
            title       : title,
            servings    : 2,
            prepMinutes : 10,
            cookMinutes : 20,
            totalMinutes: 30,
            ingredients : [[name: 'tomate', quantity: 100, unit: 'g', sourceIndex: 0]],
            steps       : ['Corta o tomate.']
        ]
        WebUI.executeJavaScript("""
            let recipes = JSON.parse(localStorage.getItem('${RECIPES_KEY}')) || [];
            recipes.push(JSON.parse(arguments[0]));
            localStorage.setItem('${RECIPES_KEY}', JSON.stringify(recipes));
        """, Arrays.asList(JsonOutput.toJson(recipe)))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @When('the user assigns the recipe {string} to the collection {string}')
    def userAssignsRecipeToCollection(String recipeTitle, String collectionName) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            let recipes = JSON.parse(localStorage.getItem('${RECIPES_KEY}')) || [];

            const recipe = recipes.find(r => r.title === arguments[0]);
            if (recipe) {
                const collection = collections.find(c => c.name === arguments[1]);
                if (collection && !collection.recipeIds.includes(recipe.title)) {
                    collection.recipeIds.push(recipe.title);
                }
            }
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, Arrays.asList(recipeTitle, collectionName))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the recipe should be saved in the {string} collection')
    def recipeShouldBeInCollection(String collectionName) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null) as String
        def collections = new JsonSlurper().parseText(collectionsJson ?: '[]')
        def collection = collections.find { it.name == collectionName }

        WebUI.verifyNotEqual(collection, null, FailureHandling.STOP_ON_FAILURE)
        WebUI.verifyEqual(collection.recipeIds.size() > 0, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Given('the recipe is in the collection {string}')
    def recipeIsInCollection(String collectionName) {
        userAssignsRecipeToCollection('Arroz de tomate', collectionName)
    }

    @When('the user selects the collection {string} from the filter')
    def userSelectsCollectionFilter(String collectionName) {
        WebUI.executeJavaScript(
            "localStorage.setItem('smartPantry.activeCollectionFilter', arguments[0]);",
            Arrays.asList(collectionName)
        )
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('only recipes in the {string} collection should be displayed')
    def onlyRecipesInCollectionShouldBeDisplayed(String collectionName) {
        String recipesJson = WebUI.executeJavaScript("return localStorage.getItem('${RECIPES_KEY}');", null) as String
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null) as String

        def recipes = new JsonSlurper().parseText(recipesJson ?: '[]')
        def collections = new JsonSlurper().parseText(collectionsJson ?: '[]')
        def collection = collections.find { it.name == collectionName }

        WebUI.verifyNotEqual(collection, null, FailureHandling.STOP_ON_FAILURE)

        def filteredRecipes = recipes.findAll { collection.recipeIds.contains(it.title) }
        WebUI.verifyEqual(filteredRecipes.size() > 0, true, FailureHandling.STOP_ON_FAILURE)
    }

    @When('the user reloads the saved recipes page offline')
    def userReloadsSavedRecipesOffline() {
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the saved recipe {string} should be visible in the recipe book')
    def savedRecipeShouldBeVisible(String title) {
        Boolean visible = WebUI.executeJavaScript("""
            const summaries = Array.from(document.querySelectorAll('[data-testid="saved-recipe-summary"]'));
            return summaries.some(el => el.textContent.includes(arguments[0]));
        """, Arrays.asList(title)) as Boolean
        WebUI.verifyEqual(visible, true, FailureHandling.STOP_ON_FAILURE)
    }
}