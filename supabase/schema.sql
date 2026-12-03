-- SOS — Student on Study: Supabase schema
-- Run once in the Supabase dashboard → SQL Editor → New query → paste → Run.
-- Safe to re-run: every statement is idempotent.
--
-- Model: every person is a row in `profiles` (linked 1:1 to auth.users). A helper is just a
-- profile with is_helper = true, so helpers and students can chat, request and reply as real users.

-- ---------------------------------------------------------------------------
-- Profiles
-- ---------------------------------------------------------------------------
create table if not exists public.profiles (
    id            uuid primary key references auth.users (id) on delete cascade,
    name          text not null default '',
    email         text not null default '',
    major         text not null default '',
    university    text not null default '',
    linkedin_url  text not null default '',
    balance       bigint not null default 250000 check (balance >= 0),
    -- Helper fields (Explore → Helper tab, helper profile)
    is_helper     boolean not null default false,
    skills        text[] not null default '{}',
    portfolio     text not null default '',
    last_seen_at  timestamptz not null default now(),
    created_at    timestamptz not null default now()
);

-- Creates the profile row when someone signs up. The app sends the name as user metadata.
create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    insert into public.profiles (id, name, email)
    values (new.id, coalesce(new.raw_user_meta_data ->> 'name', ''), coalesce(new.email, ''))
    on conflict (id) do nothing;
    return new;
end;
$$;

-- Only the trigger should run this; nobody can call it through the API.
revoke all on function public.handle_new_user() from public, anon, authenticated;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- ---------------------------------------------------------------------------
-- Requests (the CRUD module)
-- ---------------------------------------------------------------------------
create table if not exists public.requests (
    id               bigint generated always as identity primary key,
    user_id          uuid not null references public.profiles (id) on delete cascade,
    -- Set when the request was sent privately to one helper ("Chat Helper"); hidden from the feed.
    helper_id        uuid references public.profiles (id) on delete set null,
    title            text not null check (char_length(title) >= 5),
    details          text not null check (char_length(details) >= 10),
    tags             text[] not null default '{}',
    estimated_time   smallint not null default 0 check (estimated_time between 0 and 2),
    deadline         date not null,
    budget           bigint not null default 0 check (budget >= 0),
    attachment_name  text,
    image_path       text,   -- object path in the `request-images` storage bucket
    status           text not null default 'open' check (status in ('open', 'in_progress', 'done', 'cancelled')),
    created_at       timestamptz not null default now()
);
-- Answer flow (Accept Help -> To Do -> Submit Answer -> Verify / Revise -> Reward). helper_id doubles as
-- "the helper working on it": set when a request is sent privately, or when the author accepts a reply.
alter table public.requests add column if not exists answer        text;
alter table public.requests add column if not exists answer_link   text;
alter table public.requests add column if not exists revision_note text;
alter table public.requests add column if not exists submitted_at  timestamptz;
alter table public.requests drop constraint if exists requests_status_check;
alter table public.requests add constraint requests_status_check
    check (status in ('open', 'in_progress', 'submitted', 'done', 'cancelled'));
create index if not exists requests_user_idx on public.requests (user_id);
create index if not exists requests_helper_idx on public.requests (helper_id);
create index if not exists requests_feed_idx on public.requests (created_at desc) where helper_id is null;

-- Keeps requests about study help. Same word list as ContentFilter.kt in the app; this copy stops
-- anyone who writes to the API directly. Whole words only, so "judi" is caught but "judicial" is not.
create or replace function public.check_request_content()
returns trigger language plpgsql set search_path = public as $$
declare
    word text;
begin
    foreach word in array array[
        'joki', 'bocoran soal', 'kunci jawaban ujian', 'gantikan ujian', 'kerjakan ujian',
        'judi', 'slot gacor', 'togel', 'taruhan', 'casino',
        'narkoba', 'sabu', 'bokep', 'porn',
        'bangsat', 'kontol', 'memek', 'fuck', 'shit'
    ] loop
        if new.title ~* ('(^|[^[:alnum:]])' || word || '([^[:alnum:]]|$)')
           or new.details ~* ('(^|[^[:alnum:]])' || word || '([^[:alnum:]]|$)') then
            raise exception '"%" is not allowed. SOS is for study help only', word
                using errcode = 'check_violation';
        end if;
    end loop;
    return new;
end;
$$;

revoke all on function public.check_request_content() from public, anon, authenticated;

drop trigger if exists requests_content_check on public.requests;
create trigger requests_content_check
    before insert or update of title, details on public.requests
    for each row execute function public.check_request_content();

