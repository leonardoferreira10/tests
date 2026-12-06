package stepDefinitions

import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject

import java.nio.file.Files
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Locale

import org.openqa.selenium.WebDriver
import org.openqa.selenium.WebElement
import org.openqa.selenium.chromium.HasCdp
import org.openqa.selenium.support.ui.WebDriverWait

import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import io.cucumber.java.After
import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

class US10SettingsAndDataPortabilityStepDefinition {

    private static final int TIMEOUT = 10
    private static final String SETTINGS = 'Page_SettingsAndDataPortability'
    private static final String SAVED_RECIPE = 'Fettuccine Alfredo'

    private final OnboardingProfileCreationAndSwitchingStepDefinition onboarding =
            new OnboardingProfileCreationAndSwitchingStepDefinition()
    private final LocalDate firstExpiry = LocalDate.now().plusDays(30)
    private final LocalDate secondExpiry = firstExpiry.plusDays(15)

    private File scenarioDirectory
    private File backupFile

    @Given('I have set up the profile {string} with the diet {string}')
    void setUpProfileWithDiet(String profileName, String diet) {
        startProfileSetup(profileName)
        onboarding.selectDietaryLifestyle(diet)
        onboarding.tapButton('Next')
        finishProfileSetup()
    }

    @Given('I have set up the profile {string} with the allergy {string}')
    void setUpProfileWithAllergy(String profileName, String allergy) {
        startProfileSetup(profileName)
        onboarding.tapButton('Next')
        onboarding.selectAllergy(allergy)
        finishProfileSetup()
    }

    @Given('the additional profile {string} exists')
    void seedAdditionalProfile(String profileName) {
        WebUI.executeJavaScript('''
            const state = JSON.parse(localStorage.getItem('smartpantry:profiles'))
            state.profiles.push(JSON.parse(arguments[0]))
            localStorage.setItem('smartpantry:profiles', JSON.stringify(state))
        ''', [JsonOutput.toJson(profileData('additional-profile', profileName))])
        WebUI.refresh()
        onboarding.verifyDashboard()
    }

    @Given('I have pantry items and recipes stored')
    void seedPantryAndRecipeBook() {
        seedStoredData([pantryItemData('stored-milk', 'Milk', 1, 'L', firstExpiry)], [savedRecipe(SAVED_RECIPE)])
    }

    @Given('I have a valid backup with {string}, {string} and the profile {string}')
    void prepareImportBackup(String itemName, String recipeName, String profileName) {
        writeBackup(profileName, [pantryItemData('backup-item', itemName, 1, 'L', firstExpiry)], [savedRecipe(recipeName)])
    }

    @Given('I have a valid JSON backup file whose pantry contains only {string}')
    void prepareOverwriteBackup(String itemName) {
        writeBackup('Maria', [pantryItemData('backup-item', itemName, 1, 'L', firstExpiry)])
    }

    @Given('I have "Milk" and "Eggs" in the pantry and a backup with matching Milk and a different Eggs expiration date')
    void prepareMergeBackup() {
        seedStoredData([
            pantryItemData('stored-milk', 'Milk', 1, 'L', firstExpiry),
            pantryItemData('stored-eggs', 'Eggs', 6, 'units', firstExpiry),
        ])
        writeBackup('Maria', [
            pantryItemData('backup-milk', 'Milk', 1, 'L', firstExpiry),
            pantryItemData('backup-eggs', 'Eggs', 12, 'units', secondExpiry),
        ])
    }

    @When('I open the settings page')
    void openSettings() {
        clickNavigation(object('a_Nav settings'))
        assert WebUI.waitForElementVisible(object('section_Settings'), TIMEOUT)
    }

    @When('I open the profile {string}')
    void openProfile(String profileName) {
        click(object('button_Profile card', [profileName: profileName]))
        assert WebUI.waitForElementVisible(object('section_Profile editor'), TIMEOUT)
    }

