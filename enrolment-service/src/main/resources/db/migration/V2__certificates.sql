alter table enrolment add column student_name varchar(120);
alter table enrolment add column completed_at timestamptz;
alter table enrolment add column certificate_code varchar(32) unique;
