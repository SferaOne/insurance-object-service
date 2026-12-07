create schema if not exists insurance_object;
create table insurance_object.insurance_object(
 id uuid primary key, object_type varchar(100) not null, status varchar(20) not null check(status in('ACTIVE','ANONYMIZED','MERGED','SUPERSEDED')),
 created_at timestamptz not null, updated_at timestamptz not null
);
create table insurance_object.object_attribute(
 id uuid primary key, object_id uuid not null references insurance_object.insurance_object(id), attribute_key varchar(150) not null,
 value jsonb not null, valid_from timestamptz not null, valid_to timestamptz, source varchar(100) not null
);
create unique index object_attribute_active_uq on insurance_object.object_attribute(object_id,attribute_key) where valid_to is null;
create table insurance_object.object_projection(
 object_id uuid primary key references insurance_object.insurance_object(id), object_type varchar(100) not null, status varchar(20) not null,
 document jsonb not null, version bigint not null, updated_at timestamptz not null
);
create table insurance_object.integration_request(
 request_id uuid primary key, object_id uuid not null references insurance_object.insurance_object(id), source_system varchar(100) not null, created_at timestamptz not null default now()
);
create table insurance_object.outbox_event(
 id uuid primary key, aggregate_id uuid not null, event_type varchar(100) not null, payload jsonb not null, created_at timestamptz not null default now(), published_at timestamptz
);
