@us-16 @step-by-step-cook-mode
Feature: Step-by-step Cook Mode
  As a user cooking a meal
  I want to view instructions sequentially
  So that I can focus on one step at a time

  # Cook mode supports recipes with one or more steps on all supported screen sizes.
  # The four-step sample below is test data for navigation and ingredient changes,
  # not a minimum recipe length.

  @AC1
  Scenario: Cook mode opens at the first step and prevents moving before it
    Given cook mode uses a saved sample recipe containing four steps
    When the user starts cook mode
    Then cook mode shows only step 1 of 4
    And the cook mode previous control is disabled
    And the cook mode next control is enabled

  @AC1
  Scenario: Cook mode moves sequentially forwards and backwards without wrapping
    Given cook mode uses a saved sample recipe containing four steps
    When the user starts cook mode
    And the user selects the cook mode next control
    Then cook mode shows only step 2 of 4
    When the user selects the cook mode next control
    Then cook mode shows only step 3 of 4
    When the user selects the cook mode next control
    Then cook mode shows only step 4 of 4
    And the cook mode next control is disabled
    When the user selects the cook mode previous control
    Then cook mode shows only step 3 of 4
    When the user selects the cook mode previous control
    Then cook mode shows only step 2 of 4
    When the user selects the cook mode previous control
    Then cook mode shows only step 1 of 4
    And the cook mode previous control is disabled

  @AC2
  Scenario: Cook mode highlights only the active step ingredients and their measurements
    Given cook mode uses a saved sample recipe containing four steps
    When the user starts cook mode
    Then cook mode highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 200      | g    |
      | Azeite | 10       | ml   |
    When the user selects the cook mode next control
    Then cook mode shows only step 2 of 4
    And cook mode highlights exactly these ingredients and measurements:
      | name  | quantity | unit |
      | Arroz | 150      | g    |
      | Água  | 300      | ml   |

  @AC2 @partial-quantities
  Scenario: Cook mode updates partial quantities and restores highlights when returning
    Given cook mode uses a saved sample recipe containing four steps
    When the user starts cook mode
    And the user selects the cook mode next control
    And the user selects the cook mode next control
    Then cook mode shows only step 3 of 4
    And cook mode highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 100      | g    |
    When the user selects the cook mode previous control
    Then cook mode shows only step 2 of 4
    And cook mode highlights exactly these ingredients and measurements:
      | name  | quantity | unit |
      | Arroz | 150      | g    |
      | Água  | 300      | ml   |

  @AC2 @no-ingredients
  Scenario: Cook mode clears ingredient highlights for a step requiring no ingredients
    Given cook mode uses a saved sample recipe containing four steps
    When the user starts cook mode
    And the user selects the cook mode next control
    And the user selects the cook mode next control
    And the user selects the cook mode next control
    Then cook mode shows only step 4 of 4
    And cook mode has no highlighted ingredients

  @single-step
  Scenario: Cook mode supports a recipe containing just one step
    Given cook mode uses a saved sample recipe containing one step
    When the user starts cook mode
    Then cook mode shows only step 1 of 1
    And the cook mode previous control is disabled
    And the cook mode next control is disabled
    And cook mode highlights exactly these ingredients and measurements:
      | name   | quantity | unit |
      | Tomate | 300      | g    |

  @responsive
  Scenario: Cook mode keeps instructions and navigation within the phone width
    Given cook mode uses a saved sample recipe containing four steps
    And the cook mode viewport is phone sized
    When the user starts cook mode
    Then cook mode shows only step 1 of 4
    And the cook mode instruction and navigation fit within the phone width
    When the user selects the cook mode next control
    Then cook mode shows only step 2 of 4
    And the cook mode instruction and navigation fit within the phone width