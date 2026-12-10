package smartpantry.steps

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.webui.driver.DriverFactory
import groovy.json.JsonOutput
import org.openqa.selenium.chromium.ChromiumDriver
import org.openqa.selenium.support.ui.WebDriverWait
import java.time.Duration

/** Shared browser setup only; assertions still exercise the application handlers. */
class BrowserTestSupport {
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

    static void setViewport(int width, int height) {
        def driver = DriverFactory.getWebDriver()
        // Desktop Chrome can enforce a minimum window width larger than a phone.
        // Device metrics set the real CSS viewport without relaxing the assertions.
        if (width < 600 && driver instanceof ChromiumDriver) {
            driver.executeCdpCommand('Emulation.setDeviceMetricsOverride', [
                width: width, height: height, deviceScaleFactor: 1, mobile: true
            ])
        } else {
            WebUI.setViewPortSize(width, height)
        }
        new WebDriverWait(driver, Duration.ofSeconds(10)).withMessage(
            "Expected CSS viewport ${width}x${height}; check browser device emulation"
        ).until {
            WebUI.executeJavaScript('return window.innerWidth === arguments[0] && window.innerHeight === arguments[1];',
                [width, height]) == true
        }
    }
}
