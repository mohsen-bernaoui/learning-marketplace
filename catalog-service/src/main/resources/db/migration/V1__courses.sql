-- MariaDB. utf8mb4 so titles and lesson text keep any language and emoji.
create table course (
    id          bigint       not null auto_increment primary key,
    owner_id    varchar(64)  not null,
    owner_name  varchar(120) not null,
    title       varchar(120) not null,
    summary     varchar(600) not null,
    price_cents integer      not null check (price_cents between 0 and 100000),
    published   boolean      not null default false,
    index course_owner (owner_id)
) default charset = utf8mb4;

create table lesson (
    id        bigint       not null auto_increment primary key,
    course_id bigint       not null,
    position  integer      not null,
    title     varchar(120) not null,
    content   text         not null,
    unique (course_id, position),
    foreign key (course_id) references course (id) on delete cascade
) default charset = utf8mb4;