    @When('I select the diet {string}')
    void selectDiet(String diet) {
        click(dietOption(diet))
    }

    @When('I select the allergy {string}')
    void selectAllergy(String allergy) {
        click(allergyOption(allergy))
    }

    @When('I save the profile changes')
    void saveProfileChanges() {
        click(object('button_Save'))
        assert WebUI.waitForElementNotPresent(object('section_Profile editor'), TIMEOUT)
    }

    @When('I request deletion of the open profile')
    void requestProfileDeletion() {
        click(object('button_Delete profile'))
        assert WebUI.waitForElementVisible(object('section_Delete profile confirmation'), TIMEOUT)
    }

    @When('I confirm the deletion')
    void confirmProfileDeletion() {
        click(object('button_Confirm deletion'))
        assert WebUI.waitForElementNotPresent(object('section_Delete profile confirmation'), TIMEOUT)
    }

    @When('I export the application data')
    void exportData() {
        WebDriver driver = DriverFactory.getUnwrappedWebDriver()
        assert driver instanceof HasCdp : 'The export scenario requires a Chromium browser with local downloads.'
        ((HasCdp) driver).executeCdpCommand('Browser.setDownloadBehavior', [
            behavior: 'allow', downloadPath: scenarioDirectory().absolutePath,
        ])
        click(object('button_Export data'))
    }

    @When('I import the backup file')
    void importBackup() {
        assert backupFile?.isFile() : 'No backup was prepared for this scenario.'
        assert WebUI.waitForElementVisible(object('button_Import data'), TIMEOUT)
        // The native file picker is bypassed by sending the file directly to its input.
        WebUI.uploadFile(object('input_Backup file'), backupFile.absolutePath)
    }

    @When('I choose to overwrite the existing data')
    void chooseOverwrite() {
        click(object('button_Overwrite'))
    }

    @When('I choose to merge the backup with the existing data')
    void chooseMerge() {
        click(object('button_Merge'))
    }

    @When('I close the import summary')
    void closeImportSummary() {
        click(object('button_Done'))
    }

    @Then('the profile {string} has the diet {string} instead of {string}')
    void verifySavedDiet(String profileName, String diet, String previousDiet) {
        WebUI.refresh()
        openProfile(profileName)
        WebUI.verifyElementAttributeValue(dietOption(diet), 'aria-pressed', 'true', TIMEOUT)
        WebUI.verifyElementAttributeValue(dietOption(previousDiet), 'aria-pressed', 'false', TIMEOUT)
    }

    @Then('the profile {string} has the allergies {string} and {string}')
    void verifySavedAllergies(String profileName, String firstAllergy, String secondAllergy) {
        WebUI.refresh()
        openProfile(profileName)
        WebUI.verifyElementAttributeValue(allergyOption(firstAllergy), 'aria-pressed', 'true', TIMEOUT)
        WebUI.verifyElementAttributeValue(allergyOption(secondAllergy), 'aria-pressed', 'true', TIMEOUT)
    }

    @Then('the profile {string} is not displayed')
    void verifyProfileRemoved(String profileName) {
        assert WebUI.waitForElementNotPresent(object('button_Profile card', [profileName: profileName]), TIMEOUT)
    }

    @Then('the profile {string} is displayed')
    void verifyProfileDisplayed(String profileName) {
        assert WebUI.waitForElementVisible(object('button_Profile card', [profileName: profileName]), TIMEOUT)
    }

    @Then('I see the initial welcome screen')
    void verifyWelcomeScreen() {
        assert WebUI.waitForElementVisible(findTestObject('Page_SmartPantry/button_Get started'), TIMEOUT)
    }

    @Then('all application data is deleted')
    void verifyApplicationDataDeleted() {
        List remaining = WebUI.executeJavaScript(
                "return Object.keys(localStorage).filter(key => key.startsWith('smartpantry:'))", [])
        assert remaining.isEmpty() : "SmartPantry still has stored data: ${remaining}"
    }

