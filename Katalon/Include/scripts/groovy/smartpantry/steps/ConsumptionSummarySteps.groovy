package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType

import com.kms.katalon.core.webui.driver.DriverFactory

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.openqa.selenium.By
import org.openqa.selenium.WebElement

class ConsumptionSummarySteps {
    private static final String BASE_URL = 'http://localhost:8000/saved-recipes.html'

    @Before('@consumption-summary')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@consumption-summary')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('I have a saved recipe {string} requiring {string} {string} of {string} and {string} {string} of {string}')
    def seedSavedRecipe(String title, String qty1, String unit1, String ing1, String qty2, String unit2, String ing2) {
        def recipes = [[
            title       : title,
            servings    : 2,
            prepMinutes : 5,
            cookMinutes : 5,
            totalMinutes: 10,
            ingredients : [
                [name: ing1, quantity: Double.parseDouble(qty1), unit: unit1, sourceIndex: 0],
                [name: ing2, quantity: Double.parseDouble(qty2), unit: unit2, sourceIndex: 1]
            ],
            steps       : ['Preparar os ingredientes e cozinhar durante 5 minutos.']
        ]]

        String json = JsonOutput.toJson(recipes)
        WebUI.executeJavaScript("localStorage.setItem('smartPantry.generatedRecipes.v1', arguments[0]);", Arrays.asList(json))
    }

    @Given('my pantry has {string} {string} of {string} and {string} {string} of {string}')
    def seedPantryInventory(String qty1, String unit1, String ing1, String qty2, String unit2, String ing2) {
        def inventory = [
            [name: ing1, quantity: Double.parseDouble(qty1), unit: unit1],
            [name: ing2, quantity: Double.parseDouble(qty2), unit: unit2]
        ]

        String json = JsonOutput.toJson(inventory)
        WebUI.executeJavaScript("localStorage.setItem('smartPantry_inventory', arguments[0]);", Arrays.asList(json))
    }

    @When('I open the saved recipes page and expand {string}')
    def openAndExpandRecipe(String title) {
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
        def driver = DriverFactory.getWebDriver()
        WebElement summary = driver.findElement(By.cssSelector('[data-testid="saved-recipe-summary"]'))
        assert summary.getText().contains(title)
        summary.click()
    }

    @When('I mark the recipe as prepared')
    def markRecipePrepared() {
        def driver = DriverFactory.getWebDriver()
        WebElement prepBtn = driver.findElement(By.cssSelector('[data-testid="btn-mark-prepared"]'))
        prepBtn.click()
    }

    @Then('the consumption summary should be displayed with {string} ingredients')
    def verifyConsumptionSummary(String expectedCount) {
        def driver = DriverFactory.getWebDriver()
        List<WebElement> panels = driver.findElements(By.cssSelector('[data-testid="consumption-summary"]'))
        assert panels.size() == 1 : 'Expected consumption summary panel to be visible'

        List<WebElement> items = panels[0].findElements(By.cssSelector('[data-testid="consumption-summary-item"]'))
        assert items.size() == Integer.parseInt(expectedCount)
    }

    @When('I adjust the consumed quantity of {string} to {string}')
    def adjustConsumedQuantity(String ingredientName, String newQty) {
        def driver = DriverFactory.getWebDriver()
        WebElement input = driver.findElement(By.cssSelector("[data-testid='consumption-qty-input'][data-ingredient-name='${ingredientName}']"))
        input.clear()
        input.sendKeys(newQty)
    }

    @When('I confirm the final consumed amounts')
    def confirmConsumptionSummary() {
        def driver = DriverFactory.getWebDriver()
        WebElement confirmBtn = driver.findElement(By.cssSelector('[data-testid="btn-confirm-summary"]'))
        confirmBtn.click()
        try {
            WebUI.acceptAlert()
        } catch (Exception ignored) {
        }
    }

    @Then('the pantry stock for {string} should be {string}')
    def verifyPantryStock(String ingredientName, String expectedQty) {
        String raw = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null) as String
        def inventory = new JsonSlurper().parseText(raw ?: '[]')
        def item = inventory.find { it.name.equalsIgnoreCase(ingredientName) }
        double expected = Double.parseDouble(expectedQty)

        if (expected == 0d) {
            assert item == null : "Expected ${ingredientName} to be removed from pantry inventory"
        } else {
            assert item != null : "Expected ${ingredientName} to remain in pantry inventory"
            assert Double.compare((item.quantity as Double), expected) == 0
        }
    }
}