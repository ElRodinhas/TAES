package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType

import com.kms.katalon.core.webui.driver.DriverFactory

import groovy.json.JsonOutput
import java.time.Duration
import org.openqa.selenium.By
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

class BuiltInCountdownTimersSteps {
    private static final String SAVED_RECIPES_URL = 'http://localhost:8000/saved-recipes.html'
    private static final String STORAGE_KEY = 'smartPantry.generatedRecipes.v1'

    private TestObject byId(String id) {
        TestObject to = new TestObject(id)
        to.addProperty('id', ConditionType.EQUALS, id)
        return to
    }

    private TestObject byCss(String selector) {
        TestObject to = new TestObject(selector)
        to.addProperty('css', ConditionType.EQUALS, selector)
        return to
    }

    @Before('@countdown-timers')
    void openBrowser() {
        WebUI.openBrowser('')
        WebUI.navigateToUrl(SAVED_RECIPES_URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
        WebUI.refresh()
        WebUI.waitForPageLoad(5)
    }

    @After('@countdown-timers')
    void closeBrowser() {
        try {
            WebUI.closeBrowser()
        } catch (Exception ignored) {
        }
    }

    @Given('a saved recipe {string} has a step {string}')
    void seedRecipeWithStep(String title, String stepText) {
        Map recipe = [
            title      : title,
            servings   : 2,
            prepMinutes: 5,
            cookMinutes: 5,
            totalMinutes: 10,
            ingredients: [[name: 'Água', quantity: 500, unit: 'ml', sourceIndex: 0]],
            steps      : [stepText]
        ]
        WebUI.executeJavaScript(
            'window.localStorage.setItem(arguments[0], arguments[1]);',
            [STORAGE_KEY, JsonOutput.toJson([recipe])]
        )
        WebUI.refresh()
        WebUI.waitForElementVisible(byId('saved-recipes'), 5)
    }

    @When('the user opens the recipe details for {string}')
    void openRecipeDetails(String title) {
        WebUI.executeJavaScript(
            "Array.from(document.querySelectorAll('[data-testid=\"saved-recipe\"]')).find(el => el.querySelector('h2')?.textContent.trim() === arguments[0])?.querySelector('summary')?.click();",
            [title]
        )
        WebUI.waitForElementVisible(byCss('details[open]'), 3)
    }

    @When('the user starts the step timer')
    void startTimer() {
        TestObject btn = byCss("details[open] [data-testid='btn-timer-start']")
        WebUI.waitForElementClickable(btn, 3)
        WebUI.click(btn)
    }

    @When('the user pauses the step timer')
    void pauseTimer() {
        TestObject btn = byCss("details[open] [data-testid='btn-timer-pause']")
        WebUI.waitForElementClickable(btn, 3)
        WebUI.click(btn)
    }

    @When('the user resets the step timer')
    void resetTimer() {
        TestObject btn = byCss("details[open] [data-testid='btn-timer-reset']")
        WebUI.waitForElementClickable(btn, 3)
        WebUI.click(btn)
    }

    @When('the step timer ticks down from {string}')
    void waitForTimerTick(String initialTime) {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(5))
        wait.until(ExpectedConditions.not(ExpectedConditions.textToBe(
            By.cssSelector("details[open] [data-testid='step-timer-display']"), initialTime
        )))
    }

    @When('the step timer counts down to {string}')
    void waitForTimerTarget(String targetTime) {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(6))
        wait.until(ExpectedConditions.textToBe(
            By.cssSelector("details[open] [data-testid='step-timer-display']"), targetTime
        ))
    }

    @Then('the step timer should initially show {string}')
    @Then('the step timer should show {string}')
    void verifyTimerDisplay(String expectedTime) {
        TestObject display = byCss("details[open] [data-testid='step-timer-display']")
        WebUI.waitForElementVisible(display, 3)
        String actual = WebUI.getText(display).trim()
        assert actual == expectedTime : "Expected '${expectedTime}', got '${actual}'"
    }

    @Then('the step timer should show less than {string}')
    void verifyTimerDecremented(String initialTime) {
        TestObject display = byCss("details[open] [data-testid='step-timer-display']")
        WebUI.waitForElementVisible(display, 3)
        String actual = WebUI.getText(display).trim()
        assert actual != initialTime && actual < initialTime : "Expected timer < '${initialTime}', got '${actual}'"
    }

    @Then('a visual timer finished alert should be displayed')
    void verifyTimerFinishedAlert() {
        TestObject alert = byCss("details[open] [data-testid='step-timer-alert']")
        WebUI.waitForElementVisible(alert, 3)
        assert WebUI.getText(alert).trim().length() > 0
    }
}