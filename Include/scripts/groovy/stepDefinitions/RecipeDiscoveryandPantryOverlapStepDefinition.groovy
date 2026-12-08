package stepDefinitions

import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject

import java.time.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import org.openqa.selenium.By
import org.openqa.selenium.WebElement
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

/**
 * US-19: Recipe discovery and pantry overlap.
 * The search only shows the recipes that fit the active profile (lifestyle, allergies and excluded
 * ingredients). The pantry does not change the results: it is only compared in each recipe.
 * "I have completed the onboarding" is defined in DashboardFoodTrackingAndPantryItemsStepDefinition
 * and "I close the AUT" in OnboardingProfileCreationAndSwitchingStepDefinition.
 */
class RecipeDiscoveryandPantryOverlapStepDefinition {

	private static final int TIMEOUT = 5
	// The search calls TheMealDB (external API), so the results can take a while.
	private static final int SEARCH_TIMEOUT = 30

	private final OnboardingProfileCreationAndSwitchingStepDefinition onboarding = new OnboardingProfileCreationAndSwitchingStepDefinition()

	// Recipe names on the first page of the last two searches, to compare them.
	private List<String> previousResults = []
	private List<String> lastResults = []

	// Given: set up the context ------------------------------------------------

	@Given("the pantry contains {string}")
	def pantryContains(String itemName) {
		addPantryItem(itemName, LocalDate.now().plusDays(30))
	}

	@Given("the pantry contains {string} and {string}")
	def pantryContainsTwo(String firstItem, String secondItem) {
		pantryContains(firstItem)
		pantryContains(secondItem)
	}

	@Given("the pantry contains {string} expiring within {int} hours")
	def pantryContainsExpiring(String itemName, Integer hours) {
		// The app treats "today" and "tomorrow" as expiring (within 48 hours).
		int days = Math.max(0, Math.min(1, (int) (hours / 24) - 1))
		addPantryItem(itemName, LocalDate.now().plusDays(days))
	}

	@Given("the active profile is {string}")
	def activeProfileIs(String lifestyle) {
		// Creates a profile named after the dietary lifestyle and selects that lifestyle.
		createProfile(lifestyle, lifestyle, null, null)
	}

	@Given("the active profile is allergic to {string}")
	def activeProfileIsAllergicTo(String allergy) {
		createProfile("${allergy} allergy", null, allergy, null)
	}

	@Given("the active profile excludes {string}")
	def activeProfileExcludes(String ingredient) {
		createProfile("No ${ingredient}", null, null, ingredient)
	}

	@Given("I have searched for recipes")
	def haveSearchedForRecipes() {
		searchForRecipes()
	}

	// When: perform the actions ------------------------------------------------

	@When("I open the recipe discovery page")
	def openRecipeDiscoveryPage() {
		// The link exists in the sidebar (desktop) and in the bottom bar (mobile): click the visible one.
		WebElement link = WebUI.findWebElements(object('a_Recipes nav'), TIMEOUT).find { it.isDisplayed() }
		assert link != null : 'The Recipes navigation link is not visible'
		WebUI.executeJavaScript('arguments[0].click()', [link])
		WebUI.waitForElementVisible(object('div_Recipe discovery'), TIMEOUT)
	}

	@When("I tap the search recipes button")
	def tapSearchRecipes() {
		WebUI.waitForElementClickable(object('button_Search recipes'), TIMEOUT)
		WebUI.click(object('button_Search recipes'))
		WebUI.waitForElementVisible(object('section_Search results'), SEARCH_TIMEOUT)
		previousResults = lastResults
		lastResults = recipeCards().collect { it.getAttribute('data-recipe-name') }
	}

	@When("I search for recipes")
	def searchForRecipes() {
		openRecipeDiscoveryPage()
		tapSearchRecipes()
	}

	@When("I type {string} in the recipe search field")
	def typeInRecipeSearch(String text) {
		WebUI.setText(object('input_Recipes search'), text)
	}

	@When("I add {string} expiring within {int} hours to the pantry")
	def addExpiringItemToPantry(String itemName, Integer hours) {
		openPantry()
		pantryContainsExpiring(itemName, hours)
	}

	@When("I open the recipe {string}")
	def openRecipe(String recipeName) {
		// Typing the name keeps the recipe on the first page, whatever the order of the results.
		WebUI.setText(object('input_Recipes search'), recipeName)
		WebUI.waitForElementClickable(object('button_Recipe card title', recipeName), TIMEOUT)
		WebUI.click(object('button_Recipe card title', recipeName))
		WebUI.waitForElementVisible(object('section_Recipe detail', recipeName), TIMEOUT)
	}

	// Then: verify the expected outcomes ---------------------------------------

	@Then("I see a list of matching recipes")
	def verifyMatchingRecipes() {
		WebUI.verifyElementVisible(object('section_Search results'))
		assert recipeCards().size() > 0 : 'No recipes were found for the active profile'
	}

	@Then("I see the available ingredients")
	def verifyAvailableIngredients() {
		verifyIngredientSection('section_Available ingredients', 'available')
	}

	@Then("I see the missing ingredients")
	def verifyMissingIngredients() {
		verifyIngredientSection('section_Missing ingredients', 'missing')
	}