    @Then('I see the export confirmation {string}')
    void verifyExportConfirmation(String message) {
        TestObject confirmation = object('p_Export success message')
        assert WebUI.waitForElementVisible(confirmation, TIMEOUT)
        WebUI.verifyEqual(WebUI.getText(confirmation).trim(), message)
    }

    @Then('a JSON export file contains the stored pantry items, recipes and profiles')
    void verifyExportFile() {
        File export = new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(TIMEOUT)).until {
            scenarioDirectory.listFiles().find { it.name ==~ /smartpantry-backup-\d{4}-\d{2}-\d{2}\.json/ }
        }
        def backup = new JsonSlurper().parse(export, 'UTF-8')
        assert backup.app == 'SmartPantry'
        assert backup.version == 1
        assert backup.data.pantry.items*.name == ['Milk']
        assert backup.data.recipeBook.recipes*.name == [SAVED_RECIPE]
        assert backup.data.profiles.profiles*.name == ['Maria']
    }

    @Then('{string} is displayed in the pantry without an import conflict')
    void verifyDirectImport(String itemName) {
        verifyPantryItemDisplayed(itemName)
        WebUI.verifyElementNotPresent(object('section_Import conflict'), 1)
    }

    @Then('{string} is displayed in the recipe book')
    void verifyRecipeDisplayed(String recipeName) {
        clickNavigation(findTestObject('Page_RecipeBook/a_Nav book'))
        assert WebUI.waitForElementVisible(findTestObject('Page_RecipeBook/article_Saved recipe',
                [recipeName: recipeName]), TIMEOUT)
    }

    @Then('{string} is displayed in Settings')
    void verifyImportedProfile(String profileName) {
        openSettings()
        verifyProfileDisplayed(profileName)
    }

    @Then('{string} is displayed in the pantry')
    void verifyPantryItemDisplayed(String itemName) {
        assert WebUI.waitForElementVisible(pantryItem(itemName), TIMEOUT)
    }

    @Then('{string} is not displayed in the pantry')
    void verifyPantryItemAbsent(String itemName) {
        WebUI.verifyElementNotPresent(pantryItem(itemName), TIMEOUT)
    }

    @Then('I see the import summary with {string} marked as {string} and {string} marked as {string}')
    void verifyImportSummary(String firstItem, String firstStatus, String secondItem, String secondStatus) {
        assert WebUI.waitForElementVisible(object('section_Import summary'), TIMEOUT)
        WebUI.verifyElementAttributeValue(object('li_Import pantry row', [itemName: firstItem]),
                'data-status', firstStatus, TIMEOUT)
        WebUI.verifyElementAttributeValue(object('li_Import pantry row', [itemName: secondItem]),
                'data-status', secondStatus, TIMEOUT)
    }

    @Then('{string} is displayed in the pantry with the quantity {string}')
    void verifyMergedQuantity(String itemName, String quantity) {
        verifyPantryItemDisplayed(itemName)
        WebUI.verifyEqual(WebUI.getText(object('span_Pantry item quantity', [itemName: itemName])), quantity)
    }

    @Then('two {string} batches are displayed with their respective expiration dates')
    void verifyBatchExpirationDates(String itemName) {
        verifyPantryItemDisplayed(itemName)
        List<WebElement> batches = WebUI.findWebElements(pantryItem(itemName), TIMEOUT).findAll { it.isDisplayed() }
        assert batches.size() == 2 : "Expected two ${itemName} batches, found ${batches.size()}"

        // Both batches share the same test ID. Read the actual date from each edit form.
        TestObject dateInput = findTestObject('Page_SmartPantry/input_Expiration date')
        TestObject closeForm = findTestObject('Page_SmartPantry/button_Close item form')
        List<String> expirationDates = batches.collect { WebElement batch ->
            batch.click()
            assert WebUI.waitForElementVisible(dateInput, TIMEOUT)
            String date = WebUI.getAttribute(dateInput, 'value')
            click(closeForm)
            assert WebUI.waitForElementNotPresent(closeForm, TIMEOUT)
            return date
        }
        assert expirationDates.toSet() == [firstExpiry.toString(), secondExpiry.toString()].toSet()
    }

    @After('@us10')
    void cleanUpScenario() {
        try {
            WebUI.closeBrowser()
        } finally {
            scenarioDirectory?.deleteDir()
        }
    }

    private void startProfileSetup(String profileName) {
        onboarding.startApplicationForTheFirstTime()
        onboarding.tapButton('Get started')
        onboarding.insertTextInField(profileName, 'Profile name')
        onboarding.tapButton('Next')
    }

    private void finishProfileSetup() {
        onboarding.tapButton('Finish setup')
        onboarding.verifyDashboard()
    }

    private void seedStoredData(List<Map> items, List<Map> recipes = []) {
        // Seed the prerequisites independently of recipe discovery and date entry in the UI.
        WebUI.executeJavaScript('''
            localStorage.setItem('smartpantry:pantry', arguments[0])
            localStorage.setItem('smartpantry:recipe-book', arguments[1])
        ''', [JsonOutput.toJson([items: items, categories: []]),
              JsonOutput.toJson([recipes: recipes, collections: []])])
        WebUI.refresh()
        onboarding.verifyDashboard()
    }

    private void writeBackup(String profileName, List<Map> items, List<Map> recipes = []) {
        Map profile = profileData('backup-profile', profileName)
        Map data = [
            profiles: [profiles: [profile], activeProfileId: profile.id],
            pantry: [items: items, categories: []],
            recipeBook: [recipes: recipes, collections: []],
            shoppingList: [items: []],
        ]
        backupFile = new File(scenarioDirectory(), 'backup.json')
        backupFile.setText(JsonOutput.toJson([
            app: 'SmartPantry', version: 1, exportedAt: Instant.now().toString(), data: data,
        ]), 'UTF-8')
    }

    private static Map profileData(String id, String name) {
        [id: id, name: name, servings: 2, lifestyles: [], allergies: [], excludedIngredients: []]
    }

    private static Map pantryItemData(String id, String name, int quantity, String unit, LocalDate expiry) {
        [id: id, name: name, category: 'Dairy', quantity: quantity, unit: unit, expirationDate: expiry.toString()]
    }

    private static Map savedRecipe(String name) {
        [id: 'us10-recipe', name: name, category: 'Pasta', area: 'Italian', image: '',
         ingredients: [[name: 'Milk', measure: '1 cup']], instructions: 'Warm the milk.']
    }

    private File scenarioDirectory() {
        if (scenarioDirectory == null) {
            scenarioDirectory = Files.createTempDirectory('smartpantry-us10-').toFile()
        }
        return scenarioDirectory
    }

    private static void clickNavigation(TestObject link) {
        // Desktop and mobile both render a navigation link. Use the visible one.
        WebElement visibleLink = WebUI.findWebElements(link, TIMEOUT).find { it.isDisplayed() }
        assert visibleLink != null : "No visible navigation link for ${link.objectId}"
        visibleLink.click()
    }

    private static void click(TestObject target) {
        assert WebUI.waitForElementClickable(target, TIMEOUT)
        WebUI.click(target)
    }

    private static TestObject dietOption(String diet) {
        object('button_Diet option', [dietId: optionId(diet)])
    }

    private static TestObject allergyOption(String allergy) {
        object('button_Allergy option', [allergyId: optionId(allergy)])
    }

    private static String optionId(String label) {
        label.toLowerCase(Locale.ROOT).replaceAll(/[^a-z0-9]+/, '-')
    }

    private static TestObject pantryItem(String itemName) {
        findTestObject('Page_GroceryShoppingList/button_Pantry item', [itemName: itemName])
    }

    private static TestObject object(String name, Map parameters = [:]) {
        findTestObject("${SETTINGS}/${name}", parameters)
    }
}
