@browser @us-09 @find-recipes
Feature: Recipe Discovery from Pantry
  As a user
  I want to see recipes based on my pantry stock
  So that I can cook with what I have

  Background:
    Given the user is on the recipes page

  @AC1 @AC2
  Scenario: Find recipes with available ingredients
    Given the user has products in the pantry
    When the user clicks the search recipes button
    Then the system should display recipe cards
    And the recipe cards should show the progress bar
    And the recipe card should separate in-stock and missing ingredients
  
  @empty-pantry
  Scenario: Handle empty pantry gracefully
    Given the user has an empty pantry
    When the user clicks the search recipes button
    Then the system should display an empty state message

  @AC3
  Scenario: Rank recipes with expiring items first
    Given the user has a product expiring soon in the pantry
    When the user clicks the search recipes button
    Then the first recipe card should show the expiry warning