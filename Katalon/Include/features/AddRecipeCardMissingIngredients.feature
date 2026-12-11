@browser @us-23 @recipe-card-missing-ingredients
Feature: Add missing ingredients directly from discovery cards
  As a user
  I want to push missing ingredients directly from recipe discovery cards to my shopping list with a single click
  So that I can easily acquire everything required for a dish

  Background:
    Given discovery has a pantry containing Tomato and fixed recipe results
    And the discovery shopping list contains:
      | name | quantity | unit | checked |

  @AC1 @AC2
  Scenario: Discovery cards identify missing ingredients and offer one transfer button
    When I search the discovery catalogue
    Then the discovery card "Tomato rice" shows missing ingredients "Onion, Rice"
    And the discovery card "Tomato soup" shows missing ingredients "Carrot"
    And each discovery card has one add-missing button
    And the discovery shopping list contains exactly:
      | name | quantity | unit | checked |

  @AC3
  Scenario: One click transfers only the selected recipe's missing ingredients
    When I search the discovery catalogue
    And I click add missing once on the discovery card "Tomato rice"
    Then the discovery shopping list contains exactly:
      | name  | quantity | unit | checked |
      | Onion | 2        | un   | false   |
      | Rice  | 200      | g    | false   |
    And the discovery pantry is unchanged
    When I open the shopping list view
    Then the shopping list view shows exactly "Onion, Rice"
    When I reload the shopping list view
    Then the shopping list view shows exactly "Onion, Rice"

  @AC4
  Scenario Outline: Existing shopping items are preserved without duplicates
    Given the discovery shopping list contains:
      | name           | quantity | unit | checked   |
      | <existingName> | 5        | un   | <checked> |
      | Bread          | 1        | un   | false     |
    When I search the discovery catalogue
    And I click add missing once on the discovery card "Tomato rice"
    Then the discovery shopping list contains exactly:
      | name           | quantity | unit | checked   |
      | <existingName> | 5        | un   | <checked> |
      | Bread          | 1        | un   | false     |
      | Rice           | 200      | g    | false     |

    Examples:
      | existingName | checked |
      | Onion        | false   |
      | ONION        | false   |
      | onion        | true    |

  @AC4
  Scenario: Repeating the action does not duplicate transferred ingredients
    When I search the discovery catalogue
    And I click add missing once on the discovery card "Tomato rice"
    And I click add missing once on the discovery card "Tomato rice"
    Then the discovery shopping list contains exactly:
      | name  | quantity | unit | checked |
      | Onion | 2        | un   | false   |
      | Rice  | 200      | g    | false   |

  @AC3
  Scenario: A different card transfers its own missing ingredients
    When I search the discovery catalogue
    And I click add missing once on the discovery card "Tomato soup"
    Then the discovery shopping list contains exactly:
      | name   | quantity | unit | checked |
      | Carrot | 1        | un   | false   |

  @AC1 @no-missing
  Scenario: A recipe with nothing missing leaves the shopping list unchanged
    Given the discovery shopping list contains:
      | name  | quantity | unit | checked |
      | Bread | 1        | un   | false   |
    When I search the discovery catalogue
    Then the discovery card "Fresh tomato" shows nothing missing
    When I click add missing once on the discovery card "Fresh tomato"
    Then the discovery shopping list contains exactly:
      | name  | quantity | unit | checked |
      | Bread | 1        | un   | false   |