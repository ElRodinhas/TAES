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
        WebUI.waitForElementClickable(byId('btn-fetch-recipes'), 10)
        Boolean clicked = WebUI.executeJavaScript('''
            const btn = Array.from(document.querySelectorAll('button'))
                .find(el => el.textContent.includes(arguments[0]));
            if (!btn) return false;
            btn.click();
            return true;
        ''', Arrays.asList(buttonText)) as Boolean
        assert clicked : "Could not find button with text '${buttonText}'"

        WebUI.waitForElementNotVisible(byId('loading-recipes'), 15, FailureHandling.OPTIONAL)
        WebUI.waitForElementVisible(byCss('article.household-card'), 10)
    }

    @When('I click on {string} on the first recipe')
    def iClickOnAddMissingFirstRecipe(String buttonText) {
        WebUI.waitForElementVisible(byCss('article.household-card'), 10)
        Boolean clicked = WebUI.executeJavaScript('''
            const btn = Array.from(document.querySelectorAll('article.household-card button'))
                .find(el => el.textContent.includes(arguments[0]));
            if (!btn) return false;
            btn.click();
            return true;
        ''', Arrays.asList(buttonText)) as Boolean
        assert clicked : "Could not find '${buttonText}' button on the first recipe card"
    }

    @When('I click on {string} on a recipe that uses {string}')
    def iClickOnAddMissingRecipeWithIngredient(String buttonText, String ingredient) {
        WebUI.waitForElementVisible(byCss('article.household-card'), 10)
        Boolean clicked = WebUI.executeJavaScript('''
            const targetIngredient = arguments[1].toLowerCase();
            const card = Array.from(document.querySelectorAll('article.household-card'))
                .find(el => el.textContent.toLowerCase().includes(targetIngredient));
            if (!card) return false;
            const btn = Array.from(card.querySelectorAll('button'))
                .find(el => el.textContent.includes(arguments[0]));
            if (!btn) return false;
            btn.click();
            return true;
        ''', Arrays.asList(buttonText, ingredient)) as Boolean
        assert clicked : "Could not find '${buttonText}' on a recipe card using '${ingredient}'"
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