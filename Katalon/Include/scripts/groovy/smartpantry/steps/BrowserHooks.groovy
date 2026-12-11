package smartpantry.steps

import io.cucumber.java.Before
import io.cucumber.java.After
import io.cucumber.java.Scenario

import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.configuration.RunConfiguration
import com.kms.katalon.core.webui.driver.DriverFactory

import org.openqa.selenium.chromium.ChromiumDriver

class BrowserHooks {
    private boolean browserOpened

    private void clearAppStorage() {
        String origin = BrowserTestSupport.appUrl().replaceFirst('/+$', '')
        def driver = DriverFactory.getWebDriver()

        if (driver instanceof ChromiumDriver) {
            driver.executeCdpCommand('Storage.clearDataForOrigin', [
                origin      : origin,
                storageTypes: 'local_storage,session_storage'
            ])
        } else {
            // Fallback para browsers não-Chromium (ex.: Firefox)
            BrowserTestSupport.navigateTo()
            WebUI.executeJavaScript('localStorage.clear(); sessionStorage.clear();', null)
        }
    }

    @Before('@browser')
    void openBrowser(Scenario scenario) {
        boolean usesCamera = scenario.sourceTagNames.any { it in ['@barcode-scanning', '@camera-fallback'] }
        Map preferences = usesCamera ? RunConfiguration.getDriverPreferencesProperties('WebUI') : null
        Object originalArgs = preferences?.get('args')
        try {
            if (preferences != null) {
                RunConfiguration.setWebDriverPreferencesProperty('args',
                    ((originalArgs ?: []) + ['--use-fake-ui-for-media-stream']).unique())
            }
            WebUI.openBrowser('')
            browserOpened = true
        } finally {
            if (preferences != null) {
                if (originalArgs == null) {
                    preferences.remove('args')
                } else {
                    RunConfiguration.setWebDriverPreferencesProperty('args', originalArgs)
                }
            }
        }

        clearAppStorage()
    }

    @After(value = '@browser', order = 1)
    void closeBrowser() {
        if (browserOpened) {
            WebUI.closeBrowser()
        }
    }
}