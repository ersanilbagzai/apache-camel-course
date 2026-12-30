create table if not exists orders (
    id       varchar(20) primary key,
    customer varchar(100) not null,
    country  varchar(2) not null,
    amount   numeric(10,2) not null,
    status   varchar(10) not null default 'NEW'
);
alter table orders add column if not exists price numeric(10,2);
