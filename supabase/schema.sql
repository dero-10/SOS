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
create index if not exists requests_user_idx on public.requests (user_id);
create index if not exists requests_helper_idx on public.requests (helper_id);
create index if not exists requests_feed_idx on public.requests (created_at desc) where helper_id is null;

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
    created_at   timestamptz not null default now(),
    unique (request_id, reviewer_id)
);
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
-- Answers (Figma "Answer flow"): a helper answers a public request, the requester
-- rates it and either accepts it (the bounty goes to the helper) or asks for a revision.
--   submitted --(request_revision)--> revision --(helper resubmits)--> submitted
--   submitted --(accept_answer)--> accepted   (the request becomes 'done')
-- ---------------------------------------------------------------------------
create table if not exists public.answers (
    id               bigint generated always as identity primary key,
    request_id       bigint not null references public.requests (id) on delete cascade,
    helper_id        uuid not null references public.profiles (id) on delete cascade,
    content          text not null check (char_length(content) between 10 and 2000),
    attachment_name  text,
    status           text not null default 'submitted' check (status in ('submitted', 'revision', 'accepted')),
    revision_note    text,
    rating           smallint check (rating between 1 and 5),
    review_note      text,
    created_at       timestamptz not null default now(),
    updated_at       timestamptz not null default now(),
    unique (request_id, helper_id)   -- one answer per helper per request
);
create index if not exists answers_request_idx on public.answers (request_id);
create index if not exists answers_helper_idx on public.answers (helper_id);

create or replace function public.touch_answer()
returns trigger language plpgsql as $$
begin
    new.updated_at := now();
    return new;
end;
$$;
drop trigger if exists answers_touch on public.answers;
create trigger answers_touch before update on public.answers
    for each row execute function public.touch_answer();

-- ---------------------------------------------------------------------------
-- Transactions: every balance change, shown on the Balance screen.
-- Only the functions below write here; clients can only read their own rows.
-- request_id has no foreign key so the history stays after a request is deleted.
-- ---------------------------------------------------------------------------
create table if not exists public.transactions (
    id           bigint generated always as identity primary key,
    user_id      uuid not null references public.profiles (id) on delete cascade,
    amount       bigint not null,   -- positive = money in, negative = money out
    kind         text not null check (kind in
                     ('top_up', 'withdraw', 'bounty_posted', 'bounty_refunded', 'bounty_paid', 'answer_reward')),
    description  text not null default '',
    request_id   bigint,
    created_at   timestamptz not null default now()
);
create index if not exists transactions_user_idx on public.transactions (user_id, created_at desc);

-- ---------------------------------------------------------------------------
-- Balance changes go through these functions only (clients cannot write `balance` directly).
-- Top up / withdraw are still simulated: there is no payment gateway yet.
-- adjust_balance returns the new balance, or null when the balance would go below zero.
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
    if new_balance is not null and delta <> 0 then
        insert into public.transactions (user_id, amount, kind, description)
        values (auth.uid(), delta,
                case when delta > 0 then 'top_up' else 'withdraw' end,
                case when delta > 0 then 'Bought credits' else 'Withdrawal' end);
    end if;
    return new_balance;
end;
$$;
revoke all on function public.adjust_balance(bigint) from public, anon;
grant execute on function public.adjust_balance(bigint) to authenticated;

-- Escrow: a request's budget is taken from the author's balance when it is posted, held
-- while the request is open, paid to the helper by accept_answer, and refunded when an
-- open request is deleted. `escrowed` is false for requests posted before this existed;
-- for those, accept_answer charges the author at accept time instead.
alter table public.requests add column if not exists escrowed boolean not null default false;

create or replace function public.hold_bounty()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    new.escrowed := false;   -- never trust the client's value
    new.status := 'open';
    if new.budget > 0 then
        update public.profiles set balance = balance - new.budget
         where id = new.user_id and balance >= new.budget;
        if not found then
            raise exception 'Your balance is too low for this budget' using errcode = 'P0001';
        end if;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (new.user_id, -new.budget, 'bounty_posted', 'Bounty posted for "' || new.title || '"', new.id);
        new.escrowed := true;
    end if;
    return new;