-- ---------------------------------------------------------------------------
-- Replies on a request
-- ---------------------------------------------------------------------------
create table if not exists public.replies (
    id          bigint generated always as identity primary key,
    request_id  bigint not null references public.requests (id) on delete cascade,
    author_id   uuid not null references public.profiles (id) on delete cascade,
    message     text not null check (char_length(message) > 0),
    link        text,
    created_at  timestamptz not null default now()
);
create index if not exists replies_request_idx on public.replies (request_id);

-- ---------------------------------------------------------------------------
-- Chat messages between two profiles
-- ---------------------------------------------------------------------------
create table if not exists public.messages (
    id               bigint generated always as identity primary key,
    sender_id        uuid not null references public.profiles (id) on delete cascade,
    receiver_id      uuid not null references public.profiles (id) on delete cascade,
    text             text not null default '',
    attachment_name  text,
    request_id       bigint references public.requests (id) on delete set null,
    created_at       timestamptz not null default now(),
    check (sender_id <> receiver_id)
);
create index if not exists messages_pair_idx
    on public.messages (least(sender_id, receiver_id), greatest(sender_id, receiver_id), created_at);

-- ---------------------------------------------------------------------------
-- Reviews (replaces the seeded help_history / rating numbers)
-- ---------------------------------------------------------------------------
create table if not exists public.reviews (
    id           bigint generated always as identity primary key,
    request_id   bigint not null references public.requests (id) on delete cascade,
    helper_id    uuid not null references public.profiles (id) on delete cascade,
    reviewer_id  uuid not null references public.profiles (id) on delete cascade,
    stars        smallint not null check (stars between 1 and 5),
    comment      text not null default '',
    -- Copied from the request so Recent Helps works although private requests are unreadable to others.
    title        text not null default '',
    tags         text[] not null default '{}',
    created_at   timestamptz not null default now(),
    unique (request_id, reviewer_id)
);
-- For projects whose reviews table was created before title/tags existed.
alter table public.reviews add column if not exists title text not null default '';
alter table public.reviews add column if not exists tags  text[] not null default '{}';
create index if not exists reviews_helper_idx on public.reviews (helper_id);

-- Helper stats computed from real data instead of stored numbers.
create or replace view public.helper_stats with (security_invoker = true) as
select p.id                                         as helper_id,
       coalesce(round(avg(r.stars)::numeric, 1), 0) as rating,
       count(r.id)                                  as reviews,
       (select count(*) from public.requests q where q.helper_id = p.id and q.status = 'done') as helps,
       (select count(*) from public.requests q where q.helper_id = p.id)                       as requests
from public.profiles p
left join public.reviews r on r.helper_id = p.id
where p.is_helper
group by p.id;

-- ---------------------------------------------------------------------------
-- Wallet history (Profile -> Balance -> Transaction History). Written only by the functions below.
-- ---------------------------------------------------------------------------
create table if not exists public.wallet_events (
    id          bigint generated always as identity primary key,
    user_id     uuid not null references public.profiles (id) on delete cascade,
    title       text not null,
    amount      bigint not null,      -- positive = money in, negative = money out
    request_id  bigint references public.requests (id) on delete set null,
    created_at  timestamptz not null default now()
);
create index if not exists wallet_events_user_idx on public.wallet_events (user_id, created_at desc);

-- ---------------------------------------------------------------------------
-- Balance changes go through this function only (clients cannot write `balance` directly).
-- Top up / withdraw are still simulated: there is no payment gateway yet.
-- Returns the new balance, or null when the balance would go below zero.
-- ---------------------------------------------------------------------------
create or replace function public.adjust_balance(delta bigint)
returns bigint language plpgsql security definer set search_path = public as $$
declare
    new_balance bigint;
begin
    update public.profiles
       set balance = balance + delta
     where id = auth.uid() and balance + delta >= 0
    returning balance into new_balance;
    if new_balance is not null then
        insert into public.wallet_events (user_id, title, amount)
        values (auth.uid(), case when delta >= 0 then 'Bought credits' else 'Withdrew to bank' end, delta);
    end if;
    return new_balance;
end;
$$;
revoke all on function public.adjust_balance(bigint) from public, anon;
grant execute on function public.adjust_balance(bigint) to authenticated;

-- ---------------------------------------------------------------------------
-- Answer flow. Each step is a function so nobody can skip a step or move money directly.
-- They return 'ok' or a short reason the app turns into a message.
-- ---------------------------------------------------------------------------

-- Requester accepts one of the helpers who replied.
create or replace function public.accept_help(p_request bigint, p_helper uuid)
returns text language plpgsql security definer set search_path = public as $$
declare
    r public.requests;
