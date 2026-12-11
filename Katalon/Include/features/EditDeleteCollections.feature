@browser @us-26 @edit-delete-collections
Feature: Edit and Delete Collections
  As a user
  I want to edit or delete my recipe collections
  So that I can keep my organization up to date

  Background:
    Given the user is on the saved recipes page for editing
    And there is a collection named "Carnes"

  @AC1 @AC3
  Scenario: Edit a collection name and reflect it in the list and filter
    Given the collection "Carnes" is selected as the active filter
    When the user edits the collection "Carnes" to "Carnes e Peixes"
    Then the new collection "Carnes e Peixes" should appear in the list
    And the collection "Carnes" should no longer exist
    And the active collection filter should be "Carnes e Peixes"

  @AC2 @AC4 @AC5
  Scenario: Delete an active collection without deleting its recipes
    Given there is a saved recipe "Arroz de tomate" inside the collection "Carnes"
    And the collection "Carnes" is selected as the active filter
    When the user deletes the collection "Carnes"
    Then the collection "Carnes" should no longer exist
    And the saved recipe "Arroz de tomate" should still exist in the saved recipes list
    And the recipes should not be filtered by any collection