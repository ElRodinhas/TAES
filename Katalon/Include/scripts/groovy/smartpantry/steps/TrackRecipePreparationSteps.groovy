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

import groovy.json.JsonOutput

class TrackRecipePreparationSteps {
    private static final String SAVED_RECIPES_URL = 'http://localhost:8000/saved-recipes.html'
    private static final String STORAGE_KEY = 'smartPantry.generatedRecipes.v1'

    private TestObject byCss(String selector) {
        TestObject to = new TestObject(selector)
        to.addProperty('css', ConditionType.EQUALS, selector)
        return to
    }

    @Before('@track-recipe-preparation')
    void openBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(SAVED_RECIPES_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@track-recipe-preparation')
    void closeBrowser() {
        try {
            WebUI.closeBrowser()
        } catch (Exception ignored) {
        }
    }

    @Given('a saved recipe {string} with {int} preparations exists')
    void seedSavedRecipe(String title, int cookedCount) {
        Map recipe = [
            title       : title,
            servings    : 2,
            prepMinutes : 10,
            cookMinutes : 20,
            totalMinutes: 30,
            ingredients : [
                [name: 'Tomate', quantity: 2, unit: 'un', sourceIndex: 0]
            ],
            steps       : ['Cozinhar tudo durante 20 minutos.']
        ]
        if (cookedCount > 0) {
            recipe.cookedCount = cookedCount
        }

        WebUI.executeJavaScript(
            'window.localStorage.setItem(arguments[0], arguments[1]);',
            [STORAGE_KEY, JsonOutput.toJson([recipe])]
        )
        WebUI.refresh()
        WebUI.waitForElementVisible(byCss('#saved-recipes'), 5)
    }

    @When('the user opens the saved recipe details for {string}')
    void openRecipeDetails(String title) {
        WebUI.waitForElementVisible(byCss('details[data-testid="saved-recipe"]'), 5)
        Boolean clicked = WebUI.executeJavaScript('''
            const targetTitle = arguments[0].trim();
            const cards = Array.from(document.querySelectorAll('details[data-testid="saved-recipe"]'));
            const card = cards.find(el => {
                const heading = el.querySelector('h2');
                return heading && heading.textContent.trim() === targetTitle;
            });
            const summary = card ? card.querySelector('summary') : null;
            if (!summary) return false;
            summary.click();
            return true;
        ''', [title]) as Boolean
        assert clicked : "Could not find saved recipe details summary for '${title}'"
    }

    @When('the user reloads the saved recipes page and opens {string}')
    void reloadAndOpenRecipeDetails(String title) {
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
        openRecipeDetails(title)
    }

    @When('the user marks the recipe as prepared')
    void markRecipeAsPrepared() {
        TestObject btn = byCss('details[open] button[data-testid="btn-mark-prepared"]')
        WebUI.waitForElementClickable(btn, 3)
        WebUI.click(btn)

        TestObject confirmBtn = byCss('details[open] [data-testid="btn-confirm-summary"]')
        if (WebUI.verifyElementPresent(confirmBtn, 1, FailureHandling.OPTIONAL)) {
            WebUI.click(confirmBtn)
            try {
                WebUI.acceptAlert()
            } catch (Exception ignored) {
            }
        }
    }

    @Then('the preparation counter should display {string}')
    void verifyPreparationCounter(String expectedText) {
        TestObject counter = byCss('details[open] [data-testid="recipe-prep-count"]')
        WebUI.waitForElementVisible(counter, 3)
        String actualText = WebUI.getText(counter).trim()
        assert actualText == expectedText : "Expected '${expectedText}', but got '${actualText}'"
    }
}