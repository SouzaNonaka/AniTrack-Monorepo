create table if not exists episode_progress (
  id uuid primary key,
  user_id uuid not null references users(id),
  external_media_id bigint not null,
  episode_number integer not null,
  watched_at timestamptz not null default now()
);

create unique index if not exists uq_episode_progress
on episode_progress(user_id, external_media_id, episode_number);

create index if not exists ix_episode_progress_user_media
on episode_progress(user_id, external_media_id);
