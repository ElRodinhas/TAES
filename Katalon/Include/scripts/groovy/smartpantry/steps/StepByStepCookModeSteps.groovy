package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.testobject.ConditionType

import groovy.json.JsonOutput
import io.cucumber.datatable.DataTable

class StepByStepCookModeSteps {
    private static final String URL = 'http://localhost:8000/saved-recipes.html'
    private static final String MODE = '[data-testid="cook-mode"]'
    private List<String> instructions

    private TestObject css(String selector) {
        TestObject object = new TestObject(selector)
        object.addProperty('css', ConditionType.EQUALS, selector)
        return object
    }

    private void visible(String selector) {
        WebUI.verifyEqual(WebUI.waitForElementVisible(css(selector), 10), true)
    }

    private void click(String selector) {
        visible(selector)
        WebUI.verifyEqual(WebUI.waitForElementClickable(css(selector), 10), true)
        WebUI.click(css(selector))
    }

    @Before('@step-by-step-cook-mode')
    void openCookModeBrowser() {
        WebUI.openBrowser('')
        WebUI.setViewPortSize(1280, 900)
        WebUI.navigateToUrl(URL)
        WebUI.executeJavaScript('localStorage.clear();', null)
    }

    @After('@step-by-step-cook-mode')
    void closeCookModeBrowser() {
        WebUI.closeBrowser()
    }

    private void seedRecipe(boolean singleStep) {
        instructions = singleStep ? ['Cortar 300 g de Tomate.'] : [
            'Refogar 200 g de Tomate em 10 ml de Azeite.',
            'Juntar 150 g de Arroz e 300 ml de Água.',
            'Adicionar os restantes 100 g de Tomate.',
            'Deixar repousar antes de servir.'
        ]
        Map recipe = [title: 'Arroz de Tomate', servings: 2,
            prepMinutes: 5, cookMinutes: 15, totalMinutes: 20,
            ingredients: singleStep ? [
                [name: 'Tomate', quantity: 300, unit: 'g', sourceIndex: 0]
            ] : [
                [name: 'Tomate', quantity: 300, unit: 'g', sourceIndex: 0],
                [name: 'Azeite', quantity: 10, unit: 'ml', sourceIndex: 1],
                [name: 'Arroz', quantity: 150, unit: 'g', sourceIndex: 2],
                [name: 'Água', quantity: 300, unit: 'ml', sourceIndex: 3]
            ], steps: instructions]
        Map household = [version: 1, activeHouseholdId: 'cook-home', households: [
            [id: 'cook-home', name: 'Cook Mode Household', servings: 2,
                lifestyle: 'omnivore', allergies: [], excludedIngredients: []]
        ]]
        WebUI.executeJavaScript('''
            localStorage.setItem('smartPantry.households.v1', arguments[0]);
            localStorage.setItem('smartPantry.generatedRecipes.v1', arguments[1]);
        ''', [JsonOutput.toJson(household), JsonOutput.toJson([recipe])])
        WebUI.refresh()
        visible('[data-testid="saved-recipe"]')
    }

    @Given('cook mode uses a saved sample recipe containing four steps')
    void seedFourSteps() { seedRecipe(false) }

    @Given('cook mode uses a saved sample recipe containing one step')
    void seedOneStep() { seedRecipe(true) }

    @Given('the cook mode viewport is phone sized')
    void resizePhone() {
        BrowserTestSupport.setViewport(360, 800)
    }

    @When('the user starts cook mode')
    void startCookMode() {
        click('[data-testid="saved-recipe-summary"]')
        click('[data-testid="saved-recipe"][open] [data-testid="start-cook-mode"]')
        visible(MODE)
    }

    @When('the user selects the cook mode {word} control')
    void navigateStep(String direction) {
        assert direction in ['previous', 'next']
        click(MODE + ' [data-testid="cook-' + direction + '"]')
    }

