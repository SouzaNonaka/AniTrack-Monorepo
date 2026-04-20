create table if not exists notifications (
  id uuid primary key,
  user_id uuid not null references users(id),
  external_media_id bigint not null,
  media_type varchar(10) not null,
  notification_type varchar(20) not null,
  progress_number integer not null,
  message varchar(500) not null,
  read_at timestamptz,
  created_at timestamptz not null default now()
);

create unique index if not exists uq_notification_dedupe
on notifications(user_id, external_media_id, notification_type, progress_number);

create index if not exists ix_notification_user_unread
on notifications(user_id, read_at, created_at desc);
