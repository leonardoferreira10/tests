Feature: Recipe Discovery

As a user
I want to search for recipes that fit my profile preferences
So that I only see meals I can and want to eat

Scenario: Search recipes for the active profile

Given I have completed the onboarding
	When I open the recipe discovery page
	And I tap the search recipes button
	Then I see a list of matching recipes
	And I close the AUT

Scenario: Show missing ingredients and pantry overlap

Given I have completed the onboarding
	And the pantry contains "Fettuccine"
	When I search for recipes
	And I open the recipe "Fettuccine Alfredo"
	Then I see the available ingredients
	And I see the missing ingredients
	And I see the ingredient overlap percentage
	And I close the AUT

Scenario: Hide recipes that do not fit a vegan profile

Given the active profile is "Vegan"
	When I search for recipes
	Then I do not see recipes containing animal products
	And I close the AUT

Scenario: Hide recipes with an ingredient the profile is allergic to

Given the active profile is allergic to "Peanuts"
	When I search for recipes
	And I type "peanut" in the recipe search field
	Then I do not see any recipe
	And I close the AUT

Scenario: Hide recipes with an excluded ingredient

Given the active profile excludes "Mushrooms"
	When I search for recipes
	And I type "mushroom" in the recipe search field
	Then I do not see any recipe
	And I close the AUT

Scenario: Pantry items do not change the search results

Given I have completed the onboarding
	And I have searched for recipes
	When I add "Milk" expiring within 48 hours to the pantry
	And I search for recipes
	Then I see the same recipes as before
	And I close the AUT