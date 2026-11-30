Feature: Meal Completion and Pantry Depletion
  As a user
  I want my pantry inventory to be updated after cooking
  So that my stock always reflects actual consumption

  Scenario: Complete a recipe and update stock
    Given the pantry contains "Eggs" with quantity "12"
    And Cook Mode is active on the last step of a recipe that uses "2" "Eggs"
    When I tap the "Finish Cooking" button
    Then the pantry item "Eggs" has quantity "10"
    And I close the AUT

  Scenario: Remove depleted ingredients from the pantry
    Given the pantry contains "Milk" with quantity "250 ml"
    And Cook Mode is active on the last step of a recipe that uses "250 ml" of "Milk"
    When I tap the "Finish Cooking" button
    Then "Milk" is no longer displayed in the pantry
    And I close the AUT

  Scenario: Update stock for multiple ingredients
    Given the pantry contains "Eggs" with quantity "12"
    And the pantry contains "Butter" with quantity "200 g"
    And Cook Mode is active on the last step of a recipe that uses "2" "Eggs" and "50 g" of "Butter"
    When I tap the "Finish Cooking" button
    Then the pantry item "Eggs" has quantity "10"
    And the pantry item "Butter" has quantity "150 g"
    And I close the AUT

  Scenario: Show options for an ingredient missing from the pantry
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I tap the "Finish Cooking" button
    Then I see that "Garlic" is missing from the pantry
    And I see the "Add to Shopping List" option
    And I see the "Continue" option
    And I close the AUT

  Scenario: Add a missing ingredient to the shopping list
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I tap the "Finish Cooking" button
    And I tap the "Add to Shopping List" option
    Then "Garlic" is displayed in the shopping list
    And "Garlic" is not displayed in the pantry
    And I close the AUT

  Scenario: Continue without adding the missing ingredient
    Given the pantry does not contain "Garlic"
    And Cook Mode is active on the last step of a recipe that uses "2" "Garlic"
    When I tap the "Finish Cooking" button
    And I tap the "Continue" option
    Then "Garlic" is not displayed in the shopping list
    And "Garlic" is not displayed in the pantry
    And I close the AUT
