@android @hybrid
Feature: My Demo WebView screen

  Background:
    Given the WebView address screen is open

  Scenario: An invalid address shows an error
    When I enter the address "not a url" and tap Go
    Then the address error is "Please provide a correct https url."

  # example.com asks not to be used for testing; this site is made for automation practice
  @smoke
  Scenario: A valid address loads in the WebView
    When I load the address "https://the-internet.herokuapp.com"
    Then the web page has the title "The Internet" and the heading "Welcome to the-internet"
    And the app header is usable again
