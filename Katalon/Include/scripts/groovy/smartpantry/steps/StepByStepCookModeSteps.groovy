package smartpantry.steps

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import groovy.json.JsonOutput
import io.cucumber.datatable.DataTable
import io.cucumber.java.After
import io.cucumber.java.Before
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

class StepByStepCookModeSteps {
    private static final String URL = 'http://localhost:8000/saved-recipes.html'
    private static final String MODE = '[data-testid="cook-mode"]'
    private List<String> instructions

    // Future UI contract: start-cook-mode opens cook-mode; cook-step contains a
    // cook-step-text and data-step-index (1-based). cook-step-position exposes
    // data-step-index and data-step-count. Navigation uses cook-previous/cook-next.
    // Each highlighted ingredient is a visible cook-step-ingredient with children
    // cook-ingredient-name, cook-ingredient-quantity and cook-ingredient-unit.
    // These are test expectations only; no application UI is added in this phase.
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
        // Only this dedicated test origin is reset; no external API is needed.
        WebUI.executeJavaScript('localStorage.clear();', null)
    }

    // Close before the existing unscoped timer teardown (which catches closure).
    @After(value = '@step-by-step-cook-mode', order = 100)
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
        Map recipe = [title: 'US-16 Arroz de Tomate', servings: 2,
            prepMinutes: 5, cookMinutes: 15, totalMinutes: 20,
            ingredients: singleStep ? [
                [name: 'Tomate', quantity: 300, unit: 'g', sourceIndex: 0]
            ] : [
                [name: 'Tomate', quantity: 300, unit: 'g', sourceIndex: 0],
                [name: 'Azeite', quantity: 10, unit: 'ml', sourceIndex: 1],
                [name: 'Arroz', quantity: 150, unit: 'g', sourceIndex: 2],
                [name: 'Água', quantity: 300, unit: 'ml', sourceIndex: 3]
            ], steps: instructions]
        Map household = [version: 1, activeHouseholdId: 'us16-home', households: [
            [id: 'us16-home', name: 'US-16 Household', servings: 2,
                lifestyle: 'omnivore', allergies: [], excludedIngredients: []]
        ]]
        WebUI.executeJavaScript('''
            localStorage.setItem('smartPantry.households.v1', arguments[0]);
            localStorage.setItem('smartPantry.generatedRecipes.v1', arguments[1]);
        ''', [JsonOutput.toJson(household), JsonOutput.toJson([recipe])])
        WebUI.refresh()
        visible('[data-testid="saved-recipe"]')
    }

    @Given('US-16 uses a saved sample recipe containing four steps')
    void seedFourSteps() { seedRecipe(false) }

    @Given('US-16 uses a saved sample recipe containing one step')
    void seedOneStep() { seedRecipe(true) }

    @Given('the US-16 viewport is phone sized')
    void resizePhone() {
        WebUI.setViewPortSize(360, 800)
    }

    @When('the user starts US-16 cook mode')
    void startCookMode() {
        click('[data-testid="saved-recipe-summary"]')
        click('[data-testid="saved-recipe"][open] [data-testid="start-cook-mode"]')
        visible(MODE)
    }

    @When('the user selects the US-16 {word} control')
    void navigateStep(String direction) {
        assert direction in ['previous', 'next']
        click(MODE + ' [data-testid="cook-' + direction + '"]')
    }

    @Then('US-16 shows only step {int} of {int}')
    void verifyActiveStep(int step, int count) {
        WebUI.verifyEqual(count, instructions.size())
        String position = MODE + ' [data-testid="cook-step-position"]'
        visible(position)
        WebUI.verifyElementAttributeValue(css(position), 'data-step-index', step.toString(), 10)
        WebUI.verifyElementAttributeValue(css(position), 'data-step-count', count.toString(), 10)
        // Check real visibility rather than accepting an active class on hidden UI.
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

    @Then('the US-16 {word} control is {word}')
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

    @Then('US-16 highlights exactly these ingredients and measurements:')
    void verifyIngredients(DataTable table) {
        List expected = table.asMaps(String, String).collect { row ->
            [name: row.name, quantity: row.quantity, unit: row.unit]
        }
        List actual = highlightedIngredients()
        WebUI.verifyEqual(actual.size(), expected.size())
        // Exact set excludes stale/irrelevant ingredients, duplicated rows and
        // whole-recipe quantities when the current step uses only part of one.
        expected.each { row -> WebUI.verifyEqual(actual.count(row), 1) }
        // A test ID alone does not prove a visual highlight. Accept background
        // emphasis or a heavier font on the row/content compared with its panel.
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

    @Then('US-16 has no highlighted ingredients')
    void verifyNoIngredients() {
        WebUI.verifyEqual(highlightedIngredients().size(), 0)
    }

    @Then('the US-16 instruction and navigation fit within the phone width')
    void verifyPhoneLayout() {
        WebUI.verifyEqual(WebUI.executeJavaScript('''
            const width = document.documentElement.clientWidth;
            const selectors = ['cook-mode', 'cook-step-text', 'cook-previous', 'cook-next'];
            return window.innerWidth === 360 && document.documentElement.scrollWidth <= width + 1 &&
                selectors.every(id => {
                    const el = document.querySelector('[data-testid="' + id + '"]');
                    if (!el) return false;
                    const rect = el.getBoundingClientRect();
                    return rect.width > 0 && rect.left >= 0 && rect.right <= width + 1;
                });
        ''', null), true)
    }
}
