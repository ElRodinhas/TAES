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

import com.kms.katalon.core.util.KeywordUtil
import com.kms.katalon.core.webui.driver.DriverFactory

import java.text.SimpleDateFormat
import java.time.Duration
import org.openqa.selenium.By
import org.openqa.selenium.JavascriptExecutor
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

class FindRecipesSteps {
    private static final String BASE_URL = 'http://localhost:8000/recipes.html'

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    private void mockRecipesFetch(JavascriptExecutor js) {
        String mockScript = """
            window.fetch = function() {
                return Promise.resolve({
                    ok: true,
                    json: function() {
                        return Promise.resolve({
                            results: [
                                {
                                    id: 1,
                                    title: 'Mock Recipe with Tomato',
                                    image: 'test.jpg',
                                    usedIngredients: [{ name: 'tomato' }],
                                    missedIngredients: [{ name: 'onion', amount: 1, unit: 'un' }]
                                }
                            ]
                        });
                    }
                });
            };
        """
        js.executeScript(mockScript)
    }

    @Before('@find-recipes')
    void openCleanBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(BASE_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.maximizeWindow()
    }

    @After('@find-recipes')
    void closeBrowser() {
        WebUI.closeBrowser()
    }

    @Given('the user is on the recipes page')
    def userIsOnRecipesPage() {
        WebUI.waitForElementVisible(byId('btn-fetch-recipes'), 10)
    }

    @Given('the user has products in the pantry')
    def userHasProductsInPantry() {
        JavascriptExecutor js = (JavascriptExecutor) DriverFactory.getWebDriver()
        String script = """
            localStorage.setItem('smartPantry_inventory', JSON.stringify([
                { name: 'tomato', quantity: 2, expiry: '2026-12-31' },
                { name: 'chicken', quantity: 1, expiry: '2026-12-31' }
            ]));
        """
        js.executeScript(script)
        mockRecipesFetch(js)
        WebUI.waitForElementVisible(byId('btn-fetch-recipes'), 10)
    }

    @Given('the user has an empty pantry')
    def userHasEmptyPantry() {
        JavascriptExecutor js = (JavascriptExecutor) DriverFactory.getWebDriver()
        js.executeScript('window.localStorage.clear();')
        WebUI.refresh()
        WebUI.waitForElementVisible(byId('btn-fetch-recipes'), 10)
    }

    @When('the user clicks the search recipes button')
    def userClicksSearchButton() {
        WebUI.click(byId('btn-fetch-recipes'))
    }

    @Then('the system should display recipe cards')
    def systemDisplaysRecipeCards() {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(15))
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id('loading-recipes')))

        String recipeCount = WebUI.getText(byId('recipe-count'))
        WebUI.verifyNotEqual(recipeCount, '0', FailureHandling.STOP_ON_FAILURE)
    }

    @Then('the recipe cards should show the progress bar')
    def recipeCardsShowProgressBar() {
        boolean isVisible = WebUI.waitForElementVisible(byId('overlap-value'), 5)
        if (!isVisible) {
            KeywordUtil.markFailed('Overlap percentage is not visible on recipe cards.')
        }
    }

    @Then('the recipe card should separate in-stock and missing ingredients')
    def recipeCardSeparatesIngredients() {
        String cardText = WebUI.executeJavaScript(
            "return document.querySelector('article.household-card')?.textContent || '';", null
        ) as String
        assert cardText.toLowerCase().contains('tomato') && cardText.toLowerCase().contains('onion') :
            'Expected recipe card to list both in-stock (tomato) and missing (onion) ingredients'
    }

    @Then('the system should display an empty state message')
    def systemDisplaysEmptyState() {
        WebUI.waitForElementVisible(byId('recipe-msg'), 10)
        String msg = WebUI.getText(byId('recipe-msg'))
        WebUI.verifyMatch(msg, '.*despensa está vazia.*', true)
    }

    @Given('the user has a product expiring soon in the pantry')
    def userHasExpiringProduct() {
        JavascriptExecutor js = (JavascriptExecutor) DriverFactory.getWebDriver()

        Calendar cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, 2)
        String formattedDate = new SimpleDateFormat('yyyy-MM-dd').format(cal.getTime())

        String script = """
            localStorage.setItem('smartPantry_inventory', JSON.stringify([
                { name: 'tomato', quantity: 2, expiry: '${formattedDate}' },
                { name: 'chicken', quantity: 1, expiry: '2026-12-31' }
            ]));
        """
        js.executeScript(script)
        mockRecipesFetch(js)
        WebUI.waitForElementVisible(byId('btn-fetch-recipes'), 10)
    }

    @Then('the first recipe card should show the expiry warning')
    def firstCardShowsExpiryWarning() {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(15))
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id('loading-recipes')))

        Boolean hasWarning = WebUI.executeJavaScript(
            "const firstCard = document.querySelector('article.household-card'); return firstCard ? firstCard.textContent.includes('Usa produto a expirar') : false;",
            null
        ) as Boolean
        assert hasWarning : 'Expected first recipe card to display the expiry warning'
    }
}