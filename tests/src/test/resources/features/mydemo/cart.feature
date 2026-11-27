@android @ios
Feature: My Demo cart

  Background:
    Given the My Demo catalog is shown
    And I open the first product

  @smoke
  Scenario: Adding the first product puts it in the cart
    When I add the product to the cart
    And I open the cart
    Then the cart contains the first product
    And the cart shows "1 Items"

  Scenario: Two of the same product make two items
    When I increase the quantity
    And I add the product to the cart
    And I open the cart
    Then the cart contains the first product
    And the cart shows "2 Items"

  Scenario: Removing the only product empties the cart
    When I add the product to the cart
    And I open the cart
    And I remove the product from the cart
    Then the cart is empty
