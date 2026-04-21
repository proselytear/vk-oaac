create table if not exists dashboard_cards (
    id varchar(64) primary key,
    title varchar(128) not null,
    owner_name varchar(64) not null,
    risk_level varchar(32) not null,
    service_tier varchar(32) not null,
    updated_at timestamptz not null default current_timestamp
);

insert into dashboard_cards (id, title, owner_name, risk_level, service_tier, updated_at)
values
    ('dash-001', 'Revenue pulse', 'alice', 'gold', 'tier-1', current_timestamp - interval '2 minutes'),
    ('dash-002', 'Checkout burn rate', 'bob', 'silver', 'tier-1', current_timestamp - interval '5 minutes'),
    ('dash-003', 'Partner sync queue', 'carol', 'bronze', 'tier-2', current_timestamp - interval '8 minutes')
on conflict (id) do nothing;

