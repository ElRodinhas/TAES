package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType

import groovy.json.JsonOutput

class EditAndRemovePantryItemSteps {
    private static final String BASE_URL = 'http://localhost:8000/pantry.html'
    private static final String STORAGE_KEY = 'smartPantry_inventory'

    private TestObject byCss(String selector) {
        TestObject to = new TestObject(selector)
        to.addProperty('css', ConditionType.EQUALS, selector)
        return to
    }

    private void clickItemAction(String itemName, String buttonClass) {
        String script = """
            const card = Array.from(document.querySelectorAll('#pantry-list .pantry-item'))
                .find(el => el.querySelector('h3')?.textContent.trim() === arguments[0]);
            return card ? card.getAttribute('data-id') : null;
        """
        String itemId = WebUI.executeJavaScript(script, [itemName]) as String
        assert itemId != null : "Could not find pantry item '${itemName}'"
        TestObject button = byCss("#pantry-list .pantry-item[data-id='${itemId}'] ${buttonClass}")
        assert WebUI.waitForElementClickable(button, 10) : "Could not find button '${buttonClass}' for '${itemName}'"
        WebUI.click(button)
    }

    private boolean pantryContainsText(String text) {
        String script = """
            const container = document.getElementById('pantry-list') || document.body;
            return container.textContent.includes(arguments[0]);
        """
        return WebUI.executeJavaScript(script, Arrays.asList(text)) as Boolean
    }

    @Before('@edit-remove-pantry-item')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear()', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@edit-remove-pantry-item')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('the user is on the pantry list page')
    def userOnPantryPage() {
        WebUI.waitForPageLoad(5)
    }

    @Given('there is an item named {string} in the pantry')
    def itemExistsInPantry(String itemName) {
        String payload = JsonOutput.toJson([
            [id: '12345', name: itemName, category: 'Geral', quantity: 1, unit: 'Unidades', expiry: '2026-12-31']
        ])
        WebUI.executeJavaScript('localStorage.setItem(arguments[0], arguments[1]);', Arrays.asList(STORAGE_KEY, payload))
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
        assert pantryContainsText(itemName) : "Expected '${itemName}' to be rendered in pantry"
    }

    @When('the user clicks to edit the quantity of {string}')
    def clickEditQuantity(String itemName) {
        clickItemAction(itemName, '.btn-edit')
    }

    @When('changes the value to {string}')
    def changeQuantityValue(String newQuantity) {
        TestObject inputQtd = byCss("input[name='edit-quantity']")
        WebUI.waitForElementVisible(inputQtd, 5)
        WebUI.clearText(inputQtd)
        WebUI.setText(inputQtd, newQuantity)
    }

    @When('saves the edit')
    def saveEdit() {
        WebUI.click(byCss('button.btn-save-edit'))
    }

    @Then('the item {string} should show the updated quantity of {string}')
    def verifyUpdatedQuantity(String itemName, String expectedQuantity) {
        String script = """
            const cards = Array.from(document.querySelectorAll('#pantry-list > div, .pantry-item, [data-testid="pantry-item"]'));
            const card = cards.find(el => el.textContent.includes(arguments[0]));
            return card ? card.textContent.includes(arguments[1]) : false;
        """
        Boolean matched = WebUI.executeJavaScript(script, Arrays.asList(itemName, expectedQuantity)) as Boolean
        assert matched : "Expected '${itemName}' to display quantity '${expectedQuantity}'"
    }

    @When('the user clicks to delete the item {string}')
    def clickDelete(String itemName) {
        clickItemAction(itemName, '.btn-delete')
    }

    @When('confirms the removal action')
    def confirmRemoval() {
        assert WebUI.waitForAlert(5) : 'Expected the removal confirmation'
        WebUI.acceptAlert()
    }

    @Then('the item {string} should disappear from the pantry list')
    def verifyItemDisappeared(String itemName) {
        assert !pantryContainsText(itemName) : "Expected '${itemName}' to be removed from pantry"
    }
}
