package smartpantry.steps

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import io.cucumber.java.After
import io.cucumber.java.Before
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

class WindowSwitchingMenuSteps {
    private static final String BASE_URL = 'http://localhost:8000/'
    private static final String TOGGLE = '[data-testid="navigation-toggle"]'
    private static final String MENU = '[data-testid="navigation-menu"]'
    // Existing page markers also prove that navigation rendered the requested screen.
    private static final Map<String, String> PAGES = [
        'index.html': '[data-testid="households-screen"]',
        'pantry.html': '[data-testid="pantry-screen"]',
        'scan.html': '#scanner-title',
        'recipes.html': '#recipes-screen',
        'saved-recipes.html': '#saved-title',
        'shopping-list.html': '#shopping-list-container'
    ]
    private Map originalData

    private TestObject byCss(String selector) {
        TestObject object = new TestObject(selector)
        object.addProperty('css', ConditionType.EQUALS, selector)
        return object
    }

    private void visible(String selector) {
        WebUI.verifyEqual(WebUI.waitForElementVisible(byCss(selector), 10), true)
    }

    private Map storageSnapshot() {
        return (Map) WebUI.executeJavaScript('return Object.fromEntries(Object.entries(localStorage));', null)
    }

    @Before('@window-switching-menu')
    void openWindowSwitchingMenuBrowser() {
        WebUI.openBrowser('')
        WebUI.setViewPortSize(1280, 900)
        WebUI.navigateToUrl(BASE_URL)
        // Reset only the dedicated local test origin, never another browser origin.
        WebUI.executeJavaScript('localStorage.clear();', null)
    }

    // Run before the legacy unscoped teardown in ManualGroceryManagementSteps.
    @After(value = '@window-switching-menu', order = 100)
    void closeWindowSwitchingMenuBrowser() {
        WebUI.closeBrowser()
    }

    @Given('US-25 has a saved active household and shared device data')
    void seedWindowSwitchingData() {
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
            localStorage.setItem('us25.unrelated', 'preserve me');
        ''', null)
        originalData = storageSnapshot()
    }

    @Given('I am on the US-25 page {string}')
    void visitPage(String page) {
        assert PAGES.containsKey(page) : 'Unknown US-25 page: ' + page
        WebUI.navigateToUrl(BASE_URL + page)
        verifyPage(page)
    }

    @Given('the US-25 browser viewport is {int} by {int}')
    void resizeViewport(int width, int height) {
        WebUI.setViewPortSize(width, height)
        WebUI.verifyEqual(WebUI.executeJavaScript('return window.innerWidth;', null), width)
    }

    @When('I open the US-25 menu')
    void openMenu() {
        visible(TOGGLE)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'false', 10)
        WebUI.verifyEqual(WebUI.waitForElementClickable(byCss(TOGGLE), 10), true)
        WebUI.click(byCss(TOGGLE))
        visible(MENU)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'true', 10)
    }

    @When('I close the US-25 menu with its toggle')
    void closeMenu() {
        visible(MENU)
        WebUI.click(byCss(TOGGLE))
    }

    @When('I choose the US-25 menu window {string}')
    void chooseWindow(String page) {
        assert PAGES.containsKey(page) : 'Unknown US-25 destination: ' + page
        visible(MENU)
        // Compare resolved local URLs so ./page.html and /page.html both work.
        List links = (List) WebUI.executeJavaScript('''
            const target = new URL(arguments[1], arguments[2]).href;
            return Array.from(document.querySelectorAll(arguments[0] + ' a[href]'))
                .filter(link => link.href === target);
        ''', [MENU, page, BASE_URL])
        WebUI.verifyEqual(links.size(), 1)
        // Use a browser click, never a JS redirect, to exercise actual navigation.
        TestObject link = WebUI.convertWebElementToTestObject(links[0])
        WebUI.verifyEqual(WebUI.waitForElementClickable(link, 10), true)
        WebUI.click(link)
        verifyPage(page)
        WebUI.verifyEqual(DriverFactory.getWebDriver().getWindowHandles().size(), 1)
    }

    @When('I reload the US-25 page')
    void reloadPage() {
        WebUI.refresh()
    }

    @Then('the US-25 page {string} is displayed')
    void verifyPage(String page) {
        assert PAGES.containsKey(page) : 'Unknown US-25 page: ' + page
        WebUI.verifyEqual(WebUI.getUrl(), BASE_URL + page)
        visible(PAGES[page])
    }

    @Then('the US-25 menu is closed')
    void verifyMenuClosed() {
        visible(TOGGLE)
        // A missing menu must fail, rather than count as successfully hidden.
        WebUI.verifyEqual(WebUI.waitForElementPresent(byCss(MENU), 10), true)
        WebUI.verifyEqual(WebUI.waitForElementNotVisible(byCss(MENU), 10), true)
        WebUI.verifyElementAttributeValue(byCss(TOGGLE), 'aria-expanded', 'false', 10)
    }

    @Then('the US-25 menu lists all app windows')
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
        ''', [MENU, PAGES.keySet().toList(), BASE_URL]), true)
    }

    @Then('every US-25 menu link fits within the phone width')
    void verifyPhoneWidth() {
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const width = document.documentElement.clientWidth;
            return window.innerWidth === 360 &&
                Array.from(document.querySelectorAll(arguments[0] + ' a[href]')).every(link => {
                    const rect = link.getBoundingClientRect();
                    return rect.width > 0 && rect.left >= 0 && rect.right <= width + 1;
                });
        ''', [MENU]), true)
    }

    @Then('the US-25 saved device data is unchanged')
    void verifyDataUnchanged() {
        WebUI.verifyEqual(storageSnapshot(), originalData)
    }
}
