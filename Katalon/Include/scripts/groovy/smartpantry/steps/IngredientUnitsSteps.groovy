package smartpantry.steps

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.webui.driver.DriverFactory
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import io.cucumber.java.After
import io.cucumber.java.Before
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When
import org.openqa.selenium.support.ui.WebDriverWait
import java.time.Duration
import java.time.LocalDate

// Test-first UI contract (controls intentionally absent before implementation):
// Entry selects: #productUnit, #input-item-unit.
// Edit selects: pantry [name="edit-unit"], shopping #edit-item-unit-0.
// Transfer select: #batch-unit-0. All select values use UNITS below.
// Each list row exposes visible "quantity unit" text as data-testid="ingredient-amount".
class IngredientUnitsSteps {
    private static final String BASE_URL = 'http://localhost:8000/'
    private static final String PANTRY = 'smartPantry_inventory'
    private static final String SHOPPING = 'smartPantry.shoppingList'
    private static final List<String> UNITS = ['un', 'g', 'kg', 'ml', 'l', 'tsp', 'tbsp']
    private String destination
    private String beforePantry
    private String beforeShopping
    private String expiry = LocalDate.now().plusDays(30).toString()

    private TestObject css(String selector) {
        TestObject object = new TestObject(selector)
        object.addProperty('css', ConditionType.EQUALS, selector)
        return object
    }

    private void visible(String selector) {
        WebUI.verifyEqual(WebUI.waitForElementVisible(css(selector), 10), true)
    }

    private void click(String selector) {
        WebUI.verifyEqual(WebUI.waitForElementClickable(css(selector), 10), true)
        WebUI.click(css(selector))
    }

    private String key() { destination == 'pantry' ? PANTRY : SHOPPING }
    private String listPage() { destination == 'pantry' ? 'pantry.html' : 'shopping-list.html' }
    private String unitSelector() { destination == 'pantry' ? '#productUnit' : '#input-item-unit' }

    private String raw(String storageKey) {
        return WebUI.executeJavaScript('return localStorage.getItem(arguments[0]);', [storageKey]) as String
    }

    private List records(String storageKey) {
        return new JsonSlurper().parseText(raw(storageKey) ?: '[]') as List
    }

    private void store(String storageKey, List items) {
        WebUI.executeJavaScript('localStorage.setItem(arguments[0], arguments[1]);',
            [storageKey, JsonOutput.toJson(items)])
    }

    private Map ingredient(String name, String quantity, String unit) {
        Map item = [id: 'units-item', name: name, quantity: new BigDecimal(quantity),
            category: 'Mercearia', expiry: expiry, barcode: null, checked: false]
        if (unit != null) item.unit = unit
        return item
    }

    private void rememberLists() {
        beforePantry = raw(PANTRY)
        beforeShopping = raw(SHOPPING)
    }

