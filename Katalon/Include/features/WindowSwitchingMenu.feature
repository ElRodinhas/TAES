@us-25 @window-switching-menu
Feature: US-25 Window switching menu
  As a user
  I want to open a menu with all the windows
  So that I can move around the app easily

  Background:
    Given the app has a saved active household and shared device data

  @menu-availability
  Scenario Outline: Every app page offers the complete window switching menu
    Given I am on the app page "<page>"
    Then the window switching menu is closed
    When I open the window switching menu
    Then the window switching menu lists all app windows
    And the saved device data is unchanged

    Examples:
      | page               |
      | index.html         |
      | pantry.html        |
      | scan.html          |
      | recipes.html       |
      | saved-recipes.html |
      | shopping-list.html |

  @navigation
  Scenario Outline: Menu links open the selected window and allow further navigation
    Given I am on the app page "<source>"
    When I open the window switching menu
    And I choose the window "<destination>" from the menu
    Then the app page "<destination>" is displayed
    And the window switching menu is closed
    When I open the window switching menu
    Then the window switching menu lists all app windows
    And the saved device data is unchanged

    Examples:
      | source             | destination        |
      | index.html         | pantry.html        |
      | pantry.html        | scan.html          |
      | scan.html          | recipes.html       |
      | recipes.html       | saved-recipes.html |
      | saved-recipes.html | shopping-list.html |
      | shopping-list.html | index.html         |

  @toggle-state
  Scenario: Closing and reopening the menu does not navigate away
    Given I am on the app page "pantry.html"
    When I open the window switching menu
    And I close the window switching menu with its toggle
    Then the window switching menu is closed
    And the app page "pantry.html" is displayed
    When I open the window switching menu
    Then the window switching menu lists all app windows
    And the saved device data is unchanged

  @responsive
  Scenario: The menu remains usable on a narrow phone screen
    Given the browser viewport is 360 by 640
    And I am on the app page "pantry.html"
    When I open the window switching menu
    Then the window switching menu lists all app windows
    And every window switching menu link fits within the phone width
    When I choose the window "shopping-list.html" from the menu
    Then the app page "shopping-list.html" is displayed
    And the saved device data is unchanged

  @reload-persistence
  Scenario: Navigation still works after reloading a destination
    Given I am on the app page "pantry.html"
    When I open the window switching menu
    And I choose the window "shopping-list.html" from the menu
    And I reload the current app page
    Then the app page "shopping-list.html" is displayed
    And the window switching menu is closed
    When I open the window switching menu
    And I choose the window "pantry.html" from the menu
    Then the app page "pantry.html" is displayed
    And the saved device data is unchanged