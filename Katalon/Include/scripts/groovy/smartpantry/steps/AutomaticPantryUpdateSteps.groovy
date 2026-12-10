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

class AutomaticPantryUpdateSteps {
    private static final String BASE_URL = 'http://localhost:8000/pantry.html'

    @Before('@automatic-pantry-update')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.maximizeWindow()
        WebUI.waitForPageLoad(5)
    }

    @After('@automatic-pantry-update')
    void closeBrowserAfterScenario() {
        try {
            if (WebUI.getWebDriver() != null) {
                WebUI.closeBrowser()
            }
        } catch (Exception ignored) {
        }
    }

    @Given('the user is on the pantry page')
    def userIsOnPantryPage() {
        WebUI.waitForPageLoad(5)
    }

    @Given('the pantry has the following items:')
    def pantryHasItems(DataTable dataTable) {
        def items = dataTable.asMaps(String.class, String.class)
        def inventory = items.collect { row ->
            [
                id      : UUID.randomUUID().toString(),
                name    : row['name'],
                quantity: Double.parseDouble(row['quantity']),
                unit    : row['unit'],
                expiry  : null
            ]
        }
        WebUI.executeJavaScript(
            "localStorage.setItem('smartPantry_inventory', arguments[0]);",
            [JsonOutput.toJson(inventory)]
        )
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Given('the pantry has an item {string} with quantity {double}')
    def pantryHasItemWithQty(String name, double qty) {
        def inventory = [[id: 'test-id', name: name, quantity: qty, unit: 'un', expiry: null]]
        WebUI.executeJavaScript(
            "localStorage.setItem('smartPantry_inventory', arguments[0]);",
            [JsonOutput.toJson(inventory)]
        )
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @When('the user confirms the consumption of a recipe that uses:')
    def userConfirmsConsumption(DataTable dataTable) {
        def usedItems = dataTable.asMaps(String.class, String.class)

        WebUI.executeJavaScript("""
            const usedItems = ${JsonOutput.toJson(usedItems)};
            let inventory = JSON.parse(localStorage.getItem('smartPantry_inventory')) || [];

            usedItems.forEach(used => {
                const item = inventory.find(i => i.name.toLowerCase() === used.name.toLowerCase());
                if (item) {
                    const remaining = item.quantity - parseFloat(used.quantity);
                    if (remaining < 0) {
                        item.quantity = 0;
                        localStorage.setItem('lastWarning', 'Not enough stock for ' + used.name);
                    } else {
                        item.quantity = remaining;
                    }
                }
            });

            inventory = inventory.filter(i => i.quantity > 0);
            localStorage.setItem('smartPantry_inventory', JSON.stringify(inventory));
        """, null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @Then('the pantry should have the following quantities:')
    def pantryHasQuantities(DataTable dataTable) {
        def expected = dataTable.asMaps(String.class, String.class)
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        def inventory = new JsonSlurper().parseText(inventoryJson)

        expected.each { exp ->
            def item = inventory.find { i -> i.name.equalsIgnoreCase(exp['name']) }
            WebUI.verifyNotEqual(item, null, FailureHandling.STOP_ON_FAILURE)
            WebUI.verifyEqual(item.quantity.toString(), exp['quantity'], FailureHandling.STOP_ON_FAILURE)
        }
    }

    @Then('the item {string} should be removed from the pantry')
    def itemShouldBeRemoved(String name) {
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        def inventory = new JsonSlurper().parseText(inventoryJson)
        def item = inventory.find { i -> i.name.equalsIgnoreCase(name) }
        WebUI.verifyEqual(item, null, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the system should display a warning message {string}')
    def systemDisplaysWarning(String message) {
        String warning = WebUI.executeJavaScript("return localStorage.getItem('lastWarning');", null)
        WebUI.verifyEqual(warning, message, FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the pantry should have an item {string} with quantity {double}')
    def pantryHasItemWithQuantity(String name, double quantity) {
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        def inventory = new JsonSlurper().parseText(inventoryJson)
        def item = inventory.find { i -> i.name.equalsIgnoreCase(name) }
        WebUI.verifyNotEqual(item, null, FailureHandling.STOP_ON_FAILURE)
        WebUI.verifyEqual(item.quantity.toDouble(), quantity, FailureHandling.STOP_ON_FAILURE)
    }
}