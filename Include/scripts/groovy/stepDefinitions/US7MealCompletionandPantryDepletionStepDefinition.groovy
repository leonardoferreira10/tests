package stepDefinitions

import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject

import java.time.LocalDate

import org.openqa.selenium.By
import org.openqa.selenium.WebElement

import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.common.WebUiCommonHelper
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

class US7MealCompletionandPantryDepletionStepDefinition {

	private static final int TIMEOUT = 10
	private static final String RECIPE_NAME = 'US7 Test Recipe'
	private static final List<String> COOKING_STEPS = ['Prepare the ingredients.', 'Cook and serve.']
	private static final Map<String, String> PANTRY_UNITS = [g: 'g', kg: 'kg', ml: 'mL', l: 'L', unit: 'units', units: 'units']
	private static final String BACK_TO_RECIPE = 'Back to recipe'

	private final RecipeDiscoveryandPantryOverlapStepDefinition recipes = new RecipeDiscoveryandPantryOverlapStepDefinition()
	private final GroceryShoppingListStepDefinition shopping = new GroceryShoppingListStepDefinition()
	private final Set<String> missingIngredients = new LinkedHashSet<>()
	private boolean pantryStarted

	@Given('the pantry contains {string} with quantity {string}')
	def stockPantry(String itemName, String quantity) {
		startPantry()
		def (amount, unit) = quantity.trim().split(/\s+/, 2).toList()
		recipes.addPantryItem(itemName, LocalDate.now().plusDays(30), amount, pantryUnit(unit ?: 'units'), 'Dairy')
	}

	@Given('the pantry does not contain {string}')
	def pantryDoesNotContain(String ingredientName) {
		startPantry()
		WebUI.verifyElementNotPresent(pantryItem(ingredientName), TIMEOUT)
		missingIngredients.add(ingredientName)
	}

	@Given('Cook Mode is active on the last step of a recipe that uses {string} {string}')
	def startRecipeWithIngredient(String measure, String ingredient) {
		startOnLastStep([(ingredient): measure])
	}

	@Given('Cook Mode is active on the last step of a recipe that uses {string} of {string}')
	def startRecipeWithMeasuredIngredient(String measure, String ingredient) {
		startOnLastStep([(ingredient): measure])
	}

	@Given('Cook Mode is active on the last step of a recipe that uses {string} {string} and {string} of {string}')
	def startRecipeWithTwoIngredients(String firstMeasure, String firstIngredient, String secondMeasure, String secondIngredient) {
		startOnLastStep([(firstIngredient): firstMeasure, (secondIngredient): secondMeasure])
	}

	@When('I finish cooking the recipe')
	def finishCooking() {
		click(findTestObject('Page_CookMode/button_Finish cooking'))
		TestObject completionMessage = findTestObject('Page_CookMode/p_Recipe completed')
		assert WebUI.waitForElementVisible(completionMessage, TIMEOUT) : 'The recipe completion screen did not open'
		WebUI.verifyEqual(WebUI.getText(completionMessage), 'Recipe completed')
	}

	@When('I tap the {string} option')
	def tapOption(String optionName) {
		click(mealCompletionOption(optionName))
		if (optionName == BACK_TO_RECIPE) {
			assert WebUI.waitForElementNotPresent(findTestObject('Page_CookMode/section_Cook mode'), TIMEOUT) : 'Cook Mode did not close'
		}
	}

	@When('I change the amount of {string} used to {string}')
	def changeAmountUsed(String ingredientName, String amount) {
		TestObject dialog = findTestObject('Page_MealCompletion/section_Confirmation dialog')
		if (!isVisible(dialog)) {
			click(findTestObject('Page_MealCompletion/button_Adjust'))
			assert WebUI.waitForElementVisible(dialog, TIMEOUT) : 'The Adjust amounts window did not open'
		}
		WebUI.setText(findTestObject('Page_MealCompletion/input_Consumed quantity', [ingredientName: ingredientName]), amount)
		click(findTestObject('Page_MealCompletion/button_Confirm meal completion'))
		// The window stays open only when an amount is rejected.
		if (!isVisible(findTestObject('Page_MealCompletion/p_Adjust error'))) {
			assert WebUI.waitForElementNotPresent(dialog, TIMEOUT) : 'The Adjust amounts window did not close'
		}
	}

