package stepDefinitions

import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject

import java.time.Duration
import java.time.LocalDate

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
		openRecipesWithFullPantry()
		stubRecipeCatalogue()
		recipes.tapSearchRecipes()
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

	// Onboarding and adding items have their own features, so here the profile and the pantry are written
	// straight to the app's storage. Every recipe ingredient is in the pantry, so Start Cooking opens
	// Cook Mode without the missing-ingredients warning.
	private void openRecipesWithFullPantry() {
		new OnboardingProfileCreationAndSwitchingStepDefinition().startApplicationForTheFirstTime()
		Map<String, Object> profile = [
			id                 : 'us6-profile',
			name               : 'Family',
			servings           : 2,
			lifestyles         : [],
			allergies          : [],
			excludedIngredients: [],
		]
		String expirationDate = LocalDate.now().plusDays(30).toString()
		List<Map<String, Object>> items = RECIPE_INGREDIENTS.keySet().collect { String name ->
			[id: 'us6-' + name.toLowerCase(Locale.ROOT), name: name, category: 'Vegetables', quantity: 1, unit: 'units', expirationDate: expirationDate]
		}
		WebUI.executeJavaScript('''
			const [profile, items] = arguments
			const save = (key, value) => localStorage.setItem('smartpantry:' + key, JSON.stringify(value))
			save('profiles', { profiles: [profile], activeProfileId: profile.id })
			save('pantry', { categories: [], items })
		''', [profile, items])
		WebUI.navigateToUrl(URI.create(WebUI.getUrl()).resolve('/recipes').toString())
		assert WebUI.waitForElementVisible(findTestObject('Page_RecipeDiscovery/div_Recipe discovery'), TIMEOUT) :
			'The recipes page did not open with the saved profile'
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
	
	@Given("step {int} has a cooking time of {int} minutes")
	public void step_has_a_cooking_time_of_minutes(Integer int1, Integer int2) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Then("a {int} minute timer is running on step {int}")
	public void a_minute_timer_is_running_on_step(Integer int1, Integer int2) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Then("the {string} timer is paused")
	public void the_timer_is_paused(String string) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Then("the {string} timer is not displayed")
	public void the_timer_is_not_displayed(String string) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Given("step {int} has no cooking time")
	public void step_has_no_cooking_time(Integer int1) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Given("step {int} has a cooking time of {int} minute")
	public void step_has_a_cooking_time_of_minute(Integer int1, Integer int2) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Given("the timer of step {int} is running")
	public void the_timer_of_step_is_running(Integer int1) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Then("I see the {string} and {string} timers running")
	public void i_see_the_and_timers_running(String string, String string2) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@When("I tap the {string} timer")
	public void i_tap_the_timer(String string) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@When("the {string} timer reaches zero")
	public void the_timer_reaches_zero(String string) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
	
	@Then("the {string} timer shows {string}")
	public void the_timer_shows(String string, String string2) {
		// Write code here that turns the phrase above into concrete actions
		throw new io.cucumber.java.PendingException();
	}
}
