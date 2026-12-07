@us10
Feature: Settings & Data Portability
  As a user
  I want to manage my profile preferences and my application data
  So that the app reflects my needs and I can back up or restore my information

  Scenario: Change the diet preference of a profile
    Given I have set up the profile "Maria" with the diet "Vegetarian"
    When I open the settings page
    And I open the profile "Maria"
    And I select the diet "Vegan"
    And I save the profile changes
    Then the profile "Maria" has the diet "Vegan" instead of "Vegetarian"

  Scenario: Change the allergies of a profile
    Given I have set up the profile "Maria" with the allergy "Eggs"
    When I open the settings page
    And I open the profile "Maria"
    And I select the allergy "Milk"
    And I save the profile changes
    Then the profile "Maria" has the allergies "Eggs" and "Milk"

  Scenario: Delete a profile
    Given I have completed the onboarding with the profile "Maria"
    And the additional profile "João" exists
    When I open the settings page
    And I open the profile "João"
    And I request deletion of the open profile
    And I confirm the deletion
    Then the profile "João" is not displayed
    And the profile "Maria" is displayed

  Scenario: Delete the only profile resets the application
    Given I have completed the onboarding with the profile "Maria"
    And I have pantry items and recipes stored
    When I open the settings page
    And I open the profile "Maria"
    And I request deletion of the open profile
    And I confirm the deletion
    Then I see the initial welcome screen
    And all application data is deleted

  Scenario: Export all application data
    Given I have completed the onboarding with the profile "Maria"
    And I have pantry items and recipes stored
    When I open the settings page
    And I export the application data
    Then I see the export confirmation "Data exported successfully"
    And a JSON export file contains the stored pantry items, recipes and profiles

  Scenario: Import a valid backup file
    Given I have completed the onboarding with the profile "Maria"
    And I have a valid backup with "Milk", "Fettuccine Alfredo" and the profile "Sofia"
    When I open the settings page
    And I import the backup file
    Then "Milk" is displayed in the pantry without an import conflict
    And "Fettuccine Alfredo" is displayed in the recipe book
    And "Sofia" is displayed in Settings

  Scenario: Overwrite existing data during import
    Given I have completed the onboarding
    And the pantry contains "Eggs"
    And I have a valid JSON backup file whose pantry contains only "Milk"
    When I open the settings page
    And I import the backup file
    And I choose to overwrite the existing data
    Then "Milk" is displayed in the pantry
    And "Eggs" is not displayed in the pantry

  Scenario: Merge a backup with existing data during import
    Given I have completed the onboarding with the profile "Maria"
    And I have "Milk" and "Eggs" in the pantry and a backup with matching Milk and a different Eggs expiration date
    When I open the settings page
    And I import the backup file
    And I choose to merge the backup with the existing data
    Then I see the import summary with "Milk" marked as "combined" and "Eggs" marked as "separate"
    When I close the import summary
    Then "Milk" is displayed in the pantry with the quantity "2"
    And two "Eggs" batches are displayed with their respective expiration dates
