package smartpantry.steps

import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.testobject.TestObject

import com.kms.katalon.core.model.FailureHandling

import static smartpantry.steps.BrowserTestSupport.byId
import static smartpantry.steps.BrowserTestSupport.byTestId
import static smartpantry.steps.BrowserTestSupport.navigateTo
import static smartpantry.steps.BrowserTestSupport.waitUntilVisible

class ManageProfilesSteps {

    private String getHouseholdIdByName(String profileName) {
        String script = """
            const cards = Array.from(document.querySelectorAll('[data-testid="household-card"]'));
            const match = cards.find(c => c.querySelector('h3')?.textContent.trim() === arguments[0]);
            return match ? match.dataset.householdId : null;
        """
        return WebUI.executeJavaScript(script, Arrays.asList(profileName))
    }

    private boolean profileExistsExact(String profileName) {
        return getHouseholdIdByName(profileName) != null
    }

    private void ensureProfileExists(String profileName) {
        if (!profileExistsExact(profileName)) {
            WebUI.click(byId('add-household'))

            TestObject nameInput = byId('household-name')
            waitUntilVisible(nameInput, 3)
            WebUI.clearText(nameInput)
            WebUI.setText(nameInput, profileName)

            WebUI.setText(byId('serving-count'), '2')
            WebUI.click(byId('save-household'))
            waitUntilVisible(byId('household-list'), 5)
        }
    }

    @Given('the user is on the profiles settings page')
    def userOnProfilesPage() {
        navigateTo('index.html')
        if (WebUI.verifyElementVisible(byId('setup-screen'), FailureHandling.OPTIONAL)) {
            WebUI.setText(byId('household-name'), 'My household2')
            WebUI.setText(byId('serving-count'), '4')
            WebUI.click(byId('save-household'))
            waitUntilVisible(byId('households-screen'), 5)
        }
    }

    @When('the user clicks on the {string} button')
    def clickAddProfile(String btnText) {
        WebUI.click(byId('add-household'))
    }

    @When('fills the profile name with {string} and serving count with {string}')
    def fillProfileBasicInfo(String name, String servings) {
        TestObject nameInput = byId('household-name')
        TestObject servingsInput = byId('serving-count')

        waitUntilVisible(nameInput, 3)
        WebUI.clearText(nameInput)
        WebUI.setText(nameInput, name)

        WebUI.clearText(servingsInput)
        WebUI.setText(servingsInput, servings)
    }

    @When('selects the dietary preference {string}')
    def selectDiet(String diet) {
        WebUI.selectOptionByLabel(byId('dietary-lifestyle'), diet, false)
    }

    @When('saves the profile')
    def saveNewProfile() {
        WebUI.click(byId('save-household'))
    }

    @Then('the profile {string} should appear in the profiles list')
    def verifyProfileCreated(String profileName) {
        TestObject listContainer = byId('household-list')
        waitUntilVisible(listContainer, 5)
        assert profileExistsExact(profileName) : "Profile '${profileName}' did not appear in the list"
    }

    @Given('there is a profile named {string} in the list')
    def profileExists(String profileName) {
        ensureProfileExists(profileName)
    }

    @When('the user clicks to edit the profile {string}')
    def clickEditProfile(String profileName) {
        String id = getHouseholdIdByName(profileName)
        assert id != null : "Profile '${profileName}' not found"
        WebUI.click(byId("edit-household-${id}"))
    }

    @When('adds the allergy {string}')
    def addAllergy(String allergy) {
        String testId = 'allergy-' + allergy.toLowerCase().replaceAll('\\s+', '-')
        TestObject allergyCheckbox = byTestId(testId)

        waitUntilVisible(allergyCheckbox, 3)
        if (!WebUI.verifyElementChecked(allergyCheckbox, 1, FailureHandling.OPTIONAL)) {
            WebUI.click(allergyCheckbox)
        }
    }

    @When('saves the profile changes')
    def saveProfileChanges() {
        WebUI.click(byId('save-household'))
    }

    @Then('the profile {string} should display {string} in its allergies')
    def verifyAllergyDisplayed(String profileName, String allergy) {
        TestObject listContainer = byId('household-list')
        waitUntilVisible(listContainer, 5)
        String listText = WebUI.getText(listContainer)
        assert listText.contains(profileName) && listText.contains(allergy)
    }

    @Given('there is an inactive profile named {string}')
    def inactiveProfileExists(String profileName) {
        ensureProfileExists(profileName)
        String activeName = WebUI.getText(byId('active-title')).trim()
        assert activeName != profileName : "Profile '${profileName}' is active and cannot be deleted"
    }

    @When('the user clicks to delete the profile {string}')
    def clickDeleteInactiveProfile(String profileName) {
        String id = getHouseholdIdByName(profileName)
        assert id != null : "Profile '${profileName}' not found"
        WebUI.click(byId("delete-household-${id}"))
    }

    @When('confirms the profile deletion')
    def confirmDelete() {
        TestObject confirmBtn = byTestId('confirm-delete')
        waitUntilVisible(confirmBtn, 3)
        WebUI.click(confirmBtn)
    }

    @Then('the profile {string} should be removed from the list')
    def verifyProfileRemoved(String profileName) {
        assert !profileExistsExact(profileName) : "Profile '${profileName}' is still in the list"
    }

    @Given('there is an active profile named {string}')
    def activeProfileExists(String profileName) {
        assert WebUI.getText(byId('active-title')).contains(profileName)
    }

    @When('the user tries to delete the active profile {string}')
    def tryDeleteActiveProfile(String profileName) {
        String id = getHouseholdIdByName(profileName)
        TestObject deleteBtn = byId("delete-household-${id}")

        if (WebUI.verifyElementPresent(deleteBtn, 2, FailureHandling.OPTIONAL)) {
            WebUI.click(deleteBtn)
            TestObject confirmBtn = byTestId('confirm-delete')
            if (WebUI.verifyElementVisible(confirmBtn, FailureHandling.OPTIONAL)) {
                WebUI.click(confirmBtn)
            }
        }
    }

    @Then('the active profile {string} should remain in the list')
    def verifyActiveProfileRemains(String profileName) {
        String listText = WebUI.getText(byId('household-list'))
        assert listText.contains(profileName)
    }
}
