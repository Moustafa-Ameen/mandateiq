insert into advisors (id, name, email, password_hash, created_at)
values (
    '11111111-1111-1111-1111-111111111111',
    'Sample Advisor',
    'advisor@example.com',
    '$2a$10$7EqJtq98hPqEX7fNZaFWoOhiKkzjAnWRa7lYlryL69N6xX.7iWObK',
    now()
);

insert into clients (
    id, advisor_id, name, email, country, age, investment_horizon, liquidity_needs,
    income_stability, risk_tolerance, investment_objective, risk_score, risk_category,
    created_at, updated_at
) values (
    '22222222-2222-2222-2222-222222222222',
    '11111111-1111-1111-1111-111111111111',
    'Aisha Rahman',
    'aisha@example.com',
    'United Arab Emirates',
    42,
    'LONG',
    'MEDIUM',
    'HIGH',
    'HIGH',
    'CAPITAL_GROWTH',
    23,
    'AGGRESSIVE',
    now(),
    now()
);

insert into target_allocations (id, client_id, asset_class, percentage, updated_at) values
    ('33333333-3333-3333-3333-333333333301', '22222222-2222-2222-2222-222222222222', 'GLOBAL_EQUITY', 45.00, now()),
    ('33333333-3333-3333-3333-333333333302', '22222222-2222-2222-2222-222222222222', 'GCC_EQUITY', 20.00, now()),
    ('33333333-3333-3333-3333-333333333303', '22222222-2222-2222-2222-222222222222', 'BONDS', 15.00, now()),
    ('33333333-3333-3333-3333-333333333304', '22222222-2222-2222-2222-222222222222', 'CASH', 5.00, now()),
    ('33333333-3333-3333-3333-333333333305', '22222222-2222-2222-2222-222222222222', 'ALTERNATIVES', 10.00, now()),
    ('33333333-3333-3333-3333-333333333306', '22222222-2222-2222-2222-222222222222', 'REAL_ESTATE', 5.00, now());

insert into holdings (id, client_id, symbol, name, asset_class, market_value, currency, created_at) values
    ('44444444-4444-4444-4444-444444444401', '22222222-2222-2222-2222-222222222222', 'VT', 'Vanguard Total World Stock ETF', 'GLOBAL_EQUITY', 50000.00, 'USD', now()),
    ('44444444-4444-4444-4444-444444444402', '22222222-2222-2222-2222-222222222222', 'DFMGI', 'Dubai Financial Market Index Fund', 'GCC_EQUITY', 10000.00, 'USD', now()),
    ('44444444-4444-4444-4444-444444444403', '22222222-2222-2222-2222-222222222222', 'BND', 'Total Bond Market ETF', 'BONDS', 25000.00, 'USD', now()),
    ('44444444-4444-4444-4444-444444444404', '22222222-2222-2222-2222-222222222222', 'CASH', 'Cash Sweep', 'CASH', 15000.00, 'USD', now());
