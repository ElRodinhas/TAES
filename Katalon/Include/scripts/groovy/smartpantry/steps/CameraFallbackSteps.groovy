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

import java.time.Duration
import org.openqa.selenium.By
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

class CameraFallbackSteps {
    private static final String BASE_URL = 'http://localhost:8000/scan.html'

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    @Before('@camera-fallback')
    void openCleanBrowser() {
        RunConfiguration.setWebDriverPreferencesProperty('args', ['--use-fake-ui-for-media-stream'])
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@camera-fallback')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('the user opens the camera fallback scanner page')
    def userOpensScannerPage() {
        WebUI.waitForPageLoad(5)
    }

    @When('the user forces the fallback mode')
    def userForcesFallbackMode() {
        TestObject btnFallback = byId('btn-force-fallback')

        if (WebUI.verifyElementVisible(btnFallback, FailureHandling.OPTIONAL)) {
            WebUI.click(btnFallback)
        } else {
            KeywordUtil.logInfo('Fallback button not visible; camera failed automatically and activated fallback.')
        }

        WebUI.waitForElementVisible(byId('fallback-container'), 5)
    }

    @Then('the camera area should be hidden')
    def cameraAreaIsHidden() {
        boolean isCameraHidden = WebUI.executeJavaScript(
            "return document.getElementById('camera-container').style.display === 'none';", null
        )
        WebUI.verifyEqual(isCameraHidden, true, FailureHandling.CONTINUE_ON_FAILURE)
    }

    @Then('the fallback area should be visible')
    def fallbackAreaIsVisible() {
        WebUI.verifyElementVisible(byId('fallback-container'))
    }

    @Then('the upload and manual options should be displayed')
    def uploadAndManualOptionsAreVisible() {
        WebUI.verifyElementVisible(byId('barcodeFile'))
        WebUI.verifyElementVisible(byId('manualBarcode'))
    }

    @When('the user enters a valid barcode manually {string}')
    def userEntersBarcodeManually(String barcode) {
        WebUI.setText(byId('manualBarcode'), barcode)
        WebUI.click(byId('lookupBarcodeBtn'))

        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(15))
        wait.until(ExpectedConditions.not(ExpectedConditions.attributeToBe(
            By.id('productName'), 'value', 'A procurar produto...'
        )))
    }

    @When('uploads a barcode image file')
    def userUploadsBarcodeImage() {
        String projectDir = RunConfiguration.getProjectDir()
        String imagePath = projectDir + '/images/barcode_test.png'

        WebUI.uploadFile(byId('barcodeFile'), imagePath)
        WebUI.waitForElementVisible(byId('formContainer'), 10)
    }

    @Then('the item form should open with the barcode filled from the image')
    def formIsOpenWithBarcodeFromImage() {
        WebUI.verifyElementVisible(byId('formContainer'))

        String barcodeValue = WebUI.getAttribute(byId('barcodeVal'), 'value')
        WebUI.verifyNotEqual(barcodeValue, '', FailureHandling.CONTINUE_ON_FAILURE)
        WebUI.verifyNotEqual(barcodeValue, null, FailureHandling.CONTINUE_ON_FAILURE)
    }
}