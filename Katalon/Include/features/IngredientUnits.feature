@browser @ingredient-units
Feature: Explicit units for pantry and shopping-list quantities
  As a user
  I want to choose a unit wherever I enter an ingredient quantity
  So that amounts retain their meaning when saved, edited or transferred

  # Unit values: un (units), g, kg, ml, l, tsp (teaspoons), tbsp (tablespoons).
  # Existing records without a unit mean un. No automatic unit conversion is required.
  # Spoon labels must distinguish teaspoons from tablespoons in the Portuguese UI.

  Background:
    Given the units test starts with empty lists and an active household

  @create
  Scenario Outline: Add and reload an ingredient with a chosen unit
    Given the units test opens the "<destination>" entry form
    Then the units entry selector offers all supported units and defaults to "un"
    When the units test enters "Ingrediente" with quantity "<quantity>" and unit "<unit>"
    And the units test saves the entry
    Then the units test finds exactly 1 "Ingrediente" record with quantity "<quantity>" and unit "<unit>"
    When the units test reloads the list
    Then the units list displays "Ingrediente" with quantity "<quantity>" and unit "<unit>"

    Examples:
      | destination   | quantity | unit |
      | pantry        | 3        | un   |
      | pantry        | 250      | g    |
      | pantry        | 0.5      | kg   |
      | pantry        | 125      | ml   |
      | pantry        | 1.5      | l    |
      | pantry        | 0.5      | tsp  |
      | pantry        | 1.5      | tbsp |
      | shopping list | 3        | un   |
      | shopping list | 250      | g    |
      | shopping list | 0.5      | kg   |
      | shopping list | 125      | ml   |
      | shopping list | 1.5      | l    |
      | shopping list | 0.5      | tsp  |
      | shopping list | 1.5      | tbsp |

  @edit
  Scenario Outline: Edit both quantity and unit
    Given the units test seeds "<destination>" with "Farinha", quantity "500" and unit "g"
    When the units test edits the ingredient to quantity "0.75" and unit "kg"
    Then the units test finds exactly 1 "Farinha" record with quantity "0.75" and unit "kg"
    When the units test reloads the list
    Then the units list displays "Farinha" with quantity "0.75" and unit "kg"

    Examples:
      | destination   |
      | pantry        |
      | shopping list |

  @validation
  Scenario Outline: Reject empty, zero or negative measured quantities
    Given the units test opens the "<destination>" entry form
    When the units test enters "Ingrediente" with quantity "<quantity>" and unit "kg"
    And the units test saves the entry
    Then the units test rejects the entry without changing either list

    Examples:
      | destination   | quantity |
      | pantry        |          |
      | pantry        | 0        |
      | pantry        | -0.5     |
      | shopping list |          |
      | shopping list | 0        |
      | shopping list | -0.5     |

  @legacy-units
  Scenario Outline: Existing items without a unit remain usable as units
    Given the units test seeds "<destination>" with "Ovos", quantity "6" and no unit
    Then the units list displays "Ovos" with quantity "6" and unit "un"
    When the units test edits the ingredient to quantity "4" and unit "un"
    Then the units test finds exactly 1 "Ovos" record with quantity "4" and unit "un"

    Examples:
      | destination   |
      | pantry        |
      | shopping list |

  @transfer
  Scenario Outline: Preserve or change the unit when transferring purchased ingredients
    Given the units test seeds "shopping list" with "Farinha", quantity "0.5" and unit "kg"
    When the units test opens the transfer of the purchased ingredient
    Then the units transfer starts with quantity "0.5" and unit "kg"
    When the units test transfers quantity "<quantity>" and unit "<unit>"
    Then the units test pantry contains "Farinha" with quantity "<quantity>" and unit "<unit>"
    And the units test shopping list is empty
    When the units test opens the pantry list
    Then the units list displays "Farinha" with quantity "<quantity>" and unit "<unit>"

    Examples:
      | quantity | unit |
      | 0.5      | kg   |
      | 500      | g    |

  @stock-aggregation
  Scenario Outline: Never add together stock amounts with different units
    Given the units test seeds "pantry" with "Farinha", quantity "500" and unit "g"
    When the units test adds more flour via "<source>" with quantity "0.5" and unit "kg"
    Then the units test finds exactly 2 flour records keeping "500" "g" and "0.5" "kg" separate

    Examples:
      | source   |
      | entry    |
      | transfer |

  @stock-aggregation
  Scenario Outline: Adding stock with the same unit retains its meaning
    Given the units test seeds "pantry" with "Farinha", quantity "0.5" and unit "kg"
    When the units test adds more flour via "<source>" with quantity "0.25" and unit "kg"
    Then the units test finds exactly 1 "Farinha" record with quantity "0.75" and unit "kg"

    Examples:
      | source   |
      | entry    |
      | transfer |
