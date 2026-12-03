Feature: Save and organize recipes
  As a user
  I want to bookmark and organize recipes into collections
  So that I can easily manage my favorite meals

  Background:
    Given the user is on the saved recipes page

  Scenario: Create a new collection
    When the user creates a collection named "Carnes"
    Then the collection "Carnes" should appear in the collections list

  Scenario: Assign a recipe to a collection
    Given the user creates a collection named "Carnes"      
    And  there is a saved recipe titled "Arroz de tomate"
    When the user assigns the recipe "Arroz de tomate" to the collection "Carnes"
    Then the recipe should be saved in the "Carnes" collection

  Scenario: Filter recipes by collection
    Given the user creates a collection named "Carnes"       
    And there is a saved recipe titled "Arroz de tomate"
    And the recipe is in the collection "Carnes"
    When the user selects the collection "Carnes" from the filter
    Then only recipes in the "Carnes" collection should be displayed