create table advisors (
    id uuid primary key,
    name varchar(255) not null,
    email varchar(255) not null unique,
    password_hash varchar(255) not null,
    created_at timestamptz not null
);

create table clients (
    id uuid primary key,
    advisor_id uuid not null references advisors(id),
    name varchar(255) not null,
    email varchar(255) not null,
    country varchar(255) not null,
    age integer not null,
    investment_horizon varchar(50) not null,
    liquidity_needs varchar(50) not null,
    income_stability varchar(50) not null,
    risk_tolerance varchar(50) not null,
    investment_objective varchar(50) not null,
    risk_score integer not null,
    risk_category varchar(50) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create index idx_clients_advisor_id on clients(advisor_id);

create table target_allocations (
    id uuid primary key,
    client_id uuid not null references clients(id) on delete cascade,
    asset_class varchar(50) not null,
    percentage numeric(6, 2) not null,
    updated_at timestamptz not null,
    constraint uk_target_allocation_client_asset unique (client_id, asset_class)
);

create index idx_target_allocations_client_id on target_allocations(client_id);

create table holdings (
    id uuid primary key,
    client_id uuid not null references clients(id) on delete cascade,
    symbol varchar(50) not null,
    name varchar(255) not null,
    asset_class varchar(50) not null,
    market_value numeric(19, 2) not null,
    currency varchar(3) not null,
    created_at timestamptz not null
);

create index idx_holdings_client_id on holdings(client_id);

create table transactions (
    id uuid primary key,
    client_id uuid not null references clients(id) on delete cascade,
    type varchar(50) not null,
    symbol varchar(50),
    asset_class varchar(50),
    amount numeric(19, 2) not null,
    currency varchar(3) not null,
    description varchar(1000),
    reversal_of uuid references transactions(id),
    created_by uuid not null references advisors(id),
    created_at timestamptz not null
);

create index idx_transactions_client_id_created_at on transactions(client_id, created_at desc);

create table audit_logs (
    id uuid primary key,
    action_type varchar(100) not null,
    advisor_id uuid not null,
    client_id uuid,
    timestamp timestamptz not null,
    summary varchar(1000) not null
);

create index idx_audit_logs_advisor_client on audit_logs(advisor_id, client_id);
