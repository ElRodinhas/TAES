package smartpantry.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject

import com.kms.katalon.core.model.FailureHandling

import groovy.json.JsonOutput

import static smartpantry.steps.BrowserTestSupport.byCss
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilClickable
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class TrackRecipePreparationSteps {
    private static final String STORAGE_KEY = 'smartPantry.generatedRecipes.v1'

    @Given('a saved recipe {string} with {int} preparations exists')
    void seedSavedRecipe(String title, int cookedCount) {
        navigateTo('saved-recipes.html')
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
        waitUntilVisible(byCss('#saved-recipes'), 5)
    }

    @When('the user opens the saved recipe details for {string}')
    void openRecipeDetails(String title) {
        waitUntilVisible(byCss('details[data-testid="saved-recipe"]'), 5)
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
        openRecipeDetails(title)
    }

    @When('the user marks the recipe as prepared')
    void markRecipeAsPrepared() {
        TestObject btn = byCss('details[open] button[data-testid="btn-mark-prepared"]')
        waitUntilClickable(btn, 3)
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
        waitUntilVisible(counter, 3)
        String actualText = WebUI.getText(counter).trim()
        assert actualText == expectedText : "Expected '${expectedText}', but got '${actualText}'"
    }
}