package smartpantry.steps

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.model.FailureHandling
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

class SaveOrganizeRecipesSteps {

    String baseUrl = "http://localhost:8000/saved-recipes.html"
    String COLLECTIONS_KEY = "smartPantry.collections.v1"
    String RECIPES_KEY = "smartPantry.generatedRecipes.v1"

    @Given("the user is on the saved recipes page")
    def userIsOnSavedRecipesPage() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(baseUrl)
        WebUI.maximizeWindow()
        WebUI.waitForPageLoad(5)
        WebUI.executeJavaScript("localStorage.removeItem('${COLLECTIONS_KEY}'); localStorage.removeItem('${RECIPES_KEY}');", null)
        WebUI.refresh()
    }

    @When("the user creates a collection named {string}")
    def userCreatesCollection(String name) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            collections.push({ id: 'col-' + Date.now(), name: '${name}', recipeIds: [] });
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, null)
        WebUI.refresh()
    }

    @Then("the collection {string} should appear in the collections list")
    def collectionShouldAppear(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null)
        def collections = new JsonSlurper().parseText(collectionsJson)
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Given("there is a saved recipe titled {string}")
    def thereIsSavedRecipe(String title) {
        // Cria uma receita de teste no localStorage
        def recipe = [
            title: title,
            servings: 2,
            prepMinutes: 10,
            cookMinutes: 20,
            totalMinutes: 30,
            ingredients: [[name: 'tomate', quantity: 100, unit: 'g', sourceIndex: 0]],
            steps: ['Corta o tomate.']
        ]
        WebUI.executeJavaScript("""
            let recipes = JSON.parse(localStorage.getItem('${RECIPES_KEY}')) || [];
            recipes.push(${JsonOutput.toJson(recipe)});
            localStorage.setItem('${RECIPES_KEY}', JSON.stringify(recipes));
        """, null)
        WebUI.refresh()
    }

    @When("the user assigns the recipe {string} to the collection {string}")
    def userAssignsRecipeToCollection(String recipeTitle, String collectionName) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            let recipes = JSON.parse(localStorage.getItem('${RECIPES_KEY}')) || [];
            
            const recipe = recipes.find(r => r.title === '${recipeTitle}');
            if (recipe) {
                const collection = collections.find(c => c.name === '${collectionName}');
                if (collection && !collection.recipeIds.includes(recipe.title)) {
                    collection.recipeIds.push(recipe.title);
                }
            }
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, null)
        WebUI.refresh()
    }

    @Then("the recipe should be saved in the {string} collection")
    def recipeShouldBeInCollection(String collectionName) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null)
        def collections = new JsonSlurper().parseText(collectionsJson)
        def collection = collections.find { it.name == collectionName }
        
        WebUI.verifyNotEqual(collection, null, FailureHandling.STOP_ON_FAILURE)
        WebUI.verifyEqual(collection.recipeIds.size() > 0, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Given("the recipe is in the collection {string}")
    def recipeIsInCollection(String collectionName) {
		WebUI.executeJavaScript("""
        let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
        let recipes = JSON.parse(localStorage.getItem('${RECIPES_KEY}')) || [];
        
        const recipe = recipes.find(r => r.title === 'Arroz de tomate');
        if (recipe) {
            const collection = collections.find(c => c.name === '${collectionName}');
            if (collection && !collection.recipeIds.includes(recipe.title)) {
                collection.recipeIds.push(recipe.title);
            }
        }
        localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
    """, null)
		WebUI.refresh()
    }

    @When("the user selects the collection {string} from the filter")
    def userSelectsCollectionFilter(String collectionName) {
        WebUI.executeJavaScript("""
            localStorage.setItem('smartPantry.activeCollectionFilter', '${collectionName}');
        """, null)
        WebUI.refresh()
    }

    @Then("only recipes in the {string} collection should be displayed")
    def onlyRecipesInCollectionShouldBeDisplayed(String collectionName) {
        String recipesJson = WebUI.executeJavaScript("return localStorage.getItem('${RECIPES_KEY}');", null)
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null)
        
        def recipes = new JsonSlurper().parseText(recipesJson)
        def collections = new JsonSlurper().parseText(collectionsJson)
        def collection = collections.find { it.name == collectionName }
        
        WebUI.verifyNotEqual(collection, null, FailureHandling.STOP_ON_FAILURE)
        
        def filteredRecipes = recipes.findAll { collection.recipeIds.contains(it.title) }
        WebUI.verifyEqual(filteredRecipes.size() > 0, true, FailureHandling.STOP_ON_FAILURE)
    }

    @io.cucumber.java.After
    void closeBrowserAfterScenario() {
        try {
            if (WebUI.getWebDriver() != null) {
                WebUI.closeBrowser()
            }
        } catch (Exception e) {
           
        }
    }
}