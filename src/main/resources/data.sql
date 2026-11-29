INSERT INTO payments (reference, amount, currency, status, created_at) VALUES
    ('PAY-001', 125.50, 'EUR', 'COMPLETED', CURRENT_TIMESTAMP),
    ('PAY-002',  49.99, 'EUR', 'PENDING',   CURRENT_TIMESTAMP),
    ('PAY-003', 980.00, 'USD', 'FAILED',    CURRENT_TIMESTAMP);
