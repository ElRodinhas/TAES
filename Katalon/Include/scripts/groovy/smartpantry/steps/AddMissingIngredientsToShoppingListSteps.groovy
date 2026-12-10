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

class AddMissingIngredientsToShoppingListSteps {
    private static final String BASE_URL = 'http://localhost:8000/recipes.html'
    private static final String SHOPPING_LIST_URL = 'http://localhost:8000/shopping-list.html'

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    private TestObject byCss(String selector) {
        TestObject to = new TestObject(selector)
        to.addProperty('css', ConditionType.EQUALS, selector)
        return to
    }

    @Before('@add-missing-ingredients')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@add-missing-ingredients')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('I am on the recipes page')
    def iAmOnTheRecipesPage() {
        WebUI.waitForElementVisible(byId('btn-fetch-recipes'), 10)
    }

    @Given('my pantry has the ingredient {string}')
    def myPantryHasIngredient(String ingredientName) {
        String js = "localStorage.setItem('smartPantry_inventory', JSON.stringify([{name: arguments[0], quantity: 1, expiry: '2027-12-31'}]));"
        WebUI.executeJavaScript(js, Arrays.asList(ingredientName))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Given('my shopping list is empty')
    def myShoppingListIsEmpty() {
        WebUI.executeJavaScript("localStorage.setItem('smartPantry.shoppingList', JSON.stringify([]));", null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @When('I click on {string}')
    def iClickOn(String buttonText) {
        BrowserTestSupport.mockRecipeSearch([
            [id: 1101, title: 'Tomato with onion', image: './icons/icon-192.png',
                usedIngredients: [[name: 'Tomato']], missedIngredients: [
                    [name: 'Onion', amount: 1, unit: 'un'],
                    [name: 'Tomato', amount: 1, unit: 'un']
                ]]
        ])
        TestObject search = byId('btn-fetch-recipes')
        assert WebUI.waitForElementClickable(search, 10)
        assert WebUI.getText(search).contains(buttonText)
        WebUI.click(search)
        assert WebUI.waitForElementVisible(byCss('#recipes-list article.household-card'), 10)
        WebUI.verifyElementText(byId('recipe-count'), '1')
    }

    @When('I click on {string} on the first recipe')
    def iClickOnAddMissingFirstRecipe(String buttonText) {
        clickAddMissing('#recipes-list article.household-card:first-child', buttonText)
    }

    @When('I click on {string} on a recipe that uses {string}')
    def iClickOnAddMissingRecipeWithIngredient(String buttonText, String ingredient) {
        int index = ((Number) WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll('#recipes-list article.household-card'))
                .findIndex(card => card.textContent.toLowerCase().includes(arguments[0].toLowerCase()));
        ''', [ingredient])).intValue()
        assert index >= 0 : "Could not find a recipe using '${ingredient}'"
        clickAddMissing("#recipes-list article:nth-child(${index + 1})", buttonText)
    }

    private void clickAddMissing(String cardSelector, String buttonText) {
        TestObject button = byCss(cardSelector + ' [data-testid="add-missing-ingredients"]')
        assert WebUI.waitForElementClickable(button, 10) : "Missing add-ingredients button on ${cardSelector}"
        assert WebUI.getText(button).contains(buttonText)
        // WebUI returns control with the native alert open for the next step.
        WebUI.click(button)
    }

    @Then('I accept the confirmation alert')
    def iAcceptTheConfirmationAlert() {
        WebUI.waitForAlert(5)
        WebUI.acceptAlert()
    }

    @Then('I navigate to the shopping list page')
    def iNavigateToTheShoppingListPage() {
        WebUI.navigateToUrl(SHOPPING_LIST_URL)
        WebUI.waitForPageLoad(5)
    }

    @Then('I should NOT see the ingredient {string} in the shopping list')
    def iShouldNotSeeIngredient(String ingredient) {
        WebUI.verifyTextNotPresent(ingredient, false, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the shopping list should not be empty')
    def theShoppingListShouldNotBeEmpty() {
        WebUI.waitForElementVisible(byCss('#shopping-list-container li'), 5)
        WebUI.verifyElementPresent(byCss('#shopping-list-container li'), 5, FailureHandling.STOP_ON_FAILURE)
    }
}