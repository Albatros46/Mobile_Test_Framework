@android @deeplink @wikipedia
Feature: Wikipedia deep links

  Background:
    Given the Wikipedia app is open

  @smoke
  Scenario: A deep link opens the Appium article in the app
    When I open the deep link "https://en.wikipedia.org/wiki/Appium"
    Then the article "Appium" is shown
    And the app stays in the Wikipedia package
    And the article has a heading containing "Appium"

  Scenario: A second deep link opens its own article
    When I open the deep link "https://en.wikipedia.org/wiki/Appium"
    And I open the deep link "https://en.wikipedia.org/wiki/Selenium_(software)"
    Then the article "Selenium" is shown
    And the article is not titled "Appium"

  Scenario: A link to a foreign host is refused before it reaches the device
    Then opening the deep link "https://example.com" is refused
