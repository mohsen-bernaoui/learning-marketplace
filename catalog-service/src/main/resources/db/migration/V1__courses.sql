create table course (
    id          bigint generated always as identity primary key,
    owner_id    varchar(64)  not null,
    owner_name  varchar(120) not null,
    title       varchar(120) not null,
    summary     varchar(600) not null,
    price_cents integer      not null check (price_cents between 0 and 100000),
    published   boolean      not null default false
);

create table lesson (
    id        bigint generated always as identity primary key,
    course_id bigint       not null references course on delete cascade,
    position  integer      not null,
    title     varchar(120) not null,
    content   text         not null,
    unique (course_id, position)
);
