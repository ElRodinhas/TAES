package smartpantry.steps

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput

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
}
