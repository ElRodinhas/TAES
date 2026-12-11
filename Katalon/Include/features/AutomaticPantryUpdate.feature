@browser @us-18 @automatic-pantry-update
Feature: Automatic Pantry Update
  As a user
  I want the system to automatically decrement or remove consumed ingredients from my inventory upon confirmation
  So that my stock stays up to date

  Background:
    Given the user is on the pantry page
    And the pantry has the following items:
      | name    | quantity | unit |
      | tomato  | 3        | un   |
      | onion   | 1        | un   |
      | chicken | 500      | g    |

  @AC1
  Scenario: Decrement quantities upon recipe consumption
    When the user confirms the consumption of a recipe that uses:
      | name    | quantity |
      | tomato  | 2        |
      | chicken | 200      |
    Then the pantry should have the following quantities:
      | name    | quantity |
      | tomato  | 1        |
      | onion   | 1        |
      | chicken | 300      |

  @AC2
  Scenario: Remove items when quantity reaches zero
    When the user confirms the consumption of a recipe that uses:
      | name  | quantity |
      | onion | 1        |
    Then the item "onion" should be removed from the pantry

  @AC3
  Scenario: Handle fractional quantities correctly
    Given the pantry has an item "milk" with quantity 1.5
    When the user confirms the consumption of a recipe that uses:
      | name | quantity |
      | milk | 0.5      |
    Then the pantry should have an item "milk" with quantity 1

  @AC4
  Scenario: Alert when consumption exceeds available stock
    When the user confirms the consumption of a recipe that uses:
      | name   | quantity |
      | tomato | 5        |
    Then the system should display a warning message "Not enough stock for tomato"
    And the item "tomato" should be removed from the pantry