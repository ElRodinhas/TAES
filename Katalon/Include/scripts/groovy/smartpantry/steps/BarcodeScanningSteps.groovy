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
import com.kms.katalon.core.configuration.RunConfiguration

import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.driver.DriverFactory

import groovy.json.JsonOutput
import groovy.json.JsonSlurper

import java.time.Duration
import org.openqa.selenium.By
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

class BarcodeScanningSteps {
    private static final String BASE_URL = 'http://localhost:8000/scan.html'
    private String inventoryBeforeBarcodeSave

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    private TestObject byTestId(String testId) {
        TestObject field = new TestObject(testId)
        field.addProperty('css', ConditionType.EQUALS, "[data-testid='${testId}']")
        return field
    }

    private String readBarcodeInventory() {
        return (String) WebUI.executeJavaScript(
            "return localStorage.getItem('smartPantry_inventory');", null
        )
    }
	
	@Before('@barcode-scanning')
	void openCleanBrowser() {
		RunConfiguration.setWebDriverPreferencesProperty('args', ['--use-fake-ui-for-media-stream'])
		WebUI.openBrowser('')
		WebUI.navigateToUrl(BASE_URL)
		WebUI.executeJavaScript('localStorage.clear();', null)
		WebUI.refresh()
		WebUI.maximizeWindow()
	}

    @After('@barcode-scanning')
    void closeScannerBrowser() {
        WebUI.closeBrowser()
    }

    @Given('the user is on the scanner page')
    def userIsOnScannerPage() {
        RunConfiguration.setWebDriverPreferencesProperty('args', ['--use-fake-ui-for-media-stream'])
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.maximizeWindow()

        TestObject btnFallback = byId('btn-force-fallback')
        WebUI.waitForElementClickable(btnFallback, 10)
        WebUI.click(btnFallback)
        WebUI.waitForElementVisible(byId('manualBarcode'), 10)
    }

