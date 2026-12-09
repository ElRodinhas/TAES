@step-by-step-cook-mode @US-16
Feature: US-16 Step-by-step Cook Mode
  As a user cooking a meal
  I want to view instructions sequentially
  So that I can focus on one step at a time

  Cook mode supports recipes with one or more steps on all supported screen sizes.
  The four-step sample below is test data for navigation and ingredient changes,
  not a minimum recipe length.

  Scenario: US-16 opens at the first step and prevents moving before it
    Given US-16 uses a saved sample recipe containing four steps
    When the user starts US-16 cook mode
    Then US-16 shows only step 1 of 4
    And the US-16 previous control is disabled
    And the US-16 next control is enabled

  Scenario: US-16 moves sequentially forwards and backwards without wrapping
    Given US-16 uses a saved sample recipe containing four steps
    When the user starts US-16 cook mode
    And the user selects the US-16 next control
    Then US-16 shows only step 2 of 4
    When the user selects the US-16 next control
    Then US-16 shows only step 3 of 4
    When the user selects the US-16 next control
    Then US-16 shows only step 4 of 4
    And the US-16 next control is disabled
    When the user selects the US-16 previous control
    Then US-16 shows only step 3 of 4
    When the user selects the US-16 previous control
    Then US-16 shows only step 2 of 4
    When the user selects the US-16 previous control
    Then US-16 shows only step 1 of 4
    And the US-16 previous control is disabled

  Scenario: US-16 highlights only the active step ingredients and their measurements
    Given US-16 uses a saved sample recipe containing four steps
    When the user starts US-16 cook mode
    Then US-16 highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 200      | g    |
      | Azeite | 10       | ml   |
    When the user selects the US-16 next control
    Then US-16 shows only step 2 of 4
    And US-16 highlights exactly these ingredients and measurements:
      | name  | quantity | unit |
      | Arroz | 150      | g    |
      | Água  | 300      | ml   |

  Scenario: US-16 updates partial quantities and restores highlights when returning
    Given US-16 uses a saved sample recipe containing four steps
    When the user starts US-16 cook mode
    And the user selects the US-16 next control
    And the user selects the US-16 next control
    Then US-16 shows only step 3 of 4
    And US-16 highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 100      | g    |
    When the user selects the US-16 previous control
    Then US-16 shows only step 2 of 4
    And US-16 highlights exactly these ingredients and measurements:
      | name  | quantity | unit |
      | Arroz | 150      | g    |
      | Água  | 300      | ml   |

  Scenario: US-16 clears ingredient highlights for a step requiring no ingredients
    Given US-16 uses a saved sample recipe containing four steps
    When the user starts US-16 cook mode
    And the user selects the US-16 next control
    And the user selects the US-16 next control
    And the user selects the US-16 next control
    Then US-16 shows only step 4 of 4
    And US-16 has no highlighted ingredients

  Scenario: US-16 supports a recipe containing just one step
    Given US-16 uses a saved sample recipe containing one step
    When the user starts US-16 cook mode
    Then US-16 shows only step 1 of 1
    And the US-16 previous control is disabled
    And the US-16 next control is disabled
    And US-16 highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 300      | g    |

  Scenario: US-16 keeps instructions and navigation within the phone width
    Given US-16 uses a saved sample recipe containing four steps
    And the US-16 viewport is phone sized
    When the user starts US-16 cook mode
    Then US-16 shows only step 1 of 4
    And the US-16 instruction and navigation fit within the phone width
    When the user selects the US-16 next control
    Then US-16 shows only step 2 of 4
    And the US-16 instruction and navigation fit within the phone width
