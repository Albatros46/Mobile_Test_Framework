Feature: My Demo product page

  Background:
    Given the My Demo catalog is shown

  @android @ios
  Scenario: The product page shows the name from the catalog
    When I open the first product
    Then the product page shows the name of the first product

  @android @ios
  Scenario: Plus raises the quantity
    When I open the first product
    And I increase the quantity
    Then the quantity is 2

  @android @ios
  Scenario: Minus lowers the quantity again
    When I open the first product
    And I increase the quantity
    And I increase the quantity
    And I decrease the quantity
    Then the quantity is 2

  # iOS shows no catalog price (MDA-04, see known-bugs.feature), so this one is Android only
  @android
  Scenario: The product page shows the price from the catalog
    When I note the price of the first product and open it
    Then the product page shows the noted price
