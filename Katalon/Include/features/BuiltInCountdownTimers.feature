@browser @us-17 @countdown-timers
Feature: Built-in countdown timers
  As a user
  I want to use timers for specific recipe steps
  So that I can accurately track cooking times

  @AC1
  Scenario: Start, pause, and reset a step countdown timer
    Given a saved recipe "Massa Al Dente" has a step "Cozer a massa durante 2 minutos."
    When the user opens the recipe details for "Massa Al Dente"
    Then the step timer should initially show "02:00"
    When the user starts the step timer
    And the step timer ticks down from "02:00"
    And the user pauses the step timer
    Then the step timer should show less than "02:00"
    When the user resets the step timer
    Then the step timer should show "02:00"

  @AC2
  Scenario: Display a visual alert when the step timer finishes
    Given a saved recipe "Ovo Escalfado" has a step "Escalfar o ovo durante 2 segundos."
    When the user opens the recipe details for "Ovo Escalfado"
    And the user starts the step timer
    And the step timer counts down to "00:00"
    Then the step timer should show "00:00"
    And a visual timer finished alert should be displayed