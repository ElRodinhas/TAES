@browser @us-10 @dietary-filtering
Feature: Dietary Filtering for Recipe Suggestions
  As a user with dietary needs
  I want unsuitable recipes hidden
  So that I only see safe options

  Background:
    Given the dietary recipe search page is open

  @AC1
  Scenario: Recipe containing an allergen is hidden
    Given the active profile has allergy "Milk"
    And the pantry contains "pasta, tomato, cheese"
    And the recipe catalogue returns tomato pasta and a recipe containing "cheese"
    When the user searches for recipes
    Then only the recipe "Tomato Pasta" should be displayed

  @AC2
  Scenario: Non-vegan recipe is hidden for a vegan profile
    Given the active profile has dietary lifestyle "vegan"
    And the pantry contains "pasta, tomato, cheese, egg"
    And the recipe catalogue returns tomato pasta and a recipe containing "egg"
    When the user searches for recipes
    Then only the recipe "Tomato Pasta" should be displayed

  @AC3
  Scenario: Recipe with an excluded ingredient is hidden
    Given the active profile excludes the ingredient "garlic"
    And the pantry contains "pasta, tomato, garlic"
    And the recipe catalogue returns tomato pasta and a recipe containing "garlic"
    When the user searches for recipes
    Then only the recipe "Tomato Pasta" should be displayed
