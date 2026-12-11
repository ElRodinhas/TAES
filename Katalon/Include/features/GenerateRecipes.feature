@browser @us-15 @generate-recipes
Feature: Generate recipes with AI
  As a user,
  I want to generate original recipes from leftover ingredients,
  So that I can find meals when catalog searches are insufficient.

  @AC1 @AC2 @AC3
  Scenario: Generate a structured Portuguese recipe respecting household profile and portions
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the recipe service returns a structured recipe
    Then the catalogue search appears before AI generation
    When I select pantry tomatoes and enter leftover rice
    And I request a recipe for 3 portions
    Then the generation request includes both ingredients and the profile restrictions
    And a Portuguese recipe shows times, 3 portions, measurements and numbered steps

  @AC1
  Scenario: Save a generated recipe and access it offline in the recipe book
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the recipe service returns a structured recipe
    When I select pantry tomatoes and enter leftover rice
    And I request a recipe for 2 portions
    And I save the generated recipe and reload
    And I open the saved recipes page
    Then the saved recipe is still available without contacting the recipe service

  @AC1 @AC3
  Scenario: Ask permission before suggesting missing ingredients
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the recipe service cannot use only the supplied ingredients
    When I select pantry tomatoes and enter leftover rice
    And I request a recipe for 2 portions
    Then the generator asks permission to suggest missing ingredients
    When I allow missing ingredients
    Then the recipe marks the missing ingredients

  @AC3
  Scenario: Handle recipe service errors without losing selected ingredients
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the recipe service fails with "503"
    When I select pantry tomatoes and enter leftover rice
    And I request a recipe for 2 portions
    Then the generator shows an error and preserves my ingredients

  @AC3
  Scenario: Prevent generation without household profile or ingredients
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the generator has no household profile
    When I request a recipe for 2 portions
    Then the generator shows an error without calling the service

  @AC1
  Scenario: Report storage errors when saving a generated recipe fails
    Given the generator has an active vegan profile for 2 portions and pantry tomatoes
    And the recipe service returns a structured recipe
    When I select pantry tomatoes and enter leftover rice
    And I request a recipe for 2 portions
    And recipe saving is unavailable on this device
    And I save the generated recipe
    Then the generator reports that the recipe could not be saved

  @AC1 @AC2
  Scenario: Browse, search and expand saved recipes
    Given the device has several saved recipes
    Then saved recipe details are collapsed initially
    When I search saved recipes for "Sopa"
    Then only the saved recipe "Sopa de legumes" is listed
    When I expand the saved recipe
    Then the saved ingredients and numbered instructions are visible
    When I search saved recipes for "Bacalhau"
    Then a no matching saved recipes message is visible

  @AC1
  Scenario: Display empty state when no recipes are saved
    Given I open the saved recipes page with no saved recipes
    Then an empty saved recipes message is visible