Feature: Meal Completion and Pantry Depletion
  As a user
  I want my pantry inventory to be updated after cooking
  So that my stock always reflects actual consumption

  Scenario: Complete a recipe and update stock
    Given the pantry contains "Eggs" with quantity "12"
    And Cook Mode is active on the last step of a recipe that uses "2" "Eggs"
    When I finish cooking the recipe
    Then the pantry item "Eggs" has quantity "10"
    And I close the AUT

  Scenario: Remove depleted ingredients from the pantry
    Given the pantry contains "Milk" with quantity "250 ml"
    And Cook Mode is active on the last step of a recipe that uses "250 ml" of "Milk"
    When I finish cooking the recipe
    Then "Milk" is no longer displayed in the pantry
    And I close the AUT

  Scenario: Update stock for multiple ingredients
    Given the pantry contains "Eggs" with quantity "12"
    And the pantry contains "Butter" with quantity "200 g"
    And Cook Mode is active on the last step of a recipe that uses "2" "Eggs" and "50 g" of "Butter"
    When I finish cooking the recipe
    Then the pantry item "Eggs" has quantity "10"
    And the pantry item "Butter" has quantity "150 g"
    And I close the AUT

  Scenario: Show options for an ingredient missing from the pantry
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I finish cooking the recipe
    Then I see that "Garlic" is missing from the pantry
    And I see the "Add to Shopping List" option
    And I see the "Back to recipe" option
    And I close the AUT

  Scenario: Add a missing ingredient to the shopping list
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I finish cooking the recipe
    And I tap the "Add to Shopping List" option
    Then "Garlic" is displayed in the shopping list
    And "Garlic" is not displayed in the pantry
    And I close the AUT

  Scenario: Leave without adding the missing ingredient
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I finish cooking the recipe
    And I tap the "Back to recipe" option
    Then "Garlic" is not displayed in the shopping list
    And "Garlic" is not displayed in the pantry
    And I close the AUT

  Scenario: Add all missing ingredients to the shopping list
    Given the pantry does not contain "Garlic"
    And the pantry does not contain "Chives"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic" and "1 bunch" of "Chives"
    When I finish cooking the recipe
    And I tap the "Add all" option
    Then "Garlic" is displayed in the shopping list
    And "Chives" is displayed in the shopping list
    And I close the AUT

  Scenario: Adjust the amount used after cooking
    Given the pantry contains "Flour" with quantity "1 kg"
    And Cook Mode is active on the last step of a recipe that uses "1 cup" of "Flour"
    When I finish cooking the recipe
    Then I see that "1 cup" of "Flour" was estimated as "0.139 kg"
    When I change the amount of "Flour" used to "1.5"
    Then I see the error "You only had 1 kg."
    When I change the amount of "Flour" used to "0.15"
    Then the pantry item "Flour" has quantity "0.85 kg"
    And I close the AUT
