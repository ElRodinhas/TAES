package smartpantry.steps

import com.kms.katalon.core.configuration.RunConfiguration
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import io.cucumber.java.After
import io.cucumber.java.Before
import io.cucumber.java.Scenario

class BrowserHooks {
    private boolean browserOpened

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

        // A same-origin image lets us clear storage before application scripts run.
        BrowserTestSupport.navigateTo('icons/icon-192.png')
        WebUI.executeJavaScript('localStorage.clear(); sessionStorage.clear();', null)
    }

    @After(value = '@browser', order = 1)
    void closeBrowser() {
        if (browserOpened) {
            WebUI.closeBrowser()
        }
    }
}
