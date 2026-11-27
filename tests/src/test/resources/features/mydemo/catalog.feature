@android @ios
Feature: My Demo catalog

  Background:
    Given the My Demo catalog is shown

  @smoke
  Scenario: The catalog lists more than one product
    Then the catalog lists more than one product

  Scenario: The first product is the Sauce Labs Backpack
    Then the first product name starts with "Sauce Labs Backpack"
