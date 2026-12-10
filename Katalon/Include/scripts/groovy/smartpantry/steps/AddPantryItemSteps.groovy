package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType

class AddPantryItemSteps {
    private static final String BASE_URL = 'http://localhost:8000/scan.html'

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    @Before('@add-pantry-item')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear()', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@add-pantry-item')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('the user is on the product validation form')
    def navigateToForm() {
        WebUI.executeJavaScript("document.getElementById('formContainer').style.display = 'block';", null)
        WebUI.waitForElementVisible(byId('productName'), 10)
    }

    @Given('the user fills the product name with {string}')
    def fillProductName(String name) {
        WebUI.setText(byId('productName'), name)
    }

    @Given('the user sets the category to {string}')
    def fillCategory(String category) {
        WebUI.setText(byId('productCategory'), category)
    }

    @Given('the user types a new custom category {string}')
    def fillCustomCategory(String category) {
        WebUI.setText(byId('productCategory'), category)
    }

    @Given('the user sets the quantity to {string}')
    def fillQuantity(String qty) {
        WebUI.setText(byId('productQty'), qty)
    }

    @Given('the user selects the unit {string}')
	def selectUnit(String unitLabel) {
    WebUI.selectOptionByLabel(byId('productUnit'), unitLabel, false)
	}

    @Given('the user sets the expiration date to {string}')
    def fillExpirationDate(String expiry) {
        String isoDate = java.time.LocalDate.parse(expiry,
            java.time.format.DateTimeFormatter.ofPattern('dd-MM-yyyy')).toString()
        BrowserTestSupport.setExpiry(isoDate)
    }

    @Given('the product has a valid future expiration date')
    void fillValidExpirationDate() {
        BrowserTestSupport.setExpiry()
    }

    @Given('the user leaves the product name empty')
    def emptyProductName() {
        WebUI.clearText(byId('productName'))
    }

    @When('the user clicks the "Guardar na Despensa" button')
    def clickSaveButton() {
        WebUI.click(byId('btn-save-item'))
    }

    @Then('the item should be saved in the pantry successfully')
    def verifyItemSaved() {
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        assert inventoryJson != null && inventoryJson.contains('Arroz Agulha')
    }

    @Then('a success message is displayed')
    def verifySuccessMessage() {
        WebUI.waitForElementVisible(byId('form-msg'), 5)
        WebUI.verifyElementVisible(byId('form-msg'))
        String msg = WebUI.getText(byId('form-msg'))
        assert msg.contains('Sucesso')
    }

    @Then('the system should display an error message regarding the missing name')
    def verifyErrorMessage() {
        WebUI.waitForElementVisible(byId('form-msg'), 5)
        WebUI.verifyElementVisible(byId('form-msg'))
        String msg = WebUI.getText(byId('form-msg'))
        assert msg.contains('nome do produto é obrigatório')
    }

    @Then('the item must not be saved in the pantry')
    def verifyItemNotSaved() {
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        if (inventoryJson != null) {
            assert !inventoryJson.contains('"name":""')
        }
    }

    @Then('the item should be saved in the pantry with the category {string}')
    def verifyCustomCategorySaved(String category) {
        String inventoryJson = WebUI.executeJavaScript("return localStorage.getItem('smartPantry_inventory');", null)
        assert inventoryJson != null && inventoryJson.contains(category)
    }
}
