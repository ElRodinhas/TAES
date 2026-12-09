# language: en
Feature: Edit and Delete Collections
  As a user
  I want to edit or delete my recipe collections
  So that I can keep my organization up to date

  Background:
    Given the user is on the saved recipes page for editing
    And there is a collection named "Carnes"

  Scenario: Edit a collection name
    When the user edits the collection "Carnes" to "Carnes e Peixes"
    Then the new collection "Carnes e Peixes" should appear in the list
    And the collection "Carnes" should no longer exist

  Scenario: Delete a collection
    When the user deletes the collection "Carnes"
    Then the collection "Carnes" should no longer exist
    And the recipes should not be filtered by any collection