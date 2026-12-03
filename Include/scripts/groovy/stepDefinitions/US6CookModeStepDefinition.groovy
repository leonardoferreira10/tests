package stepDefinitions

import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject

import java.time.Duration

import org.openqa.selenium.WebElement
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait

import com.kms.katalon.core.testobject.TestObject
import com.kms.katalon.core.webui.common.WebUiCommonHelper
import com.kms.katalon.core.webui.driver.DriverFactory
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI

import io.cucumber.java.en.Given
import io.cucumber.java.en.Then
import io.cucumber.java.en.When

class US6CookModeStepDefinition {

	private static final int TIMEOUT = 10
	private static final String RECIPE_NAME = 'Fettuccine Alfredo'
	private static final Map<String, String> RECIPE_INGREDIENTS = [
		'Fettuccine': '250 g',
		'Butter'    : '30 g',
		'Garlic'    : '2 cloves',
		'Parmesan'  : '50 g',
	]
	private static final List<String> INSTRUCTIONS = [
		'Cook the fettuccine.',
		'Melt the butter and stir in the garlic.',
		'Toss the fettuccine with the parmesan.',
	]
	private static final Map<String, String> BUTTONS = [
		'Start Cooking' : 'button_Start cooking',
		'Previous Step' : 'button_Previous step',
		'Next Step'     : 'button_Next step',
		'Finish Cooking': 'button_Finish cooking',
	]

	private final RecipeDiscoveryandPantryOverlapStepDefinition recipes = new RecipeDiscoveryandPantryOverlapStepDefinition()

	@Given('I am viewing a recipe')
	def viewRecipe() {
		new DashboardFoodTrackingAndPantryItemsStepDefinition().completeOnboarding()
		RECIPE_INGREDIENTS.keySet().each { String ingredient -> recipes.pantryContains(ingredient) }
		stubRecipeCatalogue()
		recipes.searchForRecipes()
		recipes.openRecipe(RECIPE_NAME)
	}

	@Given('Cook Mode is active on step {int}')
	def startOnStep(int stepNumber) {
		viewRecipe()
		tapCookModeButton('Start Cooking')
		verifyCookModeOpens()
		navigateToStep(stepNumber)
		verifyStep(stepNumber)
	}

	@Given('Cook Mode is active on the last step')
	def startOnLastStep() {
		startOnStep(INSTRUCTIONS.size())
	}

	@Given('step {int} requires {string} and {string}')
	def verifyRecipeRequiresIngredients(int stepNumber, String first, String second) {
		String instruction = INSTRUCTIONS[stepNumber - 1].toLowerCase(Locale.ROOT)
		[first, second].each { String ingredient ->
			assert RECIPE_INGREDIENTS.containsKey(ingredient) && instruction.contains(ingredient.toLowerCase(Locale.ROOT)) :
				"Step ${stepNumber} of the test recipe does not use ${ingredient}"
		}
	}

	@When('I tap the Cook Mode button {string}')
	def tapCookModeButton(String buttonName) {
		TestObject button = cookModeButton(buttonName)
		assert WebUI.waitForElementClickable(button, TIMEOUT) : "${buttonName} is not clickable"
		WebUI.click(button)
	}

	@When('I navigate to step {int}')
	def navigateToStep(int targetStep) {
		assert targetStep >= 1 && targetStep <= INSTRUCTIONS.size() : "Invalid step number: ${targetStep}"
		int stepNumber = currentStepNumber()
		while (stepNumber != targetStep) {
			boolean forward = stepNumber < targetStep
			tapCookModeButton(forward ? 'Next Step' : 'Previous Step')
			stepNumber += forward ? 1 : -1
			WebUI.verifyEqual(currentStepNumber(), stepNumber)
		}
	}

	@Then('Cook Mode opens')
	def verifyCookModeOpens() {
		assert WebUI.waitForElementVisible(object('section_Cook mode'), TIMEOUT) : 'Cook Mode did not open'
	}

	@Then('I see the first cooking step')
	def verifyFirstStep() {
		verifyStep(1)
	}

	@Then('I see step {int} of the recipe')
	def verifyStep(int stepNumber) {
		TestObject instruction = object('p_Step instruction')
		WebUI.verifyEqual(currentStepNumber(), stepNumber)
		WebUI.verifyElementVisible(instruction)
		WebUI.verifyEqual(WebUI.getText(instruction), INSTRUCTIONS[stepNumber - 1])
	}

	@Then('the {string} button is not displayed')
	def verifyButtonHidden(String buttonName) {
		TestObject button = cookModeButton(buttonName)
		new WebDriverWait(DriverFactory.getWebDriver(), Duration.ofSeconds(TIMEOUT))
				.until(ExpectedConditions.invisibilityOfElementLocated(WebUiCommonHelper.buildLocator(button)))
	}

	@Then('the {string} button is displayed')
	def verifyButtonDisplayed(String buttonName) {
		assert WebUI.waitForElementVisible(cookModeButton(buttonName), TIMEOUT) : "${buttonName} is not displayed"
	}

	@Then('only {string} and {string} are highlighted')
	def verifyHighlightedIngredients(String first, String second) {
		WebUI.verifyElementVisible(object('ul_Step ingredients'))
		List<String> highlighted = WebUI.findWebElements(object('li_Step ingredient'), TIMEOUT)
				.findAll { WebElement ingredient -> ingredient.isDisplayed() }
				.findResults { WebElement ingredient ->
					String text = ingredient.getText().replaceAll(/\s+/, ' ').trim()
					def highlightedName = text =~ /^(.+?) This step(?: |$)/
					return highlightedName.find() ? highlightedName.group(1) : null
				}
		WebUI.verifyEqual(highlighted.sort(), [first, second].sort())
	}

	@Then('Cook Mode shows the message {string}')
	def verifyCompletionMessage(String expectedMessage) {
		TestObject message = object('p_Recipe completed')
		assert WebUI.waitForElementVisible(message, TIMEOUT) : 'The completion message is not displayed'
		WebUI.verifyEqual(WebUI.getText(message), expectedMessage)
	}

	private static TestObject cookModeButton(String buttonName) {
		String objectName = BUTTONS[buttonName]
		assert objectName : "Unknown Cook Mode button: '${buttonName}'"
		return object(objectName)
	}

	private static TestObject object(String name) {
		return findTestObject("Page_CookMode/${name}")
	}

	private int currentStepNumber() {
		TestObject currentStep = object('div_Current step')
		WebUI.verifyElementVisible(currentStep)
		String text = WebUI.getText(currentStep)
		def stepNumber = text =~ /^\s*(\d+)(?:\s|$)/
		assert stepNumber.find() : "No step number shown in '${text}'"
		return stepNumber.group(1).toInteger()
	}

	// Supply a fixed recipe at the catalogue boundary so the steps are independent of TheMealDB.
	private void stubRecipeCatalogue() {
		Map<String, String> meal = [
			idMeal         : 'us6-fettuccine',
			strMeal        : RECIPE_NAME,
			strCategory    : 'Pasta',
			strArea        : 'Italian',
			strInstructions: INSTRUCTIONS.join('\n'),
		]
		int index = 1
		RECIPE_INGREDIENTS.each { String name, String measure ->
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
					const meals = url.searchParams.get('f') === 'f' ? [meal] : []
					return Promise.resolve(new Response(JSON.stringify({ meals })))
				}
				return fetch(input, options)
			}
		''', [meal])
	}
}