    @Before('@ingredient-units')
    void startUnitsScenario() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL + 'shopping-list.html')
        // Only these application keys on the local test origin are seeded.
        store(PANTRY, [])
        store(SHOPPING, [])
        WebUI.executeJavaScript('localStorage.setItem(arguments[0], arguments[1]);', [
            'smartPantry.households.v1', JsonOutput.toJson([
                version: 1, activeHouseholdId: 'units-household', households: [[
                    id: 'units-household', name: 'Units test household', servings: 2,
                    lifestyle: 'omnivore', allergies: [], excludedIngredients: []
                ]]
            ])
        ])
    }

    @After('@ingredient-units')
    void closeUnitsScenario() {
        WebUI.closeBrowser()
    }

    @Given('the units test opens the {string} entry form')
    void openEntry(String target) {
        assert target in ['pantry', 'shopping list']
        destination = target
        WebUI.navigateToUrl(BASE_URL + (target == 'pantry' ? 'scan.html' : 'shopping-list.html'))
        if (target == 'pantry') {
            // Isolate quantity entry from camera permissions and external product lookup.
            // Selenium waits for this promise before interacting with the real form.
            WebUI.executeJavaScript('return pararCamara().then(() => mostrarFormulario());', null)
        }
        visible(target == 'pantry' ? '#productName' : '#input-item-name')
        rememberLists()
    }

    @Then('the units entry selector offers all supported units and defaults to {string}')
    void verifyUnitOptions(String defaultUnit) {
        visible(unitSelector())
        List values = WebUI.executeJavaScript(
            'return Array.from(document.querySelector(arguments[0]).options).map(o => o.value);',
            [unitSelector()]) as List
        assert values.containsAll(UNITS) : "Missing unit choices: ${UNITS - values}"
        WebUI.verifyOptionSelectedByValue(css(unitSelector()), defaultUnit, false, 5)
        WebUI.verifyNotEqual(WebUI.getText(css(unitSelector() + ' option[value="tsp"]')),
            WebUI.getText(css(unitSelector() + ' option[value="tbsp"]')))
    }

    @When('the units test enters {string} with quantity {string} and unit {string}')
    void fillEntry(String name, String quantity, String unit) {
        WebUI.setText(css(destination == 'pantry' ? '#productName' : '#input-item-name'), name)
        WebUI.setText(css(destination == 'pantry' ? '#productQty' : '#input-item-qty'), quantity)
        visible(unitSelector())
        WebUI.selectOptionByValue(css(unitSelector()), unit, false)
        if (destination == 'pantry') {
            WebUI.setText(css('#productCategory'), 'Mercearia')
            WebUI.executeJavaScript('document.getElementById("productExpiry").value = arguments[0];', [expiry])
        }
    }

    @When('the units test saves the entry')
    void saveEntry() {
        click(destination == 'pantry' ? '#btn-save-item' : '#btn-add-item')
    }

    private void verifyRecord(String storageKey, String name, String quantity, String unit) {
        List matches = records(storageKey).findAll { it.name == name }
        assert matches.size() == 1 : "Expected exactly one ${name}: ${matches}"
        assert new BigDecimal(matches[0].quantity.toString()) == new BigDecimal(quantity)
        assert matches[0].unit == unit : "Expected ${unit}, got ${matches[0].unit}"
    }

    @Then('the units test finds exactly 1 {string} record with quantity {string} and unit {string}')
    void verifySaved(String name, String quantity, String unit) {
        // Wait for persistence rather than sleeping through the scanner's navigation delay.
        new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(10)).until { driver ->
            records(key()).any { it.name == name && it.unit == unit &&
                new BigDecimal(it.quantity.toString()) == new BigDecimal(quantity) }
        }
        verifyRecord(key(), name, quantity, unit)
    }

    @When('the units test reloads the list')
    void reloadList() {
        WebUI.navigateToUrl(BASE_URL + listPage())
        WebUI.refresh()
        visible(destination == 'pantry' ? '#pantry-list' : '#shopping-list-container')
    }

    @Then('the units list displays {string} with quantity {string} and unit {string}')
    void verifyDisplayed(String name, String quantity, String unit) {
        // New UI contract: amount text inside each row, independent of hidden edit controls.
        String row = destination == 'pantry' ? '#pantry-list .pantry-item' : '#shopping-list-container > li'
        visible(row + ' [data-testid="ingredient-amount"]')
        List rows = WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll(arguments[0])).map(row => ({
                text: row.innerText,
                amount: row.querySelector('[data-testid="ingredient-amount"]')?.innerText || ''
            }));
        ''', [row]) as List
        Map labels = [un: ['un', 'unidades'], g: ['g'], kg: ['kg'], ml: ['ml'],
            l: ['l', 'L'], tsp: ['tsp', 'colher de chá', 'colheres de chá'],
            tbsp: ['tbsp', 'colher de sopa', 'colheres de sopa']]
        assert rows.any { item ->
            item.text.contains(name) && labels[unit].any { label ->
                item.amount.trim().replaceAll(/\s+/, ' ').replace(',', '.') == quantity + ' ' + label
            }
        } : "Expected visible ${name}: ${quantity} ${unit}; got ${rows}"
    }

    @Given('the units test seeds {string} with {string}, quantity {string} and unit {string}')
    void seedItem(String target, String name, String quantity, String unit) {
        destination = target
        store(key(), [ingredient(name, quantity, unit)])
        reloadList()
    }

    @Given('the units test seeds {string} with {string}, quantity {string} and no unit')
    void seedLegacyItem(String target, String name, String quantity) {
        seedItem(target, name, quantity, null)
    }

    @When('the units test edits the ingredient to quantity {string} and unit {string}')
    void editItem(String quantity, String unit) {
        String row = destination == 'pantry' ? '#pantry-list .pantry-item ' : '#shopping-list-container > li '
        click(row + '.btn-edit')
        String qty = destination == 'pantry' ? row + '[name="edit-quantity"]' : '#edit-item-qty-0'
        String selector = destination == 'pantry' ? row + '[name="edit-unit"]' : '#edit-item-unit-0'
        visible(selector)
        String existingUnit = records(key())[0].unit ?: 'un'
        WebUI.verifyOptionSelectedByValue(css(selector), existingUnit, false, 5)
        WebUI.setText(css(qty), quantity)
        WebUI.selectOptionByValue(css(selector), unit, false)
        click(destination == 'pantry' ? row + '.btn-save-edit' : '#btn-save-edit-0')
    }

    @Then('the units test rejects the entry without changing either list')
    void verifyRejected() {
        boolean alertVisible = WebUI.waitForAlert(1)
        if (alertVisible) {
            assert WebUI.getAlertText().trim()
            WebUI.acceptAlert()
        } else {
            // Accept native form validation or a visible application error.
            String selector = destination == 'pantry' ? '#productQty' : '#input-item-qty'
            boolean nativeError = WebUI.executeJavaScript(
                'return !document.querySelector(arguments[0]).checkValidity();', [selector]) as boolean
            if (!nativeError) {
                String message = destination == 'pantry' ? '#form-msg' : '#shopping-list-msg'
                visible(message)
                assert WebUI.getText(css(message)).trim()
            }
        }
        assert raw(PANTRY) == beforePantry : 'Rejected entry changed pantry storage'
        assert raw(SHOPPING) == beforeShopping : 'Rejected entry changed shopping storage'
    }

    @When('the units test opens the transfer of the purchased ingredient')
    void openTransfer() {
        destination = 'shopping list'
        WebUI.navigateToUrl(BASE_URL + listPage())
        click('#shopping-list-container input[type="checkbox"]')
        click('#btn-open-batch-transfer')
        visible('#batch-transfer-section')
    }

    @Then('the units transfer starts with quantity {string} and unit {string}')
    void verifyTransferDefaults(String quantity, String unit) {
        visible('#batch-unit-0')
        assert new BigDecimal(WebUI.getAttribute(css('#batch-qty-0'), 'value')) == new BigDecimal(quantity)
        WebUI.verifyOptionSelectedByValue(css('#batch-unit-0'), unit, false, 5)
    }

    @When('the units test transfers quantity {string} and unit {string}')
    void transfer(String quantity, String unit) {
        WebUI.setText(css('#batch-qty-0'), quantity)
        visible('#batch-unit-0')
        WebUI.selectOptionByValue(css('#batch-unit-0'), unit, false)
        WebUI.selectOptionByValue(css('#batch-category-0'), 'Mercearia', false)
        WebUI.executeJavaScript('document.getElementById("batch-expiry-0").value = arguments[0];', [expiry])
        click('#btn-confirm-batch-transfer')
        WebUI.verifyEqual(WebUI.waitForElementNotVisible(css('#batch-transfer-section'), 10), true)
    }

    @Then('the units test pantry contains {string} with quantity {string} and unit {string}')
    void verifyTransferred(String name, String quantity, String unit) {
        verifyRecord(PANTRY, name, quantity, unit)
        Map item = records(PANTRY).find { it.name == name }
        assert item.category == 'Mercearia'
        assert item.expiry == expiry
    }

    @Then('the units test shopping list is empty')
    void verifyShoppingEmpty() {
        assert records(SHOPPING).isEmpty()
    }

    @When('the units test opens the pantry list')
    void openPantryList() {
        destination = 'pantry'
        reloadList()
    }

    @When('the units test adds more flour via {string} with quantity {string} and unit {string}')
    void addMoreFlour(String source, String quantity, String unit) {
        if (source == 'entry') {
            openEntry('pantry')
            fillEntry('Farinha', quantity, unit)
            saveEntry()
            new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(10)).until { driver ->
                driver.getCurrentUrl().contains('/pantry.html')
            }
        } else {
            assert source == 'transfer'
            store(SHOPPING, [ingredient('Farinha', quantity, unit)])
            openTransfer()
            transfer(quantity, unit)
            verifyShoppingEmpty()
        }
        destination = 'pantry'
    }

    @Then('the units test finds exactly 2 flour records keeping {string} {string} and {string} {string} separate')
    void verifySeparateUnits(String qty1, String unit1, String qty2, String unit2) {
        List flour = records(PANTRY).findAll { it.name == 'Farinha' }
        assert flour.size() == 2 : "Different units must remain separate: ${flour}"
        assert flour.any { it.unit == unit1 && new BigDecimal(it.quantity.toString()) == new BigDecimal(qty1) }
        assert flour.any { it.unit == unit2 && new BigDecimal(it.quantity.toString()) == new BigDecimal(qty2) }
    }
}
