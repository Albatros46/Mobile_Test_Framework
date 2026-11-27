@android @hybrid @wikipedia
Feature: Wikipedia article in a WebView

  Background:
    Given the Wikipedia app is open

  Scenario: A link inside the article continues in the native preview
    When I open the deep link "https://en.wikipedia.org/wiki/Appium"
    Then the article "Appium" is shown
    When I follow the link "Node.js" inside the article
    And I read the article from the preview
    Then the article "Node.js" is shown
    And the native controls still work
