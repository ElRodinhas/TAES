package smartpantry.steps

import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

import static smartpantry.steps.BrowserTestSupport.byCss
import static smartpantry.steps.BrowserTestSupport.byId
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilClickable
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class EditDeleteCollectionsSteps {
    private static final String COLLECTIONS_KEY = 'smartPantry.collections.v1'
    private static final String RECIPES_KEY = 'smartPantry.generatedRecipes.v1'
    private static final String FILTER_KEY = 'smartPantry.activeCollectionFilter'
    private static final String COLLECTION_ID = 'collection-under-test'
    private static final String COLLECTION = "#collections-container [data-collection-id='${COLLECTION_ID}']"
    private static final String RECIPE_TITLES = '#saved-recipes [data-testid="saved-recipe-summary"] h2'

    @Given('the user is on the saved recipes page for editing')
    void openSavedRecipes() {
        navigateTo('saved-recipes.html')
        WebUI.maximizeWindow()
        waitUntilVisible(byId('saved-title'))
    }

    @Given('there is a collection named {string}')
    void seedCollection(String name) {
        WebUI.executeJavaScript('localStorage.setItem(arguments[0], arguments[1]);',
            [COLLECTIONS_KEY, JsonOutput.toJson([[id: COLLECTION_ID, name: name, recipeIds: []]])])
        WebUI.refresh()
    }

    @Given('there is a saved recipe {string} inside the collection {string}')
    void seedRecipeInsideCollection(String title, String collectionName) {
        Map recipe = [title: title, servings: 2, prepMinutes: 10, cookMinutes: 20, totalMinutes: 30,
                      ingredients: [[name: 'tomate', quantity: 100, unit: 'g', sourceIndex: 0]],
                      steps: ['Corta o tomate.']]
        Map unassignedRecipe = recipe + [title: 'Sopa de legumes']
        WebUI.executeJavaScript('''
            localStorage.setItem(arguments[0], arguments[2]);
            localStorage.setItem(arguments[1], arguments[3]);
        ''', [RECIPES_KEY, COLLECTIONS_KEY, JsonOutput.toJson([recipe, unassignedRecipe]),
              JsonOutput.toJson([[id: COLLECTION_ID, name: collectionName, recipeIds: [title]]])])
        WebUI.refresh()
    }

    private TestObject collectionButton(String name) {
        TestObject button = byCss("${COLLECTION} button[data-collection-name]")
        waitUntilVisible(button)
        WebUI.verifyElementText(button, name)
        return button
    }

    @Given('the collection {string} is selected as the active filter')
    void selectActiveCollection(String name) {
        WebUI.click(collectionButton(name))
        activeCollectionFilterShouldBe(name)
    }

    @When('the user edits the collection {string} to {string}')
    void renameCollection(String oldName, String newName) {
        collectionButton(oldName)
        WebUI.click(byCss("${COLLECTION} button[title='Editar coleção']"))
        TestObject nameField = byCss("${COLLECTION} input")
        waitUntilVisible(nameField)
        WebUI.setText(nameField, newName)
        TestObject saveButton = byCss("${COLLECTION} button.button-primary")
        waitUntilClickable(saveButton)
        WebUI.click(saveButton)
    }

    @When('the user deletes the collection {string}')
    void deleteCollection(String name) {
        collectionButton(name)
        WebUI.click(byCss("${COLLECTION} button[title='Apagar coleção']"))
        WebUI.acceptAlert()
    }

    @Then('the new collection {string} should appear in the list')
    void collectionShouldAppear(String name) {
        collectionButton(name)
    }

    @Then('the collection {string} should no longer exist')
    void collectionShouldNotExist(String name) {
        List names = WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll('#collections-container button[data-collection-name]'),
                button => button.textContent.trim());
        ''', null) as List
        assert !names.contains(name) : "Collection '${name}' is still displayed: ${names}"
    }

    @Then('the active collection filter should be {string}')
    void activeCollectionFilterShouldBe(String name) {
        WebUI.verifyElementAttributeValue(collectionButton(name), 'aria-pressed', 'true', 5)
    }

    @Then('the saved recipe {string} should still exist in the saved recipes list')
    void savedRecipeShouldStillExist(String title) {
        verifySavedRecipeIsDisplayed(title)
    }

    @Then('the recipes should not be filtered by any collection')
    void recipesShouldNotBeFiltered() {
        verifySavedRecipeIsDisplayed('Sopa de legumes')
        WebUI.verifyEqual(WebUI.executeJavaScript('return localStorage.getItem(arguments[0]);', [FILTER_KEY]), null)
    }

    private void verifySavedRecipeIsDisplayed(String title) {
        waitUntilVisible(byCss(RECIPE_TITLES))
        List titles = WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll(arguments[0]), heading => heading.textContent.trim());
        ''', [RECIPE_TITLES]) as List
        assert titles.contains(title) : "Recipe '${title}' is missing from the saved list: ${titles}"
    }
}
