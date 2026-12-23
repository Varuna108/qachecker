-- V1__init.sql — qachecker: начальная схема (target, snapshot, checklist, cached steps, runs, results, llm profiles)

create table targets (
    id               bigint generated always as identity primary key,
    source_type      text        not null check (source_type in ('URL', 'HTML')),
    url              text,
    title            text,
    artifact_path    text,
    sha256           text        not null,
    scan_status      text        not null default 'NEW'
                           check (scan_status in ('NEW', 'SCANNED', 'FAILED')),
    last_scanned_at  timestamptz,
    created_at       timestamptz not null default now()
);

create index idx_targets_created_at on targets (created_at desc);
create index idx_targets_sha256 on targets (sha256);

create table snapshots (
    id              bigint generated always as identity primary key,
    target_id       bigint      not null references targets (id) on delete cascade,
    aria_tree       jsonb,
    viewport        text,
    screenshot_path text,
    captured_at     timestamptz not null default now()
);

create index idx_snapshots_target on snapshots (target_id, captured_at desc);

create table checklist_items (
    id              bigint generated always as identity primary key,
    target_id       bigint      not null references targets (id) on delete cascade,
    origin          text        not null check (origin in ('AUTO', 'AI', 'USER')),
    category        text        not null,
    title           text        not null,
    expected_result text,
    check_key       text,
    enabled         boolean     not null default true,
    sort_order      integer     not null default 0,
    created_at      timestamptz not null default now()
);

create index idx_checklist_target_sort on checklist_items (target_id, sort_order);

create table cached_steps (
    id                bigint generated always as identity primary key,
    checklist_item_id bigint      not null references checklist_items (id) on delete cascade,
    step_order        integer     not null,
    action_type       text        not null,
    locator           text,
    input_value       text,
    assertion         jsonb,
    updated_at        timestamptz not null default now()
);

create index idx_cached_steps_item on cached_steps (checklist_item_id, step_order);

create table test_runs (
    id          bigint generated always as identity primary key,
    target_id   bigint      not null references targets (id) on delete cascade,
    status      text        not null check (status in ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED', 'INTERRUPTED', 'CANCELLED')),
    mode        text        not null check (mode in ('AUTO', 'REPLAY', 'AI', 'MIXED')),
    started_at  timestamptz,
    finished_at timestamptz,
    summary     jsonb
);

create index idx_runs_target on test_runs (target_id, started_at desc);

create table step_results (
    id                bigint generated always as identity primary key,
    run_id            bigint      not null references test_runs (id) on delete cascade,
    checklist_item_id bigint      references checklist_items (id) on delete set null,
    status            text        not null check (status in ('PENDING', 'PASS', 'FAIL', 'ERROR', 'SKIPPED', 'CANCELLED')),
    executor          text        not null check (executor in ('AUTO', 'REPLAY', 'AI')),
    duration_ms       integer,
    console_errors    jsonb,
    network_errors    jsonb,
    screenshot_before text,
    screenshot_after  text,
    details           text,
    sort_order        integer     not null default 0
);

create index idx_step_results_run on step_results (run_id, sort_order);
create index idx_step_results_item on step_results (checklist_item_id);

create table llm_profiles (
    id          bigint generated always as identity primary key,
    name        text                        not null,
    base_url    text                        not null,
    model       text,
    api_key     text,
    timeout_sec integer                     not null default 60,
    max_tokens  integer                     not null default 4096,
    is_active   boolean                     not null default false
);