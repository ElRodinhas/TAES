package smartpantry.steps

import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

import static smartpantry.steps.BrowserTestSupport.byCss
import static smartpantry.steps.BrowserTestSupport.byId
import static smartpantry.steps.BrowserTestSupport.mockRecipeSearch
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilClickable
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class DietaryFilteringSteps {
    @Given('the dietary recipe search page is open')
    void openDietaryRecipePage() {
        navigateTo('recipes.html')
    }

    private void seedProfile(String lifestyle, List<String> allergies, List<String> excluded) {
        Map profile = [id: 'dietary-test-home', name: 'Test Household', servings: 2,
                       lifestyle: lifestyle, allergies: allergies, excludedIngredients: excluded]
        Map state = [version: 1, activeHouseholdId: profile.id, households: [profile]]
        WebUI.executeJavaScript("localStorage.setItem('smartPantry.households.v1', arguments[0]);",
            [JsonOutput.toJson(state)])
    }

    @Given('the active profile has allergy {string}')
    void setProfileAllergy(String allergy) {
        seedProfile('omnivore', [allergy], [])
    }

    @Given('the active profile has dietary lifestyle {string}')
    void setProfileLifestyle(String lifestyle) {
        seedProfile(lifestyle, [], [])
    }

    @Given('the active profile excludes the ingredient {string}')
    void setProfileExcludedIngredient(String ingredient) {
        seedProfile('omnivore', [], [ingredient])
    }

    @Given('the pantry contains {string}')
    void seedPantryInventory(String ingredientsCsv) {
        List items = ingredientsCsv.split(',').collect { [name: it.trim(), quantity: 1] }
        WebUI.executeJavaScript("localStorage.setItem('smartPantry_inventory', arguments[0]);",
            [JsonOutput.toJson(items)])
    }

    @Given('the recipe catalogue returns tomato pasta and a recipe containing {string}')
    void stubRecipeCatalogue(String forbiddenIngredient) {
        mockRecipeSearch([
            [id: 1, title: 'Tomato Pasta', image: './icons/icon-192.png',
             usedIngredients: [[name: 'tomato'], [name: 'pasta']], missedIngredients: []],
            [id: 2, title: "Pasta with ${forbiddenIngredient}", image: './icons/icon-192.png',
             usedIngredients: [[name: 'pasta'], [name: forbiddenIngredient]], missedIngredients: []]
        ])
    }

    @When('the user searches for recipes')
    void searchRecipes() {
        TestObject searchButton = byId('btn-fetch-recipes')
        waitUntilClickable(searchButton)
        WebUI.click(searchButton)
    }

    @Then('only the recipe {string} should be displayed')
    void verifyOnlyAllowedRecipe(String title) {
        waitUntilVisible(byCss('#recipes-list article h3'))
        List titles = WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll('#recipes-list article h3'),
                heading => heading.textContent.trim());
        ''', null) as List
        WebUI.verifyEqual(titles, [title])
    }
}