    @When('the user scans a known barcode {string}')
    def userScansKnownBarcode(String barcode) {
        WebUI.setText(byId('manualBarcode'), barcode)
        WebUI.click(byId('lookupBarcodeBtn'))
        WebUI.waitForElementVisible(byId('formContainer'), 10)

        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(15))
        wait.until(ExpectedConditions.not(ExpectedConditions.attributeToBe(
            By.id('productName'), 'value', 'A procurar produto...'
        )))
    }

    @When('the user scans an unlisted barcode {string}')
    def userScansUnlistedBarcode(String barcode) {
        WebUI.setText(byId('manualBarcode'), barcode)
        WebUI.click(byId('lookupBarcodeBtn'))
        WebUI.waitForElementVisible(byId('scanner-msg'), 10)

        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(15))
        wait.until(ExpectedConditions.not(ExpectedConditions.attributeToBe(
            By.id('productName'), 'value', 'A procurar produto...'
        )))
    }

    @When('edits the item name to {string}')
    def editsItemName(String newName) {
        WebUI.clearText(byId('productName'))
        WebUI.setText(byId('productName'), newName)
    }

    @When('fills the required form fields')
    def fillsRequiredFormFields() {
        BrowserTestSupport.setExpiry()
        WebUI.setText(byId('productQty'), '1')
    }

    @When('clicks the save button')
    def clicksSaveButton() {
        WebUI.click(byId('btn-save-item'))
    }

    @Then('the item form should be auto-filled with product details')
    def itemFormIsAutoFilled() {
        String productName = WebUI.getAttribute(byId('productName'), 'value')
        String productCategory = WebUI.getAttribute(byId('productCategory'), 'value')

        WebUI.verifyNotEqual(productName, null)
        WebUI.verifyNotEqual(productName, '')
        WebUI.verifyNotEqual(productCategory, null)
        WebUI.verifyNotEqual(productCategory, '')
    }

    @Then('the form should open for manual entry with empty product details')
    def formIsOpenForManualEntry() {
        WebUI.verifyElementVisible(byId('formContainer'))
        String productName = WebUI.getAttribute(byId('productName'), 'value')
        WebUI.verifyEqual(productName.isEmpty() || productName == '', true, FailureHandling.CONTINUE_ON_FAILURE)
        WebUI.verifyElementVisible(byId('scanner-msg'))
    }

    @Then('the item should be saved with the updated details')
    def itemIsSavedWithUpdatedDetails() {
        try {
            WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(10))
            wait.until(ExpectedConditions.urlContains('/pantry.html'))
        } catch (Exception e) {
            KeywordUtil.markFailedAndStop('Browser did not redirect to pantry.html in time.')
        }

        String currentUrl = WebUI.getUrl()
        WebUI.verifyMatch(currentUrl, '.*pantry\\.html', true)
        def inventory = new JsonSlurper().parseText(readBarcodeInventory())
        WebUI.verifyEqual(inventory.any { it.name == 'Produto Editado Teste' }, true)
    }

    @Given('the pantry contains Arroz with barcode {string}')
    def seedBarcodeInventory(String barcode) {
        def inventory = [[
            id: 'barcode-test-product', name: 'Arroz', barcode: barcode,
            category: 'Geral', quantity: 1, expiry: null
        ]]
        WebUI.executeJavaScript(
            "localStorage.setItem('smartPantry_inventory', arguments[0]);",
            [JsonOutput.toJson(inventory)]
        )
        inventoryBeforeBarcodeSave = readBarcodeInventory()

        WebUI.executeJavaScript(
            "document.getElementById('formContainer').style.display = 'block';", null
        )
        WebUI.waitForElementVisible(byTestId('input-item-name'), 10)
    }

    @When('I manually submit product {string} with barcode {string}')
    def submitManualBarcodeProduct(String name, String barcode) {
        WebUI.setText(byTestId('input-item-name'), name)
        if (barcode.isEmpty()) {
            WebUI.clearText(byTestId('barcode-input'))
        } else {
            WebUI.setText(byTestId('barcode-input'), barcode)
        }
        WebUI.setText(byTestId('input-item-category'), 'Geral')
        WebUI.setText(byTestId('input-item-qty'), '2')
        BrowserTestSupport.setExpiry()
        WebUI.click(byTestId('btn-save-item'))
    }

    @Then('the duplicate barcode error should be displayed')
    def verifyDuplicateBarcodeError() {
        TestObject message = byId('form-msg')
        WebUI.waitForElementVisible(message, 5)
        WebUI.verifyEqual(WebUI.getAttribute(message, 'class'), 'error')
        WebUI.verifyEqual(
            WebUI.getText(message),
            'Erro: Este código de barras já está associado a outro produto.'
        )
        WebUI.verifyEqual(WebUI.executeJavaScript('return document.activeElement.id;', null), 'barcodeVal')
    }

    @Then('the pantry inventory should remain unchanged')
    def verifyBarcodeInventoryUnchanged() {
        WebUI.verifyEqual(readBarcodeInventory(), inventoryBeforeBarcodeSave)
    }

    @Then('the pantry should contain {int} products')
    def verifyBarcodeInventoryCount(int count) {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(10))
        wait.until(ExpectedConditions.urlContains('/pantry.html'))
        def inventory = new JsonSlurper().parseText(readBarcodeInventory())
        WebUI.verifyEqual(inventory.size(), count)
    }

    @Then('pantry product {string} should have barcode {string} and quantity {int}')
    def verifySavedBarcodeProduct(String name, String barcode, int quantity) {
        def inventory = new JsonSlurper().parseText(readBarcodeInventory())
        def matches = inventory.findAll { it.name.equalsIgnoreCase(name) }
        WebUI.verifyEqual(matches.size(), 1)
        def product = matches.first()
        WebUI.verifyEqual(product.barcode, barcode.isEmpty() ? null : barcode)
        WebUI.verifyEqual(product.quantity.toString(), quantity.toString())
    }
}
