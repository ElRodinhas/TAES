import com.kms.katalon.core.annotation.SetUp
import com.kms.katalon.core.configuration.RunConfiguration
import groovy.io.FileType
import groovy.xml.XmlSlurper

@SetUp
void checkSuiteCoverage() {
    File project = new File(RunConfiguration.getProjectDir())
    def suite = new XmlSlurper().parse(new File(project, 'Test Suites/Regression_Suite_All.ts'))
    Set<String> enabled = suite.testCaseLink.findAll { it.isRun.text() == 'true' }
        .collect { it.testCaseId.text() } as Set

    Set<String> registered = []
    new File(project, 'Test Cases').eachFileRecurse(FileType.FILES) { file ->
        if (file.name.endsWith('.tc')) {
            String id = project.toPath().relativize(file.toPath()).toString()
            registered.add(id.replace('\\', '/').replaceFirst(/\.tc$/, ''))
        }
    }

    assert enabled == registered :
        "Regression_Suite_All is out of sync. Missing or disabled: ${(registered - enabled).sort()}. " +
        "Unknown test cases: ${(enabled - registered).sort()}."
}
