create table if not exists episode_reviews (
  id uuid primary key,
  user_id uuid not null references users(id),
  external_media_id bigint not null,
  episode_number integer not null,
  score smallint not null check (score between 1 and 10),
  content text not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists uq_episode_review
on episode_reviews(user_id, external_media_id, episode_number);

create index if not exists ix_episode_review_top
on episode_reviews(external_media_id, episode_number, score desc);
