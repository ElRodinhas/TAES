@browser @us-14 @track-recipe-preparation
Feature: Track recipe preparation
  As a user
  I want to see how many times I have cooked a saved recipe
  So that I can track my meal history

  @AC1 @AC2
  Scenario: Display initial preparation counter and increment when marked as prepared
    Given a saved recipe "Arroz de Tomate" with 0 preparations exists
    When the user opens the saved recipe details for "Arroz de Tomate"
    Then the preparation counter should display "Preparada: 0 vezes"
    When the user marks the recipe as prepared
    Then the preparation counter should display "Preparada: 1 vez"
    When the user marks the recipe as prepared
    Then the preparation counter should display "Preparada: 2 vezes"

  @AC1 @AC2
  Scenario: Preparation counter persists across page reloads
    Given a saved recipe "Sopa de Legumes" with 3 preparations exists
    When the user reloads the saved recipes page and opens "Sopa de Legumes"
    Then the preparation counter should display "Preparada: 3 vezes"