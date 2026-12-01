Feature: Settings & Data Portability
  As a user
  I want to manage my profile preferences and my application data
  So that the app reflects my needs and I can back up or restore my information

  Scenario: Change the diet preference of a profile
    Given I have completed the onboarding
    And the profile "Maria" starts with the diet "Vegetarian"
    When I open the settings page
    And I open the profile "Maria"
    And I select the diet "Vegan"
    And I tap the "Save" button
    Then the profile "Maria" has the diet "Vegan"
    And I close the AUT

  Scenario: Change the allergies of a profile
    Given I have completed the onboarding
    And the profile "Maria" has the allergy "Eggs"
    When I open the settings page
    And I open the profile "Maria"
    And I select the allergy "Milk"
    And I tap the "Save" button
    Then the profile "Maria" has the allergies "Eggs" and "Milk"
    And I close the AUT

  Scenario: Delete a profile
    Given I have completed the onboarding
    And the profiles "Maria" and "João" exist
    When I open the settings page
    And I open the profile "João"
    And I tap the "Delete Profile" button
    And I confirm the deletion
    Then the profile "João" is not displayed
    And the profile "Maria" is displayed
    And I close the AUT

  Scenario: Delete the only profile resets the application
    Given I have completed the onboarding
    And "Maria" is the only profile
    And I have pantry items and recipes stored
    When I open the settings page
    And I open the profile "Maria"
    And I tap the "Delete Profile" button
    And I confirm the deletion
    Then all application data is deleted
    And I see the onboarding screen
    And I close the AUT

  Scenario: Export all application data
    Given I have completed the onboarding
    And I have pantry items, recipes and profiles stored
    When I open the settings page
    And I tap the "Export Data" button
    Then a JSON export file is saved on the device
    And I see the message "Data exported successfully"
    And I close the AUT

  Scenario: Import a valid backup file
    Given I have completed the onboarding
    When I open the settings page
    And I tap the "Import Data" button
    And I select a valid JSON backup file
    Then the pantry items, recipes and profiles from the backup are displayed
    And I close the AUT

  Scenario: Overwrite existing data during import
    Given I have completed the onboarding
    And the pantry contains "Eggs"
    And I have a valid JSON backup file whose pantry contains only "Milk"
    When I open the settings page
    And I tap the "Import Data" button
    And I select the backup file
    And I tap the "Overwrite" option
    Then "Milk" is displayed in the pantry
    And "Eggs" is not displayed in the pantry
    And I close the AUT
