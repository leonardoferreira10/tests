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
	// Steps 1 and 3 have a time, so Cook Mode offers a timer there. A timer is named after the first
	// ingredient of its step, so step 3 does not mention the fettuccine: its timer is "Parmesan".
	private static final List<String> INSTRUCTIONS = [
		'Cook the fettuccine for 10 minutes.',
		'Melt the butter and stir in the garlic.',
		'Stir in the parmesan and let it rest for 1 minute.',
	]
	private static final Map<String, String> BUTTONS = [
		'Start Cooking' : 'button_Start cooking',
		'Previous Step' : 'button_Previous step',
		'Next Step'     : 'button_Next step',
		'Finish Cooking': 'button_Finish cooking',
		'Start Timer'   : 'button_Start timer',
		'Pause Timer'   : 'button_Pause timer',
		'Stop Timer'    : 'button_Stop timer',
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
		// The step list only shows the ingredients of the current step, each one marked as highlighted.
		List<String> highlighted = WebUI.findWebElements(object('li_Step ingredient'), TIMEOUT)
				.findAll { WebElement ingredient ->
					ingredient.isDisplayed() && ingredient.getAttribute('data-highlighted') == 'true'
				}
				.collect { WebElement ingredient -> ingredient.getAttribute('data-ingredient-name') }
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

	// Timers --------------------------------------------------------------------

	@Given('step {int} has a cooking time of {int} minute(s)')
	def verifyCookingTime(int stepNumber, int minutes) {
		String instruction = INSTRUCTIONS[stepNumber - 1]
		assert instruction.contains("${minutes} minute") :
			"Step ${stepNumber} of the test recipe does not take ${minutes} minute(s)"
	}

	@Given('step {int} has no cooking time')
	def verifyNoCookingTime(int stepNumber) {
		assert cookingMinutes(stepNumber) == 0 : "Step ${stepNumber} of the test recipe has a cooking time"
	}

	@Given('the timer of step {int} is running')
	def startTimerOnStep(int stepNumber) {
		navigateToStep(stepNumber)
		tapCookModeButton('Start Timer')
		verifyTimerRunning(cookingMinutes(stepNumber), stepNumber)
	}

	@When('I tap the {string} timer')
	def tapTimer(String name) {
		TestObject chip = timerChip(name)
		assert WebUI.waitForElementClickable(chip, TIMEOUT) : "The ${name} timer is not clickable"
		WebUI.click(chip)
	}

	// Waiting for the real minutes would make the test slow, so the browser clock jumps ahead instead.
	// Cook Mode reads the time with Date.now() and checks its timers every 250 ms.
	@When('the {string} timer reaches zero')
	def finishTimer(String name) {
		verifyTimerState(name, 'running')
		int secondsLeft = clockSeconds(WebUI.getText(timerChip(name)))
		WebUI.executeJavaScript('''
			const shift = arguments[0]
			const now = Date.now.bind(Date)
			Date.now = () => now() + shift
		''', [(secondsLeft + 1) * 1000])
		assert WebUI.waitForElementAttributeValue(timerChip(name), 'data-state', 'done', TIMEOUT) :
			"The ${name} timer did not reach zero"
	}

	@Then('a {int} minute timer is running on step {int}')
	def verifyTimerRunning(int minutes, int stepNumber) {
		verifyStep(stepNumber)
		TestObject timer = object('div_Step timer')
		assert WebUI.waitForElementVisible(timer, TIMEOUT) : "No timer is shown on step ${stepNumber}"
		assert WebUI.waitForElementAttributeValue(timer, 'data-state', 'running', TIMEOUT) :
			"The timer of step ${stepNumber} is not running"
		// The timer started a moment ago, so a few seconds may already have gone.
		int secondsLeft = clockSeconds(WebUI.getText(object('p_Timer remaining')))
		assert secondsLeft <= minutes * 60 && secondsLeft >= minutes * 60 - 10 :
			"The timer of step ${stepNumber} has ${secondsLeft} seconds left instead of ${minutes} minute(s)"
	}

	@Then('the {string} timer is paused')
	def verifyTimerPaused(String name) {
		verifyTimerState(name, 'paused')
	}

	@Then('the {string} timer is not displayed')
	def verifyTimerHidden(String name) {
		assert WebUI.waitForElementNotPresent(timerChip(name), TIMEOUT) : "The ${name} timer is still displayed"
	}

	@Then('I see the {string} and {string} timers running')
	def verifyTimersRunning(String first, String second) {
		[first, second].each { String name -> verifyTimerState(name, 'running') }
	}

	@Then('the {string} timer shows {string}')
	def verifyTimerText(String name, String expectedText) {
		TestObject chip = timerChip(name)
		assert WebUI.waitForElementVisible(chip, TIMEOUT) : "The ${name} timer is not displayed"
		WebUI.verifyEqual(WebUI.getText(chip), "${name} ${expectedText}".toString())
	}

	// The chip of a timer is named after the first ingredient of its step, so the name gives the step.
	private static TestObject timerChip(String name) {
		Integer stepNumber = (1..INSTRUCTIONS.size()).find { int step ->
			cookingMinutes(step) > 0 && INSTRUCTIONS[step - 1].toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))
		}
		assert stepNumber : "No step of the test recipe has a timer for ${name}"
		return findTestObject('Page_CookMode/button_Timer chip of step', [('stepNumber'): stepNumber])
	}

	private static void verifyTimerState(String name, String state) {
		TestObject chip = timerChip(name)
		assert WebUI.waitForElementVisible(chip, TIMEOUT) : "The ${name} timer is not displayed"
		assert WebUI.getText(chip).startsWith(name) : "The timer is not named ${name}"
		assert WebUI.waitForElementAttributeValue(chip, 'data-state', state, TIMEOUT) : "The ${name} timer is not ${state}"
	}

	// Minutes in a step of the test recipe ("for 10 minutes" gives 10), or 0 when it has no time.
	private static int cookingMinutes(int stepNumber) {
		def time = INSTRUCTIONS[stepNumber - 1] =~ /(\d+) minutes?/
		return time.find() ? time.group(1).toInteger() : 0
	}

	// Seconds of the time at the end of a text: "9:58" and "Parmesan 0:58" give 598 and 58.
	private static int clockSeconds(String text) {
		def clock = text =~ /(\d+(?::\d{2})+)\s*$/
		assert clock.find() : "No time is shown in '${text}'"
		return clock.group(1).split(':').inject(0) { int total, String part -> total * 60 + part.toInteger() }
	}
}
