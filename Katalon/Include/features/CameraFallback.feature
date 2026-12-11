@browser @us-08 @camera-fallback
Feature: Camera Fallback Options
  As a user
  I want an alternative if the camera doesn't work
  So that I can still add items to my pantry

  Background:
    # The page marker must exist; visible fallback controls are checked in the following steps.
    Given the user opens the camera fallback scanner page

  @AC1
  Scenario: Camera permission denied shows upload and manual options
    When the user forces the fallback mode
    Then the camera area should be hidden
    And the fallback area should be visible
    And the upload and manual options should be displayed

  @AC2
  Scenario: Add item through image upload
    When the user forces the fallback mode
    And uploads a barcode image file
    Then the item form should open with the barcode filled from the image

  @AC3
  Scenario: Add item through manual entry
    When the user forces the fallback mode
    And the user enters a valid barcode manually "5449000000996"
    Then the item form should be auto-filled with product details


