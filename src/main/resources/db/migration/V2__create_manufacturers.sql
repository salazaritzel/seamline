-- Manufacturer directory: profiles, capabilities, and certifications.
-- Enum-backed columns (product_type, material, type) store the Java enum name as text.

create table manufacturers (
    id                 bigint generated always as identity primary key,
    name               text        not null,
    description        text,
    website            text,
    country_code       text        not null,  -- ISO 3166-1 alpha-2, e.g. 'PT'
    city               text        not null,
    nearest_port       text,                  -- used by Phase 4 disruption risk
    min_order_quantity integer,
    owner_account_id   bigint,                -- Phase 2: the factory account that manages this profile
    external_source    text,                  -- Phase 4: imports
    external_id        text,
    created_at         timestamptz not null default now(),
    updated_at         timestamptz not null default now(),
    constraint manufacturers_country_code_format check (country_code ~ '^[A-Z]{2}$'),
    constraint manufacturers_min_order_quantity_positive check (min_order_quantity > 0),
    constraint manufacturers_external_ref_unique unique (external_source, external_id)
);

create index manufacturers_country_code_idx on manufacturers (country_code);
create index manufacturers_min_order_quantity_idx on manufacturers (min_order_quantity);

-- What a manufacturer makes, e.g. KNITWEAR. One row per manufacturer and product type.
create table manufacturer_product_types (
    id              bigint generated always as identity primary key,
    manufacturer_id bigint      not null references manufacturers (id) on delete cascade,
    product_type    text        not null,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    constraint manufacturer_product_types_unique unique (manufacturer_id, product_type)
);

-- The unique constraint's index also serves lookups by manufacturer_id.
create index manufacturer_product_types_product_type_idx on manufacturer_product_types (product_type);

-- What a manufacturer works with, e.g. LINEN. One row per manufacturer and material.
create table manufacturer_materials (
    id              bigint generated always as identity primary key,
    manufacturer_id bigint      not null references manufacturers (id) on delete cascade,
    material        text        not null,
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    constraint manufacturer_materials_unique unique (manufacturer_id, material)
);

create index manufacturer_materials_material_idx on manufacturer_materials (material);

create table certifications (
    id                 bigint generated always as identity primary key,
    manufacturer_id    bigint      not null references manufacturers (id) on delete cascade,
    type               text        not null,  -- e.g. GOTS, OEKO_TEX
    issuing_body       text        not null,
    certificate_number text,
    issued_on          date        not null,
    expires_on         date        not null,
    verified           boolean     not null default false,
    created_at         timestamptz not null default now(),
    updated_at         timestamptz not null default now(),
    constraint certifications_expires_after_issued check (expires_on > issued_on)
);

create index certifications_manufacturer_id_idx on certifications (manufacturer_id);
-- Search filters by type and "not expired", so both columns go in one index.
create index certifications_type_expires_on_idx on certifications (type, expires_on);
