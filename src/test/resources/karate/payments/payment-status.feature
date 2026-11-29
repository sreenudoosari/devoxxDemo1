Feature: Payment status endpoint — functional scenarios

  Background:
    * url baseUrl

  Scenario: A completed payment is returned with HTTP 200
    Given path 'api', 'payments', 'PAY-001', 'status'
    When method GET
    Then status 200
    And match response ==
    """
    {
      reference: 'PAY-001',
      amount:    125.50,
      currency:  'EUR',
      status:    'COMPLETED',
      createdAt: '#string'
    }
    """

  Scenario: A pending payment is returned with HTTP 200
    Given path 'api', 'payments', 'PAY-002', 'status'
    When method GET
    Then status 200
    And match response.reference == 'PAY-002'
    And match response.status    == 'PENDING'
    And match response.amount    == 49.99
    And match response.currency  == 'EUR'

  Scenario: A failed payment is returned with HTTP 200
    Given path 'api', 'payments', 'PAY-003', 'status'
    When method GET
    Then status 200
    And match response.reference == 'PAY-003'
    And match response.status    == 'FAILED'
    And match response.currency  == 'USD'

  Scenario: An unknown payment reference returns HTTP 404 with a Problem Detail body
    Given path 'api', 'payments', 'PAY-DOES-NOT-EXIST', 'status'
    When method GET
    Then status 404
    And match response ==
    """
    {
      title:  'Not Found',
      status: 404,
      detail: '#regex .*PAY-DOES-NOT-EXIST.*'
    }
    """

  Scenario Outline: Known reference <ref> returns status <expectedStatus>
    Given path 'api', 'payments', '<ref>', 'status'
    When method GET
    Then status 200
    And match response.status == '<expectedStatus>'

    Examples:
      | ref     | expectedStatus |
      | PAY-001 | COMPLETED      |
      | PAY-002 | PENDING        |
      | PAY-003 | FAILED         |
