-- V2__findings_and_snapshots.sql — qachecker: таблица находок аудита,
-- расширение снапшотов и целей, уникальные ограничения

-- --- находки аудита (правило → снапшот) ---
create table audit_findings (
    id              bigint  generated always as identity primary key,
    snapshot_id     bigint      not null references snapshots (id) on delete cascade,
    rule_key        text        not null,
    severity        text        not null check (severity in ('ERROR', 'WARNING', 'INFO')),
    category        text        not null,
    title           text        not null,
    message         text,
    evidence        jsonb,
    truncated_count integer     not null default 0
);

create index idx_audit_findings_snapshot on audit_findings (snapshot_id);
create index idx_audit_findings_rule on audit_findings (rule_key);

-- --- снапшоты: mobile-скриншот, финальный URL, метрики, консоль/сеть ---
alter table snapshots
    add column mobile_screenshot_path text,
    add column mobile_viewport        text,
    add column final_url              text,
    add column duration_ms            integer,
    add column page_title             text,
    add column console_entries        jsonb,
    add column network_entries        jsonb;

-- --- цели: время последней попытки и текст ошибки ---
alter table targets
    add column last_attempt_at timestamptz,
    add column last_error      text;

-- дедупликация по sha256 перед уникальным ограничением (оставляем самую раннюю цель)
delete from targets
where id not in (select min(id) from targets group by sha256);

drop index idx_targets_sha256;
alter table targets add constraint targets_sha256_key unique (sha256);

-- одновременно активный только один LLM-профиль
create unique index uq_llm_profiles_active on llm_profiles (is_active) where is_active = true;