	@Then('the pantry item {string} has quantity {string}')
	def verifyPantryQuantity(String itemName, String quantity) {
		openPantry()
		def (amount, unit) = quantity.trim().split(/\s+/, 2).toList()
		TestObject quantityText = findTestObject('Page_SmartPantry/span_Pantry item quantity', [itemName: itemName])
		WebUI.verifyEqual(WebUI.getText(quantityText), amount)
		if (unit) {
			String expectedUnit = pantryUnit(unit)
			if (expectedUnit == 'units' && amount == '1') {
				expectedUnit = 'unit'
			}
			WebElement measurement = WebUI.findWebElement(quantityText, TIMEOUT).findElement(By.xpath('..'))
			WebUI.verifyEqual(measurement.getText().replaceAll(/\s+/, ' ').trim(), "${amount} ${expectedUnit}".toString())
		}
	}

	@Then('{string} is no longer displayed in the pantry')
	def verifyDepletedIngredientIsRemoved(String itemName) {
		verifyIngredientNotInPantry(itemName)
	}

	@Then('{string} is not displayed in the pantry')
	def verifyIngredientNotInPantry(String itemName) {
		openPantry()
		WebUI.verifyElementNotPresent(pantryItem(itemName), TIMEOUT)
	}

	@Then('I see that {string} is missing from the pantry')
	def verifyMissingIngredient(String ingredientName) {
		TestObject name = findTestObject('Page_MealCompletion/span_Missing ingredient name', [ingredientName: ingredientName])
		WebUI.verifyElementVisible(name)
		WebUI.verifyEqual(WebUI.getText(name), ingredientName)
	}

	@Then('I see the {string} option')
	def verifyOption(String optionName) {
		WebUI.verifyElementVisible(mealCompletionOption(optionName))
	}

	@Then('I see that {string} of {string} was estimated as {string}')
	def verifyEstimatedAmount(String measure, String ingredientName, String amount) {
		TestObject estimate = findTestObject('Page_MealCompletion/span_Consumed measure', [ingredientName: ingredientName])
		assert WebUI.waitForElementVisible(estimate, TIMEOUT) : "The conversion for ${ingredientName} is not visible"
		// Estimated conversions are shown with the approximately-equal sign.
		WebUI.verifyEqual(WebUI.getText(estimate).replaceAll(/\s+/, ' ').trim(), "${measure} ≈ ${amount}".toString())
	}

	@Then('I see the error {string}')
	def verifyAdjustError(String message) {
		TestObject error = findTestObject('Page_MealCompletion/p_Adjust error')
		assert WebUI.waitForElementVisible(error, TIMEOUT) : 'The amount error is not visible'
		WebUI.verifyEqual(WebUI.getText(error).trim(), message)
	}

	@Then('{string} is displayed in the shopping list')
	def verifyIngredientInShoppingList(String itemName) {
		openShoppingList()
		shopping.verifyItemInShoppingList(itemName)
	}

	@Then('{string} is not displayed in the shopping list')
	def verifyIngredientNotInShoppingList(String itemName) {
		openShoppingList()
		shopping.verifyItemNotInShoppingList(itemName)
	}

	private void startPantry() {
		if (!pantryStarted) {
			new DashboardFoodTrackingAndPantryItemsStepDefinition().completeOnboarding()
			pantryStarted = true
		}
	}

	private void startOnLastStep(Map<String, String> ingredients) {
		startPantry()
		recipes.openRecipeDiscoveryPage()
		stubRecipeCatalogue(ingredients)
		clickRecipeSetupControl(findTestObject('Page_RecipeDiscovery/button_Search recipes'))
		clickRecipeSetupControl(findTestObject('Page_RecipeDiscovery/button_Recipe card title', [itemName: RECIPE_NAME]))
		click(findTestObject('Page_CookMode/button_Start cooking'))
		if (ingredients.keySet().any { missingIngredients.contains(it) }) {
			click(findTestObject('Page_CookMode/button_Continue anyway'))
		}

		TestObject currentStep = findTestObject('Page_CookMode/div_Current step')
		assert WebUI.waitForElementVisible(currentStep, TIMEOUT) : 'Cook Mode did not open'
		TestObject nextStep = findTestObject('Page_CookMode/button_Next step')
		(COOKING_STEPS.size() - 1).times { click(nextStep) }
		WebUI.verifyMatch(WebUI.getText(currentStep), /(?s)^\s*${COOKING_STEPS.size()}(?:\s|$).*/, true)
	}

