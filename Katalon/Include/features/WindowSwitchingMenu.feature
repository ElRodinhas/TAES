@us-25 @window-switching-menu
Feature: US-25 Window switching menu
  As a user
  I want to open a menu with all the windows
  So that I can move around the app easily

  # Windows means the six existing app pages. Profile management and backup
  # share index.html; recipe discovery and generation share recipes.html.
  # Expected UI contract (test-first):
  # - a button with data-testid="navigation-toggle" and aria-expanded;
  # - a collapsible container with data-testid="navigation-menu";
  # - one named link per page inside that container, using real local hrefs.
  # These controls do not exist yet. Do not substitute existing page links.
  Background:
    Given US-25 has a saved active household and shared device data

  Scenario Outline: Every app page offers the complete window switching menu
    Given I am on the US-25 page "<page>"
    Then the US-25 menu is closed
    When I open the US-25 menu
    Then the US-25 menu lists all app windows
    And the US-25 saved device data is unchanged

    Examples:
      | page               |
      | index.html         |
      | pantry.html        |
      | scan.html          |
      | recipes.html       |
      | saved-recipes.html |
      | shopping-list.html |

  Scenario Outline: Menu links open the selected window and allow further navigation
    Given I am on the US-25 page "<source>"
    When I open the US-25 menu
    And I choose the US-25 menu window "<destination>"
    Then the US-25 page "<destination>" is displayed
    And the US-25 menu is closed
    When I open the US-25 menu
    Then the US-25 menu lists all app windows
    And the US-25 saved device data is unchanged

    Examples:
      | source             | destination        |
      | index.html         | pantry.html        |
      | pantry.html        | scan.html          |
      | scan.html          | recipes.html       |
      | recipes.html       | saved-recipes.html |
      | saved-recipes.html | shopping-list.html |
      | shopping-list.html | index.html         |

  Scenario: Closing and reopening the menu does not navigate away
    Given I am on the US-25 page "pantry.html"
    When I open the US-25 menu
    And I close the US-25 menu with its toggle
    Then the US-25 menu is closed
    And the US-25 page "pantry.html" is displayed
    When I open the US-25 menu
    Then the US-25 menu lists all app windows
    And the US-25 saved device data is unchanged

  Scenario: The menu remains usable on a narrow phone screen
    Given the US-25 browser viewport is 360 by 640
    And I am on the US-25 page "pantry.html"
    When I open the US-25 menu
    Then the US-25 menu lists all app windows
    And every US-25 menu link fits within the phone width
    When I choose the US-25 menu window "shopping-list.html"
    Then the US-25 page "shopping-list.html" is displayed
    And the US-25 saved device data is unchanged

  Scenario: Navigation still works after reloading a destination
    Given I am on the US-25 page "pantry.html"
    When I open the US-25 menu
    And I choose the US-25 menu window "shopping-list.html"
    And I reload the US-25 page
    Then the US-25 page "shopping-list.html" is displayed
    And the US-25 menu is closed
    When I open the US-25 menu
    And I choose the US-25 menu window "pantry.html"
    Then the US-25 page "pantry.html" is displayed
    And the US-25 saved device data is unchanged
