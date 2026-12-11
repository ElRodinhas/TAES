package smartpantry.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.driver.DriverFactory

import static smartpantry.steps.BrowserTestSupport.appUrl
import static smartpantry.steps.BrowserTestSupport.byCss
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilClickable
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class WindowSwitchingMenuSteps {
    private static final String TOGGLE = '[data-testid="navigation-toggle"]'
    private static final String MENU = '[data-testid="navigation-menu"]'
    private static final Map<String, String> PAGES = [
        'index.html'        : '[data-testid="households-screen"]',
        'pantry.html'       : '[data-testid="pantry-screen"]',
        'scan.html'         : '#scanner-title',
        'recipes.html'      : '#recipes-screen',
        'saved-recipes.html': '#saved-title',
        'shopping-list.html': '#shopping-list-container'
    ]
    private Map originalData

    private void visible(String selector) {
        waitUntilVisible(byCss(selector), 10)
    }

    private Map storageSnapshot() {
        return (Map) WebUI.executeJavaScript('return Object.fromEntries(Object.entries(localStorage));', null)
    }

    @Given('the app has a saved active household and shared device data')
    void seedWindowSwitchingData() {
        navigateTo()
        WebUI.executeJavaScript('''
            localStorage.setItem('smartPantry.households.v1', JSON.stringify({
                version: 1, activeHouseholdId: 'navigation-family', households: [{
                    id: 'navigation-family', name: 'Navigation family', servings: 3,
                    lifestyle: 'vegetarian', allergies: ['Peanuts'], excludedIngredients: ['mushrooms']
                }]
            }));
            localStorage.setItem('smartPantry_inventory', JSON.stringify([
                {id: 'navigation-rice', name: 'Rice', quantity: 2, category: 'Mercearia',
                    expiry: '2099-12-31', barcode: null}
            ]));
            localStorage.setItem('smartPantry.shoppingList', JSON.stringify([
                {name: 'Tomato', quantity: 3, unit: 'un', checked: false}
            ]));
            localStorage.setItem('smartPantry.generatedRecipes.v1', JSON.stringify([{
                title: 'Navigation rice', servings: 3, prepMinutes: 5, cookMinutes: 10,
                totalMinutes: 15, ingredients: [
                    {name: 'Rice', quantity: 1, unit: 'cup', sourceIndex: 0}
                ], steps: ['Cook the rice.']
            }]));
            localStorage.setItem('navigation.unrelated', 'preserve me');
        ''', null)
        originalData = storageSnapshot()
    }

    @Given('I am on the app page {string}')
    void visitPage(String page) {
        assert PAGES.containsKey(page) : 'Unknown app page: ' + page
        navigateTo(page)
        verifyPage(page)
    }

    @When('I open the window switching menu')
    void openMenu() {
        visible(TOGGLE)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'false', 10)
        waitUntilClickable(byCss(TOGGLE), 10)
        WebUI.click(byCss(TOGGLE))
        visible(MENU)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'true', 10)
    }

    @When('I close the window switching menu with its toggle')
    void closeMenu() {
        visible(MENU)
        WebUI.click(byCss(TOGGLE))
    }

    @When('I choose the window {string} from the menu')
    void chooseWindow(String page) {
        assert PAGES.containsKey(page) : 'Unknown app destination: ' + page
        visible(MENU)
        List links = (List) WebUI.executeJavaScript('''
            const target = new URL(arguments[1], arguments[2]).href;
            return Array.from(document.querySelectorAll(arguments[0] + ' a[href]'))
                .filter(link => link.href === target);
        ''', [MENU, page, appUrl()])
        WebUI.verifyEqual(links.size(), 1)
        TestObject link = WebUI.convertWebElementToTestObject(links[0])
        waitUntilClickable(link, 10)
        WebUI.click(link)
        verifyPage(page)
        WebUI.verifyEqual(DriverFactory.getWebDriver().getWindowHandles().size(), 1)
    }

    @When('I reload the current app page')
    void reloadPage() {
        WebUI.refresh()
    }

    @Then('the app page {string} is displayed')
    void verifyPage(String page) {
        assert PAGES.containsKey(page) : 'Unknown app page: ' + page
        WebUI.verifyEqual(WebUI.getUrl(), appUrl(page))
        visible(PAGES[page])
    }

    @Then('the window switching menu is closed')
    void verifyMenuClosed() {
        visible(TOGGLE)
        WebUI.verifyEqual(WebUI.waitForElementPresent(byCss(MENU), 10), true)
        WebUI.verifyEqual(WebUI.waitForElementNotVisible(byCss(MENU), 10), true)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'false', 10)
    }

    @Then('the window switching menu lists all app windows')
    void verifyAllWindows() {
        visible(MENU)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'true', 10)
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const links = Array.from(document.querySelectorAll(arguments[0] + ' a[href]'));
            const expected = arguments[1].map(page => new URL(page, arguments[2]).href);
            return expected.every(url => {
                const matches = links.filter(link => link.href === url);
                if (matches.length !== 1) return false;
                const link = matches[0];
                const style = getComputedStyle(link);
                return link.getClientRects().length > 0 && style.visibility === 'visible' &&
                    style.display !== 'none' && (link.textContent.trim() || link.getAttribute('aria-label')) &&
                    link.getAttribute('aria-disabled') !== 'true';
            });
        ''', [MENU, PAGES.keySet().toList(), appUrl()]), true)
    }

    @Then('the saved device data is unchanged')
    void verifyDataUnchanged() {
        WebUI.verifyEqual(storageSnapshot(), originalData)
    }
}
