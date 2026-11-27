@android
Feature: My Demo login
  # Android only: the iOS login flow was never verified
  # The credentials are the public demo account that My Demo App prints on its own login screen

  Background:
    Given the login screen is open

  @smoke
  Scenario: A valid user logs in
    When I log in with username "bod@example.com" and password "10203040"
    Then I am logged in

  Scenario Outline: A login that is refused shows a message
    When I log in with username "<username>" and password "<password>"
    Then the message "<message>" is shown

    Examples:
      | username          | password | message                              |
      |                   | 10203040 | Username is required                 |
      | bod@example.com   |          | Enter Password                       |
      | alice@example.com | 10203040 | Sorry this user has been locked out. |