	@Then("I see the ingredient overlap percentage")
	def verifyOverlapPercentage() {
		WebUI.waitForElementVisible(object('p_Overlap percentage'), TIMEOUT)
		String percentage = WebUI.getText(object('p_Overlap percentage')).trim()
		assert percentage ==~ /\d{1,3}%/ : "Unexpected overlap percentage: '${percentage}'"
	}

	@Then("I do not see any recipe")
	def verifyNoRecipes() {
		WebUI.waitForElementVisible(object('p_Recipes empty state'), TIMEOUT)
		List<String> shown = DriverFactory.getWebDriver().findElements(By.cssSelector("[data-testid='recipe-card']"))
				.collect { it.getAttribute('data-recipe-name') }
		assert shown.isEmpty() : "Recipes are shown: ${shown}"
	}

	@Then("I see the same recipes as before")
	def verifySameRecipes() {
		assert !previousResults.isEmpty() : 'No recipes were found in the first search'
		assert lastResults == previousResults :
		"The recipes changed: before ${previousResults}, after ${lastResults}"
	}

	@Then("I do not see recipes containing animal products")
	def verifyNoAnimalProducts() {
		List<String> notVegan = recipeCards()
				.findAll { it.getText().contains('Contains animal products') }
				.collect { it.getAttribute('data-recipe-name') }
		assert notVegan.isEmpty() : "Recipes with animal products are shown: ${notVegan}"
	}

	// Helpers ------------------------------------------------------------------

	/** Test object from Object Repository/Page_RecipeDiscovery, with the optional itemName variable. */
	private TestObject object(String name, String itemName = null) {
		return findTestObject("Page_RecipeDiscovery/${name}", [('itemName') : itemName])
	}

	/** Builds a TestObject that targets an element by its data-testid attribute. */
	private TestObject byTestId(String testId) {
		TestObject testObject = new TestObject(testId)
		testObject.addProperty('css', ConditionType.EQUALS, "[data-testid='${testId}']")
		return testObject
	}

	/** Creates a profile through the onboarding with the given lifestyle, allergy or excluded ingredient. */
	private void createProfile(String name, String lifestyle, String allergy, String excludedIngredient) {
		onboarding.startApplicationForTheFirstTime()
		onboarding.tapButton('Get started')
		onboarding.insertTextInField(name, 'Profile name')
		onboarding.tapButton('Next')
		if (lifestyle) {
			onboarding.selectDietaryLifestyle(lifestyle)
		}
		onboarding.tapButton('Next')
		if (allergy) {
			onboarding.selectAllergy(allergy)
		}
		if (excludedIngredient) {
			onboarding.addExcludedIngredient(excludedIngredient)
		}
		onboarding.tapButton('Finish setup')
		onboarding.verifyDashboard()
		onboarding.verifyActiveProfile(name)
	}

	/** Goes back to the pantry (dashboard), where items are added. */
	private void openPantry() {
		// The link exists in the sidebar (desktop) and in the bottom bar (mobile): click the visible one.
		WebElement link = WebUI.findWebElements(byTestId('nav-pantry'), TIMEOUT).find { it.isDisplayed() }
		assert link != null : 'The Pantry navigation link is not visible'
		WebUI.executeJavaScript('arguments[0].click()', [link])
		WebUI.waitForElementClickable(byTestId('add-item-button'), TIMEOUT)
	}

	/** All recipe cards in the results, in the order they are shown. */
	private List<WebElement> recipeCards() {
		return WebUI.findWebElements(byTestId('recipe-card'), TIMEOUT)
	}

	private void verifyIngredientSection(String section, String status) {
		WebUI.waitForElementVisible(object(section), TIMEOUT)
		List<WebElement> rows = WebUI.findWebElements(object(section), TIMEOUT)[0]
				.findElements(org.openqa.selenium.By.cssSelector("[data-testid='recipe-ingredient-availability-status'][data-status='${status}']"))
		assert rows.size() > 0 : "No ${status} ingredients are shown"
	}

	/** Adds an item through the "Add item" form and checks that it appears in the pantry. */
	void addPantryItem(String name, LocalDate expirationDate, String quantity = '1',
			String unit = 'units', String category = 'Vegetables') {
		WebUI.waitForElementClickable(byTestId('add-item-button'), TIMEOUT)
		WebUI.click(byTestId('add-item-button'))
		WebUI.setText(byTestId('item-name-input'), name)
		WebUI.selectOptionByValue(byTestId('category-select'), category, false)
		WebUI.setText(byTestId('quantity-input'), quantity)
		WebUI.selectOptionByValue(byTestId('unit-select'), unit, false)
		WebUI.setText(byTestId('expiration-date-input'), expirationDate.format(DateTimeFormatter.ofPattern('ddMMyyyy')))
		WebUI.click(byTestId('save-item-button'))
		WebUI.waitForElementVisible(byTestId('pantry-item-' + name), TIMEOUT)
		// The pantry publishes this confirmation after the form's closing transition.
		new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(TIMEOUT))
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.cssSelector("[data-testid='pantry-toast-message']"), "${name} added to pantry"))
	}
}
