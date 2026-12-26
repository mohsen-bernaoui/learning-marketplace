create table enrolment (
    id           uuid primary key,
    student_id   varchar(64)  not null,
    course_id    bigint       not null,
    course_title varchar(120) not null,
    price_cents  integer      not null,
    lesson_count integer      not null,
    active       boolean      not null,
    created_at   timestamptz  not null,
    unique (student_id, course_id)
);

create table completed_lesson (
    enrolment_id uuid   not null references enrolment on delete cascade,
    lesson_id    bigint not null,
    primary key (enrolment_id, lesson_id)
);