    @Then('cook mode shows only step {int} of {int}')
    void verifyActiveStep(int step, int count) {
        WebUI.verifyEqual(count, instructions.size())
        String position = MODE + ' [data-testid="cook-step-position"]'
        visible(position)
        WebUI.verifyElementAttributeValue(css(position), 'data-step-index', step.toString(), 10)
        WebUI.verifyElementAttributeValue(css(position), 'data-step-count', count.toString(), 10)
        List active = (List) WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll(arguments[0] + ' [data-testid="cook-step"]'))
                .filter(el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible')
                .map(el => ({index: el.getAttribute('data-step-index'),
                    text: el.querySelector('[data-testid="cook-step-text"]')?.innerText.trim()}));
        ''', [MODE])
        WebUI.verifyEqual(active.size(), 1)
        WebUI.verifyEqual(active[0].index, step.toString())
        WebUI.verifyEqual(active[0].text, instructions[step - 1])
    }

    @Then('the cook mode {word} control is {word}')
    void verifyNavigation(String direction, String state) {
        assert direction in ['previous', 'next']
        assert state in ['enabled', 'disabled']
        String selector = MODE + ' [data-testid="cook-' + direction + '"]'
        visible(selector)
        if (state == 'disabled') {
            WebUI.verifyElementNotClickable(css(selector))
        } else {
            WebUI.verifyEqual(WebUI.waitForElementClickable(css(selector), 10), true)
        }
    }

    @Then('cook mode highlights exactly these ingredients and measurements:')
    void verifyIngredients(DataTable table) {
        List expected = table.asMaps(String, String).collect { row ->
            [name: row.name, quantity: row.quantity, unit: row.unit]
        }
        List actual = highlightedIngredients()
        WebUI.verifyEqual(actual.size(), expected.size())
        expected.each { row -> WebUI.verifyEqual(actual.count(row), 1) }
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const rows = Array.from(document.querySelectorAll(arguments[0] + ' [data-testid="cook-step-ingredient"]'))
                .filter(el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible');
            return rows.length > 0 && rows.every(row => {
                const base = getComputedStyle(row.parentElement);
                return [row, ...row.querySelectorAll('*')].some(el => {
                    const style = getComputedStyle(el);
                    const background = style.backgroundColor;
                    return (background !== 'transparent' && background !== 'rgba(0, 0, 0, 0)' &&
                        background !== base.backgroundColor) ||
                        Number(style.fontWeight) > Number(base.fontWeight);
                });
            });
        ''', [MODE]), true)
    }

    private List highlightedIngredients() {
        visible(MODE)
        return (List) WebUI.executeJavaScript('''
            return Array.from(document.querySelectorAll(arguments[0] + ' [data-testid="cook-step-ingredient"]'))
                .filter(el => el.getClientRects().length && getComputedStyle(el).visibility === 'visible')
                .map(el => {
                    const text = id => el.querySelector('[data-testid="' + id + '"]')?.innerText.trim();
                    return {name: text('cook-ingredient-name'),
                        quantity: text('cook-ingredient-quantity'), unit: text('cook-ingredient-unit')};
                });
        ''', [MODE])
    }

    @Then('cook mode has no highlighted ingredients')
    void verifyNoIngredients() {
        WebUI.verifyEqual(highlightedIngredients().size(), 0)
    }

    @Then('the cook mode instruction and navigation fit within the phone width')
    void verifyPhoneLayout() {
        Map layout = (Map) WebUI.executeJavaScript('''
            const width = document.documentElement.clientWidth;
            const mode = document.querySelector(arguments[0]);
            const elements = {
                'cook-mode': mode,
                'cook-step-text': mode?.querySelector('[data-testid="cook-step"]:not([hidden]) [data-testid="cook-step-text"]'),
                'cook-previous': mode?.querySelector('[data-testid="cook-previous"]'),
                'cook-next': mode?.querySelector('[data-testid="cook-next"]')
            };
            return {viewport: window.innerWidth, width, scrollWidth: document.documentElement.scrollWidth,
                elements: Object.entries(elements).map(([id, el]) => {
                    if (!el) return {id, missing: true};
                    const rect = el.getBoundingClientRect();
                    return {id, width: rect.width, left: rect.left, right: rect.right};
                })};
        ''', [MODE])
        assert layout.viewport == 360 : "Expected 360px viewport, got ${layout.viewport}px"
        assert layout.scrollWidth <= layout.width + 1 : "Page overflows: ${layout}"
        layout.elements.each { el ->
            assert !el.missing : "Missing cook mode element: ${el.id}"
            assert el.width > 0 && el.left >= 0 && el.right <= layout.width + 1 :
                "Cook mode element does not fit the ${layout.width}px screen: ${el}"
        }
    }
}
