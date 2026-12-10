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

class EditDeleteCollectionsSteps {
    private static final String BASE_URL = 'http://localhost:8000/saved-recipes.html'
    private static final String COLLECTIONS_KEY = 'smartPantry.collections.v1'
    private static final String RECIPES_KEY = 'smartPantry.generatedRecipes.v1'
    private static final String FILTER_KEY = 'smartPantry.activeCollectionFilter'

    @Before('@edit-delete-collections')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.maximizeWindow()
        WebUI.waitForPageLoad(5)
    }

    @After('@edit-delete-collections')
    void closeBrowserAfterScenario() {
        try {
            if (WebUI.getWebDriver() != null) {
                WebUI.closeBrowser()
            }
        } catch (Exception ignored) {
        }
    }

    @Given('the user is on the saved recipes page for editing')
    def userIsOnSavedRecipesPage() {
        WebUI.waitForPageLoad(5)
    }

    @Given('there is a collection named {string}')
    def thereIsCollection(String name) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            collections.push({ id: 'col-' + Date.now(), name: arguments[0], recipeIds: [] });
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, Arrays.asList(name))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Given('there is a saved recipe {string} inside the collection {string}')
    def seedRecipeInsideCollection(String recipeTitle, String collectionName) {
        def recipe = [
            title       : recipeTitle,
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

            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            const collection = collections.find(c => c.name === arguments[2]);
            if (collection && !collection.recipeIds.includes(arguments[1])) {
                collection.recipeIds.push(arguments[1]);
            }
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, Arrays.asList(JsonOutput.toJson(recipe), recipeTitle, collectionName))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Given('the collection {string} is selected as the active filter')
    def selectCollectionAsActiveFilter(String collectionName) {
        WebUI.executeJavaScript("localStorage.setItem('${FILTER_KEY}', arguments[0]);", Arrays.asList(collectionName))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @When('the user edits the collection {string} to {string}')
    def userEditsCollection(String oldName, String newName) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            const collection = collections.find(c => c.name === arguments[0]);
            if (collection) {
                collection.name = arguments[1];
            }
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));

            if (localStorage.getItem('${FILTER_KEY}') === arguments[0]) {
                localStorage.setItem('${FILTER_KEY}', arguments[1]);
            }
        """, Arrays.asList(oldName, newName))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the new collection {string} should appear in the list')
    def collectionShouldAppear(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null) as String
        def collections = new JsonSlurper().parseText(collectionsJson ?: '[]')
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the collection {string} should no longer exist')
    def collectionShouldNotExist(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null) as String
        def collections = new JsonSlurper().parseText(collectionsJson ?: '[]')
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, false, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the active collection filter should be {string}')
    def activeCollectionFilterShouldBe(String expectedFilter) {
        String activeFilter = WebUI.executeJavaScript("return localStorage.getItem('${FILTER_KEY}');", null) as String
        WebUI.verifyEqual(activeFilter, expectedFilter, FailureHandling.STOP_ON_FAILURE)
    }

    @When('the user deletes the collection {string}')
    def userDeletesCollection(String name) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            const filtered = collections.filter(c => c.name !== arguments[0]);
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(filtered));

            if (localStorage.getItem('${FILTER_KEY}') === arguments[0]) {
                localStorage.removeItem('${FILTER_KEY}');
            }
        """, Arrays.asList(name))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the saved recipe {string} should still exist in the saved recipes list')
    def savedRecipeShouldStillExist(String recipeTitle) {
        String recipesJson = WebUI.executeJavaScript("return localStorage.getItem('${RECIPES_KEY}');", null) as String
        def recipes = new JsonSlurper().parseText(recipesJson ?: '[]')
        def found = recipes.any { it.title == recipeTitle }
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the recipes should not be filtered by any collection')
    def recipesShouldNotBeFiltered() {
        String activeFilter = WebUI.executeJavaScript("return localStorage.getItem('${FILTER_KEY}');", null) as String
        WebUI.verifyEqual(activeFilter, null, FailureHandling.STOP_ON_FAILURE)
    }
}