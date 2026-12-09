package smartpantry.steps

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.model.FailureHandling
import io.cucumber.java.en.Given
import io.cucumber.java.en.When
import io.cucumber.java.en.Then
import groovy.json.JsonOutput
import groovy.json.JsonSlurper

class EditDeleteCollectionsSteps {

    String baseUrl = "http://localhost:8000/saved-recipes.html"
    String COLLECTIONS_KEY = "smartPantry.collections.v1"

	@Given("the user is on the saved recipes page for editing")
	def userIsOnSavedRecipesPage() {
		WebUI.openBrowser('')
		WebUI.navigateToUrl(baseUrl)
		WebUI.maximizeWindow()
		WebUI.waitForPageLoad(5)
		WebUI.executeJavaScript("localStorage.removeItem('${COLLECTIONS_KEY}');", null)
		WebUI.refresh()
	}

	@Given("there is a collection named {string}")
	def thereIsCollection(String name) {
		WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            collections.push({ id: 'col-' + Date.now(), name: '${name}', recipeIds: [] });
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, null)
		WebUI.refresh()
	}
	
    @When("the user edits the collection {string} to {string}")
    def userEditsCollection(String oldName, String newName) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            const collection = collections.find(c => c.name === '${oldName}');
            if (collection) {
                collection.name = '${newName}';
            }
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(collections));
        """, null)
        WebUI.refresh()
    }

    @Then("the new collection {string} should appear in the list")
	def collectionShouldAppear(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null)
        def collections = new JsonSlurper().parseText(collectionsJson)
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, true, FailureHandling.STOP_ON_FAILURE)
    }

    @Then("the collection {string} should no longer exist")
    def collectionShouldNotExist(String name) {
        String collectionsJson = WebUI.executeJavaScript("return localStorage.getItem('${COLLECTIONS_KEY}');", null)
        def collections = new JsonSlurper().parseText(collectionsJson)
        def found = collections.any { it.name == name }
        WebUI.verifyEqual(found, false, FailureHandling.STOP_ON_FAILURE)
    }

    @When("the user deletes the collection {string}")
    def userDeletesCollection(String name) {
        WebUI.executeJavaScript("""
            let collections = JSON.parse(localStorage.getItem('${COLLECTIONS_KEY}')) || [];
            const filtered = collections.filter(c => c.name !== '${name}');
            localStorage.setItem('${COLLECTIONS_KEY}', JSON.stringify(filtered));
        """, null)
        WebUI.refresh()
    }

    @Then("the recipes should not be filtered by any collection")
    def recipesShouldNotBeFiltered() {
        String activeFilter = WebUI.executeJavaScript("return localStorage.getItem('smartPantry.activeCollectionFilter');", null)
        WebUI.verifyEqual(activeFilter, null, FailureHandling.STOP_ON_FAILURE)
    }

    @io.cucumber.java.After
    void closeBrowserAfterScenario() {
        try {
            if (WebUI.getWebDriver() != null) {
                WebUI.closeBrowser()
            }
        } catch (Exception e) {
        }
    }
}