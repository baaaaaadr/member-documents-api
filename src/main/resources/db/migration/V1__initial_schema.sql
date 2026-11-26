-- Members of the association. Emails are stored lower-cased by the application.
create table members (
    id            bigint generated always as identity primary key,
    email         varchar(254) not null,
    full_name     varchar(200) not null,
    password_hash varchar(200) not null,
    role          varchar(20)  not null check (role in ('MEMBER', 'ADMIN')),
    created_at    timestamptz  not null
);
create unique index members_email_uk on members (lower(email));

-- One paid membership per member and year, each with its own receipt number.
create table memberships (
    id              bigint generated always as identity primary key,
    member_id       bigint      not null references members (id),
    membership_year int         not null check (membership_year between 2000 and 2100),
    amount_cents    int         not null check (amount_cents > 0),
    paid_at         timestamptz not null,
    receipt_number  varchar(20) not null unique,
    unique (member_id, membership_year)
);
create index memberships_member_idx on memberships (member_id);

-- Gap-free receipt numbering, one counter row per year.
create table receipt_counters (
    counter_year int primary key,
    last_value   int not null
);

create table events (
    id         bigint generated always as identity primary key,
    title      varchar(200) not null,
    starts_at  timestamptz  not null,
    location   varchar(200) not null,
    capacity   int          not null check (capacity > 0),
    created_at timestamptz  not null
);

-- A seat at an event; checkin_code is the secret carried by the QR ticket.
create table registrations (
    id            bigint generated always as identity primary key,
    event_id      bigint      not null references events (id),
    member_id     bigint      not null references members (id),
    checkin_code  uuid        not null unique,
    registered_at timestamptz not null,
    checked_in_at timestamptz,
    unique (event_id, member_id)
);
create index registrations_member_idx on registrations (member_id);