begin
    select * into r from public.requests where id = p_request for update;
    if r.id is null or r.user_id <> auth.uid() or p_helper = auth.uid() then return 'not_allowed'; end if;
    if r.status <> 'open' or r.helper_id is not null then return 'already_taken'; end if;
    if not exists (select 1 from public.replies where request_id = p_request and author_id = p_helper) then
        return 'no_reply';
    end if;
    update public.requests set helper_id = p_helper, status = 'in_progress' where id = p_request;
    return 'ok';
end;
$$;

-- The helper working on a request hands in an answer (also used again after "Revise").
create or replace function public.submit_answer(p_request bigint, p_answer text, p_link text)
returns text language plpgsql security definer set search_path = public as $$
declare
    r public.requests;
begin
    select * into r from public.requests where id = p_request for update;
    if r.id is null or r.helper_id is distinct from auth.uid() then return 'not_allowed'; end if;
    if r.status not in ('open', 'in_progress') then return 'wrong_status'; end if;
    if char_length(trim(coalesce(p_answer, ''))) = 0 then return 'empty'; end if;
    update public.requests
       set answer = trim(p_answer), answer_link = nullif(trim(coalesce(p_link, '')), ''),
           status = 'submitted', submitted_at = now(), revision_note = null
     where id = p_request;
    return 'ok';
end;
$$;

-- Requester verifies the answer (pays the budget to the helper) or sends it back for revision.
create or replace function public.review_answer(p_request bigint, p_accept boolean, p_note text)
returns text language plpgsql security definer set search_path = public as $$
declare
    r public.requests;
begin
    select * into r from public.requests where id = p_request for update;
    if r.id is null or r.user_id <> auth.uid() or r.helper_id is null then return 'not_allowed'; end if;
    if r.status <> 'submitted' then return 'wrong_status'; end if;
    if not p_accept then
        update public.requests
           set status = 'in_progress',
               revision_note = coalesce(nullif(trim(coalesce(p_note, '')), ''), 'Please revise your answer.')
         where id = p_request;
        return 'revise';
    end if;
    if r.budget > 0 then
        update public.profiles set balance = balance - r.budget where id = r.user_id and balance >= r.budget;
        if not found then return 'insufficient'; end if;
        update public.profiles set balance = balance + r.budget where id = r.helper_id;
        insert into public.wallet_events (user_id, title, amount, request_id) values
            (r.user_id, 'Paid for "' || r.title || '"', -r.budget, r.id),
            (r.helper_id, 'Reward for "' || r.title || '"', r.budget, r.id);
    end if;
    update public.requests set status = 'done' where id = p_request;
    return 'ok';
end;
$$;

-- Profile -> Reputation for the signed-in user.
create or replace function public.my_reputation()
returns json language sql stable security definer set search_path = public as $$
    select json_build_object(
        'answered', (select count(*) from public.replies where author_id = auth.uid()),
        'rating',   coalesce((select round(avg(stars)::numeric, 1) from public.reviews where helper_id = auth.uid()), 0),
        'reviews',  (select count(*) from public.reviews where helper_id = auth.uid()),
        'done',     (select count(*) from public.requests where helper_id = auth.uid() and status = 'done'),
        'accepted', (select count(*) from public.requests where helper_id = auth.uid() and status <> 'open'),
        'earnings', coalesce((select sum(amount) from public.wallet_events
                              where user_id = auth.uid() and amount > 0 and request_id is not null), 0)
    );
$$;

revoke all on function public.accept_help(bigint, uuid) from public, anon;
revoke all on function public.submit_answer(bigint, text, text) from public, anon;
revoke all on function public.review_answer(bigint, boolean, text) from public, anon;
revoke all on function public.my_reputation() from public, anon;
grant execute on function public.accept_help(bigint, uuid) to authenticated;
grant execute on function public.submit_answer(bigint, text, text) to authenticated;
grant execute on function public.review_answer(bigint, boolean, text) to authenticated;
grant execute on function public.my_reputation() to authenticated;

-- ---------------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------------
alter table public.profiles enable row level security;
alter table public.requests enable row level security;
alter table public.replies  enable row level security;
alter table public.messages enable row level security;
alter table public.reviews  enable row level security;
alter table public.wallet_events enable row level security;

-- Profiles: any signed-in user can read (needed for author names, helper list); only you can edit yours.
drop policy if exists "profiles readable" on public.profiles;
create policy "profiles readable" on public.profiles for select to authenticated using (true);
drop policy if exists "profiles own update" on public.profiles;
create policy "profiles own update" on public.profiles for update to authenticated
    using (id = auth.uid()) with check (id = auth.uid());
-- Column-level guard: balance and email are not client-writable.
revoke update on public.profiles from authenticated;
grant update (name, major, university, linkedin_url, is_helper, skills, portfolio, last_seen_at)
    on public.profiles to authenticated;