end;
$$;
drop trigger if exists requests_hold_bounty on public.requests;
create trigger requests_hold_bounty before insert on public.requests
    for each row execute function public.hold_bounty();

-- Editing the budget of an open, escrowed request takes or returns the difference.
create or replace function public.adjust_bounty()
returns trigger language plpgsql security definer set search_path = public as $$
declare
    diff bigint := new.budget - old.budget;
begin
    if diff = 0 or not old.escrowed then
        return new;
    end if;
    if old.status <> 'open' then
        raise exception 'The budget cannot change after an answer was accepted' using errcode = 'P0001';
    end if;
    if diff > 0 then
        update public.profiles set balance = balance - diff where id = old.user_id and balance >= diff;
        if not found then
            raise exception 'Your balance is too low for this budget' using errcode = 'P0001';
        end if;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (old.user_id, -diff, 'bounty_posted', 'Budget raised for "' || new.title || '"', old.id);
    else
        update public.profiles set balance = balance - diff where id = old.user_id;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (old.user_id, -diff, 'bounty_refunded', 'Budget lowered for "' || new.title || '"', old.id);
    end if;
    return new;
end;
$$;
drop trigger if exists requests_adjust_bounty on public.requests;
create trigger requests_adjust_bounty before update of budget on public.requests
    for each row execute function public.adjust_bounty();

create or replace function public.refund_bounty()
returns trigger language plpgsql security definer set search_path = public as $$
begin
    -- The exists() check skips the refund when the whole account is being deleted.
    if old.escrowed and old.status = 'open' and old.budget > 0
       and exists (select 1 from public.profiles where id = old.user_id) then
        update public.profiles set balance = balance + old.budget where id = old.user_id;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (old.user_id, old.budget, 'bounty_refunded', 'Refund for deleted "' || old.title || '"', old.id);
    end if;
    return old;
end;
$$;
drop trigger if exists requests_refund_bounty on public.requests;
create trigger requests_refund_bounty before delete on public.requests
    for each row execute function public.refund_bounty();

-- Requester accepts an answer: rate it, pay the helper, close the request. Returns the helper's id.
create or replace function public.accept_answer(p_answer_id bigint, p_rating smallint, p_note text default '')
returns uuid language plpgsql security definer set search_path = public as $$
declare
    a public.answers;
    q public.requests;
begin
    select * into a from public.answers where id = p_answer_id for update;
    if not found then
        raise exception 'Answer not found' using errcode = 'P0001';
    end if;
    select * into q from public.requests where id = a.request_id for update;
    if q.user_id is distinct from auth.uid() then
        raise exception 'Only the requester can accept an answer' using errcode = 'P0001';
    end if;
    if q.status <> 'open' then
        raise exception 'This request already has an accepted answer' using errcode = 'P0001';
    end if;
    if a.status <> 'submitted' then
        raise exception 'This answer is waiting for a revision' using errcode = 'P0001';
    end if;
    if p_rating is null or p_rating not between 1 and 5 then
        raise exception 'The rating must be between 1 and 5' using errcode = 'P0001';
    end if;

    if not q.escrowed and q.budget > 0 then
        update public.profiles set balance = balance - q.budget where id = q.user_id and balance >= q.budget;
        if not found then
            raise exception 'Your balance is too low to pay this bounty' using errcode = 'P0001';
        end if;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (q.user_id, -q.budget, 'bounty_paid', 'Paid for "' || q.title || '"', q.id);
    end if;
    if q.budget > 0 then
        update public.profiles set balance = balance + q.budget where id = a.helper_id;
        insert into public.transactions (user_id, amount, kind, description, request_id)
        values (a.helper_id, q.budget, 'answer_reward', 'Answer accepted for "' || q.title || '"', q.id);
    end if;

    update public.answers
       set status = 'accepted', rating = p_rating, review_note = coalesce(p_note, '')
     where id = a.id;
    update public.requests set status = 'done' where id = q.id;
    return a.helper_id;
