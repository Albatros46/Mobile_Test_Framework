@known-bug
Feature: Known defects of My Demo App 2.3.0
  # Each scenario pins the defective behaviour and turns red when the app is fixed; then it must change.

  Background:
    Given the My Demo catalog is shown

  # On Android, tapping any card but the first crashes the app in ProductCatalogFragment
  @android
  Scenario: MDA-03 tapping a card other than the first makes the app leave the foreground
    When I tap the catalog card "Sauce Labs Backpack (green)"
    Then the My Demo app is no longer in the foreground

  # On iOS, the price label carries the accessibility label "Product Price" instead of the amount
  @ios
  Scenario: MDA-04 the catalog price label is not the amount
    Then the label of the first catalog price is "Product Price"