-- Requests: public ones are visible to everyone; private ones only to the author and that helper.
drop policy if exists "requests readable" on public.requests;
create policy "requests readable" on public.requests for select to authenticated
    using (helper_id is null or user_id = auth.uid() or helper_id = auth.uid());
drop policy if exists "requests own insert" on public.requests;
create policy "requests own insert" on public.requests for insert to authenticated
    with check (user_id = auth.uid());
drop policy if exists "requests own update" on public.requests;
-- Only open requests can be edited or deleted; after that the answer-flow functions own the row.
create policy "requests own update" on public.requests for update to authenticated
    using (user_id = auth.uid() and status = 'open') with check (user_id = auth.uid());
-- Status, helper and answer columns are not client-writable (accept_help / submit_answer / review_answer).
revoke update on public.requests from authenticated;
grant update (title, details, tags, estimated_time, deadline, budget, attachment_name, image_path)
    on public.requests to authenticated;
drop policy if exists "requests own delete" on public.requests;
create policy "requests own delete" on public.requests for delete to authenticated
    using (user_id = auth.uid() and status = 'open');

-- Replies: readable when the request is readable; written as yourself.
drop policy if exists "replies readable" on public.replies;
create policy "replies readable" on public.replies for select to authenticated
    using (exists (select 1 from public.requests q where q.id = replies.request_id));
drop policy if exists "replies own insert" on public.replies;
create policy "replies own insert" on public.replies for insert to authenticated
    with check (author_id = auth.uid() and exists (select 1 from public.requests q where q.id = replies.request_id));
drop policy if exists "replies own delete" on public.replies;
create policy "replies own delete" on public.replies for delete to authenticated
    using (author_id = auth.uid());

-- Messages: only the two people in the conversation can read; you can only send as yourself.
drop policy if exists "messages participants" on public.messages;
create policy "messages participants" on public.messages for select to authenticated
    using (sender_id = auth.uid() or receiver_id = auth.uid());
drop policy if exists "messages own insert" on public.messages;
create policy "messages own insert" on public.messages for insert to authenticated
    with check (sender_id = auth.uid());

-- Reviews: readable by all; only the request's author can review its helper.
drop policy if exists "reviews readable" on public.reviews;
create policy "reviews readable" on public.reviews for select to authenticated using (true);
drop policy if exists "reviews by requester" on public.reviews;
create policy "reviews by requester" on public.reviews for insert to authenticated
    with check (reviewer_id = auth.uid()
                and exists (select 1 from public.requests q
                            where q.id = reviews.request_id and q.user_id = auth.uid()
                              and q.helper_id = reviews.helper_id and q.status = 'done'));

-- Wallet history: you only see your own; rows are written by the functions above.
drop policy if exists "wallet events own" on public.wallet_events;
create policy "wallet events own" on public.wallet_events for select to authenticated
    using (user_id = auth.uid());

-- ---------------------------------------------------------------------------
-- Realtime for chat (the app subscribes to new messages)
-- ---------------------------------------------------------------------------
do $$
begin
    if not exists (select 1 from pg_publication_tables
                   where pubname = 'supabase_realtime' and schemaname = 'public' and tablename = 'messages') then
        alter publication supabase_realtime add table public.messages;
    end if;
end $$;

-- ---------------------------------------------------------------------------
-- Table-level privileges. New Supabase projects no longer grant these
-- automatically, and RLS policies are only evaluated after the table grant.
-- ---------------------------------------------------------------------------
grant select on public.profiles     to authenticated;
grant select on public.helper_stats to authenticated;

-- UPDATE on requests stays column-level (granted above), so status/helper/answer
-- can only change through accept_help / submit_answer / review_answer.
grant select, insert, delete         on public.requests to authenticated;
grant select, insert, delete         on public.replies  to authenticated;
grant select, insert                 on public.messages to authenticated;
grant select, insert                 on public.reviews  to authenticated;
grant select                         on public.wallet_events to authenticated;

-- ---------------------------------------------------------------------------
-- Storage: request pictures. Files are stored as <user id>/<file name>.
-- ---------------------------------------------------------------------------
insert into storage.buckets (id, name, public)
values ('request-images', 'request-images', true)
on conflict (id) do nothing;

drop policy if exists "request images upload own folder" on storage.objects;
create policy "request images upload own folder" on storage.objects for insert to authenticated
    with check (bucket_id = 'request-images' and (storage.foldername(name))[1] = auth.uid()::text);
drop policy if exists "request images delete own folder" on storage.objects;
create policy "request images delete own folder" on storage.objects for delete to authenticated
    using (bucket_id = 'request-images' and (storage.foldername(name))[1] = auth.uid()::text);
