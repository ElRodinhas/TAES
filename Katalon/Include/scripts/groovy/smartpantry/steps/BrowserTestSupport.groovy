package smartpantry.steps

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.webui.driver.DriverFactory
import groovy.json.JsonOutput
import org.openqa.selenium.HasCapabilities
import org.openqa.selenium.chromium.HasCdp
import org.openqa.selenium.remote.Augmenter
import org.openqa.selenium.support.ui.WebDriverWait
import java.time.Duration
import java.util.function.Supplier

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
        // Unwrap Katalon's driver and expose CDP on remote Chromium sessions.
        def viewportDriver = DriverFactory.getUnwrappedWebDriver()
        if (width < 600 && !(viewportDriver instanceof HasCdp) && viewportDriver instanceof HasCapabilities &&
                viewportDriver.getCapabilities().getBrowserName() in ['chrome', 'MicrosoftEdge']) {
            viewportDriver = new Augmenter().augment(viewportDriver)
        }
        if (width < 600 && viewportDriver instanceof HasCdp) {
            viewportDriver.executeCdpCommand('Emulation.setDeviceMetricsOverride', [
                width: width, height: height, deviceScaleFactor: 1, mobile: true
            ])
        } else {
            WebUI.setViewPortSize(width, height)
        }
        List actual = []
        new WebDriverWait(driver, Duration.ofSeconds(10)).withMessage(
            { "Expected CSS viewport ${width}x${height}, measured ${actual.join('x')}" } as Supplier<String>
        ).until {
            actual = (List) WebUI.executeJavaScript('return [window.innerWidth, window.innerHeight];', null)
            actual == [width, height]
        }
    }
}
