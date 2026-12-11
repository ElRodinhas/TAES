@browser @us-12 @consumption-summary
Feature: Consumption Summary
  As a user
  I want to view a summary of the ingredients consumed after finishing a recipe
  So that I can confirm or fine-tune the actual amounts used

  @AC1 @AC2 @AC3 @AC4
  Scenario: Review, adjust, and confirm consumed ingredients after preparing a recipe
    Given I have a saved recipe "Omelete Simples" requiring "4" "unidade" of "Ovos" and "5" "g" of "Sal"
    And my pantry has "6" "unidade" of "Ovos" and "100" "g" of "Sal"
    When I open the saved recipes page and expand "Omelete Simples"
    And I mark the recipe as prepared
    Then the consumption summary should be displayed with "2" ingredients
    When I adjust the consumed quantity of "Ovos" to "2"
    And I confirm the final consumed amounts
    Then the pantry stock for "Ovos" should be "4"
    And the pantry stock for "Sal" should be "95"