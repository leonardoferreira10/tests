Feature: Cook Mode
  As a user
  I want to follow cooking instructions step by step
  So that I can focus on preparing the meal

  Scenario: Start Cook Mode
    Given I am viewing a recipe
    When I tap the Cook Mode button "Start Cooking"
    Then Cook Mode opens
    And I see the first cooking step
    And I close the AUT

  Scenario: Navigate to the next step
    Given Cook Mode is active on step 1
    Then the "Previous Step" button is not displayed
    When I tap the Cook Mode button "Next Step"
    Then I see step 2 of the recipe
    And I close the AUT

  Scenario: Return to the previous step
    Given Cook Mode is active on step 2
    When I tap the Cook Mode button "Previous Step"
    Then I see step 1 of the recipe
    And I close the AUT

  Scenario: Display only the ingredients relevant to the current step
    Given Cook Mode is active on step 1
    And step 2 requires "Butter" and "Garlic"
    When I navigate to step 2
    Then only "Butter" and "Garlic" are highlighted
    And I close the AUT

  Scenario: Start, pause and stop the timer of a step
    Given Cook Mode is active on step 1
    And step 1 has a cooking time of 10 minutes
    When I tap the Cook Mode button "Start Timer"
    Then a 10 minute timer is running on step 1
    When I tap the Cook Mode button "Pause Timer"
    Then the "Fettuccine" timer is paused
    When I tap the Cook Mode button "Stop Timer"
    Then the "Fettuccine" timer is not displayed
    And the "Start Timer" button is displayed
    And I close the AUT

  Scenario: Follow several timers while moving between steps
    Given Cook Mode is active on step 1
    And step 2 has no cooking time
    And step 3 has a cooking time of 1 minute
    And the timer of step 1 is running
    When I navigate to step 2
    Then the "Start Timer" button is not displayed
    When I navigate to step 3
    And I tap the Cook Mode button "Start Timer"
    Then I see the "Fettuccine" and "Parmesan" timers running
    When I tap the "Fettuccine" timer
    Then I see step 1 of the recipe
    When the "Parmesan" timer reaches zero
    Then the "Parmesan" timer shows "Time's up"
    And I close the AUT

  Scenario: Complete the recipe on the last step
    Given Cook Mode is active on the last step
    Then the "Next Step" button is not displayed
    And the "Finish Cooking" button is displayed
    When I tap the Cook Mode button "Finish Cooking"
    Then Cook Mode shows the message "Recipe completed"
    And I close the AUT