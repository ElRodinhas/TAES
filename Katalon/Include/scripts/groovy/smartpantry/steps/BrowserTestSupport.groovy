package smartpantry.steps

import com.kms.katalon.core.model.FailureHandling
import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import internal.GlobalVariable
import java.time.Duration
import org.openqa.selenium.By
import org.openqa.selenium.ElementNotInteractableException
import org.openqa.selenium.StaleElementReferenceException
import org.openqa.selenium.support.ui.WebDriverWait
import com.kms.katalon.core.webui.driver.DriverFactory

class BrowserTestSupport {
    private static final String DEFAULT_BASE_URL = 'http://localhost:8000/'

    static String appUrl(String path = '') {
        String baseUrl
        try {
            baseUrl = GlobalVariable.appBaseUrl?.trim() ?: DEFAULT_BASE_URL
        } catch (MissingPropertyException ignored) {
            // Studio can still use a generated GlobalVariable class from an older profile.
            baseUrl = DEFAULT_BASE_URL
        }
        return baseUrl.replaceFirst('/+$', '') + '/' + path.replaceFirst('^/+', '')
    }

    static void navigateTo(String path = '') {
        WebUI.navigateToUrl(appUrl(path))
    }

    static TestObject byId(String id) {
        TestObject object = new TestObject(id)
        object.addProperty('id', ConditionType.EQUALS, id)
        return object
    }

    static TestObject byCss(String selector) {
        TestObject object = new TestObject(selector)
        object.addProperty('css', ConditionType.EQUALS, selector)
        return object
    }

    static TestObject byTestId(String id) {
        return byCss("[data-testid='${id}']")
    }

    static void waitUntilVisible(TestObject object, int seconds = 10) {
        assert WebUI.waitForElementVisible(object, seconds, FailureHandling.OPTIONAL) :
            "Timed out after ${seconds}s waiting for ${object.objectId} to be visible"
    }

    static void waitUntilClickable(TestObject object, int seconds = 10) {
        assert WebUI.waitForElementClickable(object, seconds, FailureHandling.OPTIONAL) :
            "Timed out after ${seconds}s waiting for ${object.objectId} to be clickable"
    }

    static void activateScannerFallback(int seconds = 10) {
        def driver = DriverFactory.getWebDriver()
        boolean fallbackRequested = false
        new WebDriverWait(driver, Duration.ofSeconds(seconds)).withMessage(
            'Expected manual barcode entry after automatic or user-selected camera fallback'
        ).until {
            try {
                if (driver.findElements(By.id('manualBarcode')).any { it.isDisplayed() }) return true
                def buttons = driver.findElements(By.id('btn-force-fallback'))
                    .findAll { it.isDisplayed() && it.isEnabled() }
                if (buttons && !fallbackRequested) {
                    buttons.first().click()
                    fallbackRequested = true
                }
                return driver.findElements(By.id('manualBarcode')).any { it.isDisplayed() }
            } catch (ElementNotInteractableException | StaleElementReferenceException ignored) {
                // Camera startup may hide the button by activating fallback between polls.
                return false
            }
        }
        waitUntilVisible(byId('fallback-container'), seconds)
    }

    static void setExpiry(String isoDate = null) {
        WebUI.executeJavaScript('''
            const input = document.getElementById('productExpiry');
            const tomorrow = new Date();
            tomorrow.setDate(tomorrow.getDate() + 1);
            input.value = arguments[0] || [tomorrow.getFullYear(),
                String(tomorrow.getMonth() + 1).padStart(2, '0'),
                String(tomorrow.getDate()).padStart(2, '0')].join('-');
            input.dispatchEvent(new Event('input', {bubbles: true}));
            input.dispatchEvent(new Event('change', {bubbles: true}));
        ''', [isoDate])
    }

    static void mockRecipeSearch(List recipes) {
        WebUI.executeJavaScript('''
            const recipes = JSON.parse(arguments[0]);
            const originalFetch = window.fetch.bind(window);
            window.fetch = function(input, options) {
                const url = new URL(typeof input === 'string' ? input : input.url, location.href);
                if (url.origin === location.origin && url.pathname === '/api/config') {
                    return Promise.resolve({ok: true, json: async () => ({spoonacularKey: 'katalon-test-key'})});
                }
                if (url.hostname === 'api.spoonacular.com' && url.pathname === '/recipes/findByIngredients') {
                    return Promise.resolve({ok: true, json: async () => recipes});
                }
                return originalFetch(input, options);
            };
        ''', [JsonOutput.toJson(recipes)])
    }
}
