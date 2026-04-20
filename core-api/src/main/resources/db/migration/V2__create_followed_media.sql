create table if not exists followed_media (
  id uuid primary key,
  user_id uuid not null references users(id),
  external_media_id bigint not null,
  media_type varchar(10) not null,
  follow_status varchar(20) not null,
  active boolean not null default true,
  title_snapshot varchar(255),
  cover_image_url_snapshot varchar(500),
  last_known_episode integer,
  last_known_chapter integer,
  last_checked_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create unique index if not exists uq_follow_active
on followed_media(user_id, external_media_id, media_type)
where active = true;

create index if not exists ix_follow_user on followed_media(user_id);
create index if not exists ix_follow_media on followed_media(external_media_id, media_type);
