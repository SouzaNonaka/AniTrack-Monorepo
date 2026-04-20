create table if not exists media_reviews (
  id uuid primary key,
  user_id uuid not null references users(id),
  external_media_id bigint not null,
  media_type varchar(10) not null,
  score smallint not null check (score between 1 and 10),
  title varchar(120),
  content text not null,
  contains_spoiler boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists uq_media_review
on media_reviews(user_id, external_media_id, media_type);

create index if not exists ix_media_review_ranking
on media_reviews(external_media_id, media_type, score desc);
