-- SQL Server.
create table charge (
    id           bigint           identity primary key,
    reference    uniqueidentifier not null,
    student_id   varchar(64)      not null,
    amount_cents integer          not null check (amount_cents > 0),
    status       varchar(12)      not null,
    created_at   datetimeoffset(6) not null
);

-- The guarantee against paying twice: one charge per purchase may be pending or succeeded.
create unique index one_live_charge on charge (reference) where status <> 'DECLINED';
create index charge_student on charge (student_id);
