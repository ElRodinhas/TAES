package smartpantry.steps

import com.kms.katalon.core.model.FailureHandling
import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import internal.GlobalVariable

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