	private void openShoppingList() {
		leaveRecipeDetails()
		if (!isVisible(findTestObject('Page_GroceryShoppingList/section_Shopping list'))) {
			shopping.openShoppingList()
		}
	}

	private void openPantry() {
		if (isVisible(findTestObject('Page_GroceryShoppingList/section_Shopping list'))) {
			shopping.closeShoppingList()
		}
		leaveRecipeDetails()
		TestObject pantryNav = findTestObject('Page_RecipeBook/a_Nav pantry')
		WebElement link = WebUI.findWebElements(pantryNav, TIMEOUT).find { it.isDisplayed() }
		assert link != null : 'The Pantry navigation link is not visible'
		WebUI.executeJavaScript('arguments[0].click()', [link])
		new OnboardingProfileCreationAndSwitchingStepDefinition().verifyDashboard()
	}

	private void leaveRecipeDetails() {
		if (isVisible(findTestObject('Page_CookMode/p_Recipe completed'))) {
			tapOption(BACK_TO_RECIPE)
		}
		TestObject closeDetails = findTestObject('Page_RecipeDiscovery/button_Close recipe details')
		if (isVisible(closeDetails)) {
			click(closeDetails)
			assert WebUI.waitForElementNotPresent(closeDetails, TIMEOUT) : 'The recipe details did not close'
		}
	}

	private TestObject mealCompletionOption(String optionName) {
		switch (optionName) {
			case 'Add to Shopping List':
				assert missingIngredients.size() == 1 : 'The single-item action requires exactly one missing ingredient'
				return findTestObject('Page_MealCompletion/button_Add to shopping list', [ingredientName: missingIngredients.first()])
			case 'Add all':
				return findTestObject('Page_MealCompletion/button_Add all')
			case BACK_TO_RECIPE:
				return findTestObject('Page_MealCompletion/button_Continue')
			default:
				throw new IllegalArgumentException("Unknown meal completion option: '${optionName}'")
		}
	}

	private static String pantryUnit(String label) {
		String unit = PANTRY_UNITS[label.toLowerCase(Locale.ROOT)]
		assert unit : "Unknown pantry unit: '${label}'"
		return unit
	}

	private static TestObject pantryItem(String itemName) {
		return findTestObject('Page_GroceryShoppingList/button_Pantry item', [itemName: itemName])
	}

	private static boolean isVisible(TestObject object) {
		return DriverFactory.getWebDriver().findElements(WebUiCommonHelper.buildLocator(object)).any { it.isDisplayed() }
	}

	private static void click(TestObject object) {
		assert WebUI.waitForElementClickable(object, TIMEOUT) : "${object.objectId} is not clickable"
		WebUI.click(object)
	}

	private static void clickRecipeSetupControl(TestObject object) {
		assert WebUI.waitForElementClickable(object, TIMEOUT) : "${object.objectId} is not clickable"
		// The results can still be scrolling into view when the recipe card appears.
		WebUI.executeJavaScript('arguments[0].click()', [WebUI.findWebElement(object, TIMEOUT)])
	}

	// Supply only the scenario recipe at the catalogue boundary. The UI still handles cooking and stock updates.
	private static void stubRecipeCatalogue(Map<String, String> ingredients) {
		Map<String, String> meal = [
			idMeal: 'us7-meal-completion', strMeal: RECIPE_NAME, strCategory: 'Miscellaneous',
			strInstructions: COOKING_STEPS.join('\n'),
		]
		int index = 1
		ingredients.each { String name, String measure ->
			meal["strIngredient${index}".toString()] = name
			meal["strMeasure${index}".toString()] = measure
			index++
		}
		WebUI.executeJavaScript('''
			const meal = arguments[0]
			const fetch = window.fetch.bind(window)
			window.fetch = (input, options) => {
				const url = new URL(input instanceof Request ? input.url : input, location.href)
				if (url.origin === 'https://www.themealdb.com' && url.pathname === '/api/json/v1/1/search.php') {
					const meals = url.searchParams.get('f') === meal.strMeal[0].toLowerCase() ? [meal] : []
					return Promise.resolve(new Response(JSON.stringify({ meals })))
				}
				return fetch(input, options)
			}
		''', [meal])
	}
}
