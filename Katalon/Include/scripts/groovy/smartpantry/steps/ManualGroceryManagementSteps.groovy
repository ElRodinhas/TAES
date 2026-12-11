package smartpantry.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject

import com.kms.katalon.core.model.FailureHandling

import groovy.json.JsonOutput

import static smartpantry.steps.BrowserTestSupport.byCss
import static smartpantry.steps.BrowserTestSupport.byId
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilClickable
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class ManualGroceryManagementSteps {

    @Given('the user is on the shopping list page')
    def userIsOnShoppingListPage() {
        navigateTo('shopping-list.html')
        WebUI.maximizeWindow()
        waitUntilVisible(byId('shopping-list-container'), 10)
    }

    @Given('the shopping list is empty')
    def shoppingListIsEmpty() {
        WebUI.executeJavaScript("localStorage.setItem('smartPantry.shoppingList', JSON.stringify([]));", null)
        WebUI.refresh()
        waitUntilVisible(byId('shopping-list-container'), 10)
    }

    @When('the user adds an item with name {string} and quantity {int}')
    def userAddsItem(String name, int quantity) {
        WebUI.setText(byId('input-item-name'), name)
        WebUI.setText(byId('input-item-qty'), quantity.toString())
        WebUI.click(byId('btn-add-item'))
        waitUntilVisible(byCss('#shopping-list-container li'), 5)
    }

    @Then('the item {string} should appear in the list with quantity {int}')
    @Then('the item {string} should appear with quantity {int}')
    def itemShouldAppearInList(String name, int quantity) {
        waitUntilVisible(byCss('#shopping-list-container li'), 5)
        Boolean found = WebUI.executeJavaScript('''
            const items = Array.from(document.querySelectorAll('#shopping-list-container li'));
            return items.some(li => li.textContent.includes(arguments[0]) && li.textContent.includes(String(arguments[1])));
        ''', [name, quantity]) as Boolean
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Given('the shopping list has an item {string} with quantity {int}')
    def shoppingListHasItem(String name, int quantity) {
        String payload = JsonOutput.toJson([[name: name, quantity: quantity, unit: 'un', checked: false]])
        WebUI.executeJavaScript("localStorage.setItem('smartPantry.shoppingList', arguments[0]);", [payload])
        WebUI.refresh()
        waitUntilVisible(byId('shopping-list-container'), 10)
    }

    @When('the user edits the item to name {string} and quantity {int}')
    def userEditsItem(String newName, int newQuantity) {
        TestObject editBtn = byCss('#shopping-list-container button.btn-edit')
        waitUntilClickable(editBtn, 5)
        WebUI.click(editBtn)

        TestObject nameInput = byCss("#shopping-list-container input[id*='edit-item-name']")
        waitUntilVisible(nameInput, 5)
        WebUI.setText(nameInput, newName)

        TestObject qtyInput = byCss("#shopping-list-container input[id*='edit-item-qty']")
        WebUI.setText(qtyInput, newQuantity.toString())

        TestObject saveBtn = byCss("#shopping-list-container button[id*='btn-save-edit']")
        waitUntilClickable(saveBtn, 5)
        WebUI.click(saveBtn)
        waitUntilVisible(byCss('#shopping-list-container li'), 5)
    }

    @When('the user removes the item {string}')
    def userRemovesItem(String name) {
        Boolean clicked = WebUI.executeJavaScript('''
            const item = Array.from(document.querySelectorAll('#shopping-list-container li'))
                .find(li => li.textContent.includes(arguments[0]));
            const btn = item ? item.querySelector('button.btn-delete') : null;
            if (!btn) return false;
            btn.click();
            return true;
        ''', [name]) as Boolean
        assert clicked : "Could not find delete button for item '${name}'"
    }

    @Then('the shopping list should be empty')
    def shoppingListShouldBeEmpty() {
        waitUntilVisible(byCss('#shopping-list-container li'), 5)
        String listText = WebUI.getText(byId('shopping-list-container'))
        WebUI.verifyEqual(listText.contains('A tua lista de compras está vazia'), true, FailureHandling.STOP_ON_FAILURE)
    }

    @When('the user marks the item {string} as purchased')
    def userMarksItemAsPurchased(String name) {
        Boolean clicked = WebUI.executeJavaScript('''
            const item = Array.from(document.querySelectorAll('#shopping-list-container li'))
                .find(li => li.textContent.includes(arguments[0]));
            const checkbox = item ? item.querySelector("input[type='checkbox']") : null;
            if (!checkbox) return false;
            checkbox.click();
            return true;
        ''', [name]) as Boolean
        assert clicked : "Could not find checkbox for item '${name}'"
    }

    @Then('the item {string} should be checked')
    def itemShouldBeChecked(String name) {
        Boolean isChecked = WebUI.executeJavaScript('''
            const item = Array.from(document.querySelectorAll('#shopping-list-container li'))
                .find(li => li.textContent.includes(arguments[0]));
            const checkbox = item ? item.querySelector("input[type='checkbox']") : null;
            return Boolean(checkbox && checkbox.checked);
        ''', [name]) as Boolean
        WebUI.verifyEqual(isChecked, true, FailureHandling.STOP_ON_FAILURE)
    }
}