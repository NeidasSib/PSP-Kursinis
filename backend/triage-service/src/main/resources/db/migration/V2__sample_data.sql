-- Two sample clients (tenants). IDs: 1 = Acme Software, 2 = Globex Apps.
INSERT INTO tenants (name) VALUES ('Acme Software');
INSERT INTO tenants (name) VALUES ('Globex Apps');

-- Already triaged sample comments. IDs 1-3 belong to tenant 1, IDs 4-5 to tenant 2.
INSERT INTO comments (tenant_id, text, created_at, triage_status) VALUES
    (1, 'Checkout page shows error 500 when I pay by card.', CURRENT_TIMESTAMP, 'TICKET_CREATED'),
    (1, 'Great app, love it!', CURRENT_TIMESTAMP, 'NO_TICKET'),
    (1, 'Please add an export to CSV button.', CURRENT_TIMESTAMP, 'TICKET_CREATED'),
    (2, 'I was charged twice for my subscription this month.', CURRENT_TIMESTAMP, 'TICKET_CREATED'),
    (2, 'Thanks for the quick support yesterday.', CURRENT_TIMESTAMP, 'NO_TICKET');

-- Tickets: IDs 1-2 belong to tenant 1, ID 3 to tenant 2.
INSERT INTO tickets (tenant_id, comment_id, title, category, priority, summary, created_at) VALUES
    (1, 1, 'Card payment fails at checkout', 'BUG', 'HIGH', 'Checkout returns error 500 when paying by card.', CURRENT_TIMESTAMP),
    (1, 3, 'Add CSV export', 'FEATURE', 'LOW', 'User asks for a button to export data to CSV.', CURRENT_TIMESTAMP),
    (2, 4, 'Subscription charged twice', 'BILLING', 'HIGH', 'User was billed twice for the same monthly subscription.', CURRENT_TIMESTAMP);