end;
$$;
revoke all on function public.accept_answer(bigint, smallint, text) from public, anon;
grant execute on function public.accept_answer(bigint, smallint, text) to authenticated;

-- Requester sends an answer back to its helper with a note.
create or replace function public.request_revision(p_answer_id bigint, p_note text)
returns void language plpgsql security definer set search_path = public as $$
declare
    a public.answers;
    q public.requests;
begin
    select * into a from public.answers where id = p_answer_id for update;
    if not found then
        raise exception 'Answer not found' using errcode = 'P0001';
    end if;
    select * into q from public.requests where id = a.request_id;
    if q.user_id is distinct from auth.uid() then
        raise exception 'Only the requester can ask for a revision' using errcode = 'P0001';
    end if;
    if q.status <> 'open' or a.status <> 'submitted' then
        raise exception 'This answer cannot be sent back now' using errcode = 'P0001';
    end if;
    if char_length(trim(coalesce(p_note, ''))) = 0 then
        raise exception 'Tell the helper what to change' using errcode = 'P0001';
    end if;
    update public.answers set status = 'revision', revision_note = trim(p_note) where id = a.id;
end;
$$;
revoke all on function public.request_revision(bigint, text) from public, anon;
grant execute on function public.request_revision(bigint, text) to authenticated;

-- ---------------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------------
alter table public.profiles enable row level security;
alter table public.requests enable row level security;
alter table public.replies  enable row level security;
alter table public.messages enable row level security;
alter table public.reviews  enable row level security;
alter table public.answers  enable row level security;
alter table public.transactions enable row level security;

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
create policy "requests own update" on public.requests for update to authenticated
    using (user_id = auth.uid()) with check (user_id = auth.uid());
drop policy if exists "requests own delete" on public.requests;
create policy "requests own delete" on public.requests for delete to authenticated
    using (user_id = auth.uid());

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
                            where q.id = reviews.request_id and q.user_id = auth.uid() and q.helper_id = reviews.helper_id));

-- Answers: seen by their helper and by the request's author. A helper answers someone else's
-- open public request, and may only edit an answer that was sent back for revision (and only to
-- resubmit it). Accepting and asking for a revision go through the functions above.
drop policy if exists "answers helper or requester" on public.answers;
create policy "answers helper or requester" on public.answers for select to authenticated
    using (helper_id = auth.uid()
           or exists (select 1 from public.requests q where q.id = answers.request_id and q.user_id = auth.uid()));
drop policy if exists "answers own insert" on public.answers;
create policy "answers own insert" on public.answers for insert to authenticated
    with check (helper_id = auth.uid() and status = 'submitted'
                and exists (select 1 from public.requests q
                            where q.id = answers.request_id and q.status = 'open'
                              and q.helper_id is null and q.user_id <> auth.uid()));
drop policy if exists "answers resubmit" on public.answers;
create policy "answers resubmit" on public.answers for update to authenticated
    using (helper_id = auth.uid() and status = 'revision')
    with check (helper_id = auth.uid() and status = 'submitted');

-- Transactions: read-only, your own.
drop policy if exists "transactions own" on public.transactions;
create policy "transactions own" on public.transactions for select to authenticated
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

grant select, insert, delete         on public.requests to authenticated;
grant select, insert, delete         on public.replies  to authenticated;
grant select, insert                 on public.messages to authenticated;
grant select, insert                 on public.reviews  to authenticated;
grant select, insert                 on public.answers  to authenticated;
grant select                         on public.transactions to authenticated;

-- Column-level update grants: `status` and `escrowed` on requests, and the review fields on
-- answers, are changed only by the functions above. The revoke removes an older full-table grant.
revoke update on public.requests from authenticated;
grant update (user_id, title, details, tags, estimated_time, deadline, budget, attachment_name, image_path)
    on public.requests to authenticated;
revoke update on public.answers from authenticated;
grant update (content, attachment_name, status) on public.answers to authenticated;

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
