-- Lucento Shared: inviting with a code (docs/shared/JOIN_CODES.md). Owner decision 2026-11-30: an invitation is a code
-- the Owner shows as a QR code or sends as a link, instead of an email address typed in.
--
-- The code only lets someone ASK to join. Their request shows the Owner the person's name and verified email, and
-- nothing is shared until the Owner lets them in (admit_join_request, the only new way a membership row is written).
-- A photographed or forwarded code therefore admits nobody: access is still granted to one known account, by the
-- Owner, exactly as the addressed invitations of 20261105120000_lucento_shared.sql intended ("no bearer token").
--
-- Strictly additive: two tables, two private helpers, seven RPCs, and get_my_shared_space() rewritten to also report
-- the Owner's code and the requests waiting for them, and the caller's own requests. Every key it returned before is
-- unchanged, so older app versions read it as before. Email invitations (create/accept/decline_space_invite) keep
-- working for app versions that still send them; a new code withdraws any invitation still waiting (one way in at a
-- time). Membership changes take the same advisory locks, in the same order, as accept_space_invite.
--
-- Architecture review, 2026-11-30 (before any project had this file): the two tables are RPC-only (F1); a code and a
-- request are capped per day, and asking again reuses the person's row (F6, F3); admitting someone never writes another
-- Owner's rows, so "joined someone else's" is worked out when reading (F2, F5); admitting withdraws an email invitation
-- left waiting (F4); plain foreign-key indexes (F7); no client-encoding dependence (F8); expired invitations read
-- expired (F9); "Not them" always retires the code (F10); names lose control and direction characters (F11).

-- ------------------------------------------------------------------------------------------------ tables

-- One active code per Owner. The code is 22 url-safe characters (122 random bits from gen_random_uuid()). It is not a
-- secret that grants anything, so the Owner can show it again on any of their phones: get_my_shared_space() returns
-- it to the Owner only.
create table if not exists public.space_join_codes (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references public.shared_spaces (owner_id) on delete cascade,
  code text not null unique check (code ~ '^[A-Za-z0-9_-]{16,64}$'),
  status text not null default 'active' check (status in ('active', 'used', 'withdrawn', 'replaced', 'expired')),
  created_at timestamptz not null default now(),
  expires_at timestamptz not null,
  ended_at timestamptz
);
create unique index if not exists space_join_codes_one_active on public.space_join_codes (owner_id) where status = 'active';

-- A request to join, made with a code by a signed-in account with a verified email. The Owner admits it or turns it
-- away; the person can cancel it. requester_email is the verified address at the time of asking, shown to the Owner.
create table if not exists public.space_join_requests (
  id uuid primary key default gen_random_uuid(),
  code_id uuid not null references public.space_join_codes (id) on delete cascade,
  owner_id uuid not null references public.shared_spaces (owner_id) on delete cascade,
  requester_id uuid not null references auth.users (id) on delete cascade,
  requester_email text not null default '' check (char_length(requester_email) <= 254),
  requester_label text not null default '' check (char_length(requester_label) <= 60),
  status text not null default 'pending' check (status in ('pending', 'admitted', 'turned_away', 'cancelled', 'expired')),
  created_at timestamptz not null default now(),
  responded_at timestamptz,
  constraint space_join_requests_not_owner check (requester_id <> owner_id)
);
create unique index if not exists space_join_requests_one_pending
  on public.space_join_requests (code_id, requester_id) where status = 'pending';
create index if not exists space_join_requests_owner_pending on public.space_join_requests (owner_id) where status = 'pending';
create index if not exists space_join_requests_requester on public.space_join_requests (requester_id, created_at desc);
-- Plain indexes for the foreign keys, so deleting a space or an account doesn't scan these tables, and for the daily
-- code limit.
create index if not exists space_join_codes_owner on public.space_join_codes (owner_id, created_at desc);
create index if not exists space_join_requests_code on public.space_join_requests (code_id);
create index if not exists space_join_requests_owner on public.space_join_requests (owner_id);

-- RPC-only, like purchase_links: no client role reads or writes either table. Everything a screen needs comes from the
-- RPCs below, so the person asking never learns the Owner's account id (peek leaves it out on purpose), and the Owner
-- learns no more about the people who asked than the requests waiting on their code. RLS stays on with no policy, so
-- even a stray grant would show nothing.
alter table public.space_join_codes enable row level security;
alter table public.space_join_requests enable row level security;

revoke all on table public.space_join_codes, public.space_join_requests from anon, authenticated;

-- Read policies from a draft of this file; dropped so any copy of it pasted earlier ends up the same (repeatable).
drop policy if exists "space_join_codes_select_owner" on public.space_join_codes;
drop policy if exists "space_join_requests_select_owner_or_requester" on public.space_join_requests;

-- ------------------------------------------------------------------------------------------------ private helpers

-- "o•••@example.com": enough for the person scanning to recognise who they're asking, without handing a forwarded
-- code's finder the Owner's full address before the Owner has let anyone in.
create or replace function lucento_private.email_hint(p_email text)
returns text
language sql
immutable
set search_path = ''
as $$
  select case
    when p_email is null or pg_catalog.strpos(p_email, '@') < 2 then ''
    else pg_catalog.left(p_email, 1) || U&'\2022\2022\2022' || pg_catalog.substr(p_email, pg_catalog.strpos(p_email, '@'))
  end
$$;

-- Ends the Owner's active code with [p_status] ('used', 'withdrawn', 'replaced' or 'expired') and expires every request
-- still waiting on it. Called with the Owner's lock held.
create or replace function lucento_private.end_join_codes(p_owner uuid, p_status text)
returns void
language plpgsql
set search_path = ''
as $$
begin
  update public.space_join_requests set status = 'expired', responded_at = now()
    where owner_id = p_owner and status = 'pending';
  update public.space_join_codes set status = p_status, ended_at = now()
    where owner_id = p_owner and status = 'active';
end;
$$;

-- ------------------------------------------------------------------------------------------------ the Owner

-- A new code for the caller's Shared Space, valid for seven days. It replaces the previous code (which stops working)
-- and withdraws any email invitation still waiting. Refused when the space has no free place (on Free, none).
create or replace function public.create_space_join_code()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_row public.space_join_codes%rowtype;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  perform pg_advisory_xact_lock(lucento_private.space_lock(v_uid));
  if not exists (select 1 from public.shared_spaces s where s.owner_id = v_uid) then
    raise exception 'lucento_space:no_space';
  end if;
  if (select count(*) from public.space_members m where m.owner_id = v_uid) >= lucento_private.max_partners(v_uid) then
    raise exception 'lucento_space:space_full';
  end if;
  -- So many codes a day at most ("Not them" makes one too); remote configuration in plan_limits.
  if (select count(*) from public.space_join_codes c where c.owner_id = v_uid and c.created_at > now() - interval '1 day')
       >= lucento_private.plan_limit('join_codes_daily', 20) then
    raise exception 'lucento_space:code_limit';
  end if;
  update public.space_join_codes set status = 'expired', ended_at = now()
    where owner_id = v_uid and status = 'active' and expires_at <= now();
  perform lucento_private.end_join_codes(v_uid, 'replaced');
  -- One way in at a time: an email invitation still waiting is withdrawn (one that already ran out reads expired).
  update public.space_invites set status = 'expired', responded_at = now()
    where owner_id = v_uid and status = 'pending' and expires_at <= now();
  update public.space_invites set status = 'revoked', responded_at = now()
    where owner_id = v_uid and status = 'pending';
  insert into public.space_join_codes (owner_id, code, expires_at)
    values (v_uid, pg_catalog.translate(pg_catalog.encode(pg_catalog.uuid_send(gen_random_uuid()), 'base64'), '+/=', '-_'),
            now() + interval '7 days')
    returning * into v_row;
  return jsonb_build_object('id', v_row.id, 'code', v_row.code, 'created_at', v_row.created_at, 'expires_at', v_row.expires_at);
end;
$$;

-- Stops the caller's code working; requests still waiting on it end too. Nothing to withdraw is not an error.
create or replace function public.withdraw_space_join_code()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  perform pg_advisory_xact_lock(lucento_private.space_lock(v_uid));
  perform lucento_private.end_join_codes(v_uid, 'withdrawn');
end;
$$;

-- Lets the person in: the membership row, the admitted request and the used code are written together or not at all.
-- The same checks as accept_space_invite, made on the person asking: not a Partner elsewhere; a Shared Space of their
-- own only when nobody is in it and nothing is waiting (it is then closed); a free place. Returns their account id.
create or replace function public.admit_join_request(p_request_id uuid)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_req public.space_join_requests%rowtype;
  v_code public.space_join_codes%rowtype;
  v_email text;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  select * into v_req from public.space_join_requests q where q.id = p_request_id;
  if not found or v_req.owner_id <> v_uid then
    raise exception 'lucento_space:request_not_found';
  end if;
  perform pg_advisory_xact_lock(lucento_private.space_lock(least(v_uid, v_req.requester_id)));
  perform pg_advisory_xact_lock(lucento_private.space_lock(greatest(v_uid, v_req.requester_id)));
  -- Read again under the locks: a cancel, a turn-away, a new code or another admission may have committed meanwhile.
  select * into v_req from public.space_join_requests q where q.id = p_request_id for update;
  if not found then
    raise exception 'lucento_space:request_not_found';
  end if;
  if v_req.status <> 'pending' then
    raise exception 'lucento_space:request_%', v_req.status;
  end if;
  select * into v_code from public.space_join_codes c where c.id = v_req.code_id for update;
  if not found or v_code.status <> 'active' or v_code.expires_at <= now() then
    raise exception 'lucento_space:request_expired';
  end if;
  if exists (select 1 from public.space_members m where m.partner_id = v_req.requester_id) then
    raise exception 'lucento_space:requester_in_other_space';
  end if;
  if exists (select 1 from public.shared_spaces s where s.owner_id = v_req.requester_id) then
    if exists (select 1 from public.space_members m where m.owner_id = v_req.requester_id)
       or exists (select 1 from public.space_invites i
                  where i.owner_id = v_req.requester_id and i.status = 'pending' and i.expires_at > now())
       or exists (select 1 from public.space_join_codes c
                  where c.owner_id = v_req.requester_id and c.status = 'active' and c.expires_at > now()) then
      raise exception 'lucento_space:requester_owns_space';
    end if;
    delete from public.shared_spaces where owner_id = v_req.requester_id;
  end if;
  if (select count(*) from public.space_members m where m.owner_id = v_uid) >= lucento_private.max_partners(v_uid) then
    raise exception 'lucento_space:space_full';
  end if;
  select lower(u.email) into v_email from auth.users u where u.id = v_req.requester_id and u.email_confirmed_at is not null;
  insert into public.space_members (owner_id, partner_id, partner_label, partner_email)
    values (v_uid, v_req.requester_id, v_req.requester_label, coalesce(v_email, v_req.requester_email));
  update public.space_join_requests set status = 'admitted', responded_at = now() where id = v_req.id;
  -- The code has done its job: it stops working, and anyone else still asking with it is told it ended.
  perform lucento_private.end_join_codes(v_uid, 'used');
  -- No place is left for an email invitation an older app version may still have waiting: it's withdrawn.
  if (select count(*) from public.space_members m where m.owner_id = v_uid) >= lucento_private.max_partners(v_uid) then
    update public.space_invites set status = 'revoked', responded_at = now() where owner_id = v_uid and status = 'pending';
  end if;
  -- This person's requests to other Shared Spaces are left as they are (their Owners' locks aren't held here, and
  -- writing them could deadlock with those Owners' own admissions). They read as ended from now on, because the person
  -- is a Partner: get_my_shared_space() and request_to_join_space() leave Partners out, and admitting refuses them.
  return v_req.requester_id;
end;
$$;

-- "Not them": the request is turned away, and the code stops working, since it reached someone the Owner didn't mean
-- to invite. Other requests waiting on it end too; the app offers a new code straight away.
create or replace function public.turn_away_join_request(p_request_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_status text;
  v_code_id uuid;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  perform pg_advisory_xact_lock(lucento_private.space_lock(v_uid));
  select q.status, q.code_id into v_status, v_code_id from public.space_join_requests q
    where q.id = p_request_id and q.owner_id = v_uid for update;
  if not found then
    raise exception 'lucento_space:request_not_found';
  end if;
  if v_status = 'admitted' then
    raise exception 'lucento_space:request_admitted';
  end if;
  if v_status = 'pending' then
    update public.space_join_requests set status = 'turned_away', responded_at = now() where id = p_request_id;
  end if;
  -- The code reached someone the Owner didn't mean to invite, so it stops working, even if that person cancelled a
  -- moment ago. Only the code this request was made with: a newer code stays.
  if exists (select 1 from public.space_join_codes c where c.id = v_code_id and c.status = 'active') then
    perform lucento_private.end_join_codes(v_uid, 'withdrawn');
  end if;
end;
$$;

-- ------------------------------------------------------------------------------------------------ the person asking

-- What a code leads to, before asking: the Owner's name and a hint of their email, when it expires, and the caller's
-- own request with it if one is waiting. A code that is unknown, used, withdrawn, replaced or expired gets the same
-- answer (code_invalid), so nothing can be learned about codes that don't work.
create or replace function public.peek_space_join_code(p_code text)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_code public.space_join_codes%rowtype;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  select * into v_code from public.space_join_codes c where c.code = btrim(coalesce(p_code, ''));
  if not found or v_code.status <> 'active' or v_code.expires_at <= now() then
    raise exception 'lucento_space:code_invalid';
  end if;
  if v_code.owner_id = v_uid then
    raise exception 'lucento_space:own_code';
  end if;
  return (
    select jsonb_build_object(
      'owner_label', s.owner_label,
      'owner_email_hint', lucento_private.email_hint((select lower(u.email) from auth.users u where u.id = s.owner_id)),
      'expires_at', v_code.expires_at,
      'request', (
        select jsonb_build_object('id', q.id, 'status', q.status, 'label', q.requester_label, 'created_at', q.created_at)
        from public.space_join_requests q
        where q.code_id = v_code.id and q.requester_id = v_uid and q.status = 'pending'
      )
    )
    from public.shared_spaces s where s.owner_id = v_code.owner_id
  );
end;
$$;

-- Asks to join the Shared Space behind a code, under the name [p_label] (control and direction characters removed).
-- Needs a verified email (it is what the Owner sees). One row per person and code: asking again renames the request
-- waiting, or brings back the one they cancelled. At most five requests wait on one code, and one account asks so many
-- times a day at most. Refused early when joining could never be allowed: already a Partner, or a Shared Space of your
-- own with someone in it or an invitation or code out; the Owner's admission checks everything again.
create or replace function public.request_to_join_space(p_code text, p_label text default '')
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_label text := left(btrim(pg_catalog.regexp_replace(coalesce(p_label, ''),
    U&'[[:cntrl:]\200B-\200F\202A-\202E\2066-\2069]', '', 'g')), 60);
  v_code public.space_join_codes%rowtype;
  v_req public.space_join_requests%rowtype;
  v_found boolean;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  select lower(u.email) into v_email from auth.users u where u.id = v_uid and u.email_confirmed_at is not null;
  if v_email is null then
    raise exception 'lucento_space:email_unverified';
  end if;
  select * into v_code from public.space_join_codes c where c.code = btrim(coalesce(p_code, ''));
  if not found or v_code.status <> 'active' or v_code.expires_at <= now() then
    raise exception 'lucento_space:code_invalid';
  end if;
  if v_code.owner_id = v_uid then
    raise exception 'lucento_space:own_code';
  end if;
  perform pg_advisory_xact_lock(lucento_private.space_lock(least(v_code.owner_id, v_uid)));
  perform pg_advisory_xact_lock(lucento_private.space_lock(greatest(v_code.owner_id, v_uid)));
  select * into v_code from public.space_join_codes c where c.id = v_code.id for update;
  if not found or v_code.status <> 'active' or v_code.expires_at <= now() then
    raise exception 'lucento_space:code_invalid';
  end if;
  if exists (select 1 from public.space_members m where m.partner_id = v_uid) then
    raise exception 'lucento_space:already_partner';
  end if;
  if exists (select 1 from public.shared_spaces s where s.owner_id = v_uid)
     and (exists (select 1 from public.space_members m where m.owner_id = v_uid)
          or exists (select 1 from public.space_invites i where i.owner_id = v_uid and i.status = 'pending' and i.expires_at > now())
          or exists (select 1 from public.space_join_codes c where c.owner_id = v_uid and c.status = 'active' and c.expires_at > now())) then
    raise exception 'lucento_space:owns_space';
  end if;
  if (select count(*) from public.space_members m where m.owner_id = v_code.owner_id) >= lucento_private.max_partners(v_code.owner_id) then
    raise exception 'lucento_space:space_not_open';
  end if;
  select * into v_req from public.space_join_requests q
    where q.code_id = v_code.id and q.requester_id = v_uid and q.status in ('pending', 'cancelled')
    order by (q.status = 'pending') desc, q.created_at desc
    limit 1
    for update;
  v_found := found;
  if v_found and v_req.status = 'pending' then
    update public.space_join_requests set requester_label = v_label where id = v_req.id and status = 'pending'
      returning * into v_req;
  else
    -- People who became a Partner somewhere since asking no longer count as waiting.
    if (select count(*) from public.space_join_requests q
        where q.code_id = v_code.id and q.status = 'pending'
          and not exists (select 1 from public.space_members m where m.partner_id = q.requester_id)) >= 5 then
      raise exception 'lucento_space:too_many_requests';
    end if;
    if (select count(*) from public.space_join_requests q where q.requester_id = v_uid and q.created_at > now() - interval '1 day')
         >= lucento_private.plan_limit('join_requests_daily', 20) then
      raise exception 'lucento_space:request_limit';
    end if;
    if v_found then
      update public.space_join_requests
        set status = 'pending', requester_label = v_label, requester_email = v_email, created_at = now(), responded_at = null
        where id = v_req.id and status = 'cancelled'
        returning * into v_req;
    else
      insert into public.space_join_requests (code_id, owner_id, requester_id, requester_email, requester_label)
        values (v_code.id, v_code.owner_id, v_uid, v_email, v_label)
        returning * into v_req;
    end if;
  end if;
  return (
    select jsonb_build_object(
      'id', v_req.id, 'status', v_req.status, 'label', v_req.requester_label, 'created_at', v_req.created_at,
      'owner_label', s.owner_label,
      'owner_email_hint', lucento_private.email_hint((select lower(u.email) from auth.users u where u.id = s.owner_id))
    )
    from public.shared_spaces s where s.owner_id = v_code.owner_id
  );
end;
$$;

-- The person changed their mind: their request stops waiting.
create or replace function public.cancel_join_request(p_request_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_status text;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  select q.status into v_status from public.space_join_requests q
    where q.id = p_request_id and q.requester_id = v_uid for update;
  if not found then
    raise exception 'lucento_space:request_not_found';
  end if;
  if v_status <> 'pending' then
    raise exception 'lucento_space:request_%', v_status;
  end if;
  update public.space_join_requests set status = 'cancelled', responded_at = now() where id = p_request_id;
end;
$$;

-- ------------------------------------------------------------------------------------------------ reading it all

-- Everything the Lucento Shared screen needs. Unchanged from 20261105120000_lucento_shared.sql except three keys:
--   join_code      the Owner's code while it works ({id, code, created_at, expires_at}), else null — Owner only;
--   join_requests  requests waiting on that code ({id, label, email, created_at}), oldest first — Owner only;
--   my_requests    the caller's own requests from the last seven days, newest first (at most five), with the Owner's
--                  name and email hint; a request whose code stopped working, or whose person became a Partner
--                  somewhere since, reads 'expired'.
create or replace function public.get_my_shared_space()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  v_uid uuid := auth.uid();
  v_email text;
  v_owner uuid;
  v_role text;
  v_received jsonb;
  v_requests jsonb;
  v_result jsonb;
begin
  if v_uid is null then
    raise exception 'lucento_space:not_authenticated' using errcode = '28000';
  end if;
  select lower(u.email) into v_email from auth.users u where u.id = v_uid and u.email_confirmed_at is not null;
  if exists (select 1 from public.shared_spaces s where s.owner_id = v_uid) then
    v_owner := v_uid;
    v_role := 'OWNER';
  else
    select m.owner_id into v_owner from public.space_members m where m.partner_id = v_uid;
    if v_owner is not null then
      v_role := 'PARTNER';
    end if;
  end if;
  v_received := coalesce((
    select jsonb_agg(jsonb_build_object(
      'id', i.id, 'owner_id', i.owner_id, 'inviter_label', i.inviter_label, 'inviter_email', i.inviter_email,
      'created_at', i.created_at, 'expires_at', i.expires_at
    ) order by i.created_at desc)
    from public.space_invites i
    where v_email is not null and i.invitee_email = v_email and i.status = 'pending' and i.expires_at > now()
      and i.owner_id <> v_uid
  ), '[]'::jsonb);
  v_requests := coalesce((
    select jsonb_agg(jsonb_build_object(
      'id', q.id,
      'status', case when q.status = 'pending' and (c.status <> 'active' or c.expires_at <= now()
                       or exists (select 1 from public.space_members m where m.partner_id = q.requester_id))
                     then 'expired' else q.status end,
      'label', q.requester_label,
      'owner_label', coalesce(s.owner_label, ''),
      'owner_email_hint', lucento_private.email_hint((select lower(u.email) from auth.users u where u.id = q.owner_id)),
      'created_at', q.created_at, 'responded_at', q.responded_at
    ) order by q.created_at desc)
    from (
      select * from public.space_join_requests x
      where x.requester_id = v_uid and x.created_at > now() - interval '7 days'
      order by x.created_at desc limit 5
    ) q
    join public.space_join_codes c on c.id = q.code_id
    left join public.shared_spaces s on s.owner_id = q.owner_id
  ), '[]'::jsonb);
  if v_owner is null then
    return jsonb_build_object('role', null, 'max_partners', lucento_private.max_partners(v_uid), 'received', v_received,
      'my_requests', v_requests);
  end if;
  select jsonb_build_object(
    'role', v_role,
    'owner_id', s.owner_id,
    'owner_label', s.owner_label,
    'owner_email', coalesce((select lower(u.email) from auth.users u where u.id = s.owner_id), ''),
    'created_at', s.created_at,
    'max_partners', lucento_private.max_partners(s.owner_id),
    'members', coalesce((
      select jsonb_agg(jsonb_build_object(
        'partner_id', m.partner_id, 'label', m.partner_label, 'email', m.partner_email, 'joined_at', m.joined_at
      ) order by m.joined_at)
      from public.space_members m where m.owner_id = s.owner_id
    ), '[]'::jsonb),
    'invites', case when v_role = 'OWNER' then coalesce((
      select jsonb_agg(jsonb_build_object(
        'id', i.id, 'email', i.invitee_email,
        'status', case when i.status = 'pending' and i.expires_at <= now() then 'expired' else i.status end,
        'created_at', i.created_at, 'expires_at', i.expires_at, 'responded_at', i.responded_at
      ) order by i.created_at desc)
      from (
        select * from public.space_invites x where x.owner_id = s.owner_id
        order by x.created_at desc limit 10
      ) i
    ), '[]'::jsonb) else '[]'::jsonb end,
    'received', v_received,
    'my_requests', v_requests,
    'join_code', case when v_role = 'OWNER' then (
      select jsonb_build_object('id', c.id, 'code', c.code, 'created_at', c.created_at, 'expires_at', c.expires_at)
      from public.space_join_codes c
      where c.owner_id = s.owner_id and c.status = 'active' and c.expires_at > now()
    ) end,
    'join_requests', case when v_role = 'OWNER' then coalesce((
      select jsonb_agg(jsonb_build_object(
        'id', q.id, 'label', q.requester_label, 'email', q.requester_email, 'created_at', q.created_at
      ) order by q.created_at)
      from public.space_join_requests q
      join public.space_join_codes c on c.id = q.code_id
      where q.owner_id = s.owner_id and q.status = 'pending' and c.status = 'active' and c.expires_at > now()
        and not exists (select 1 from public.space_members m where m.partner_id = q.requester_id)
    ), '[]'::jsonb) else '[]'::jsonb end
  ) into v_result
  from public.shared_spaces s where s.owner_id = v_owner;
  return v_result;
end;
$$;

-- ------------------------------------------------------------------------------------------------ privileges
-- Least privilege whatever the project's default privileges are (see 20261105120100_lucento_shared_privileges.sql):
-- the helpers are executable by their owner only (the RPCs run as it), the RPCs by signed-in users only.

revoke all on function
  lucento_private.email_hint(text),
  lucento_private.end_join_codes(uuid, text)
from public, anon, authenticated;

revoke all on function
  public.create_space_join_code(),
  public.withdraw_space_join_code(),
  public.admit_join_request(uuid),
  public.turn_away_join_request(uuid),
  public.peek_space_join_code(text),
  public.request_to_join_space(text, text),
  public.cancel_join_request(uuid),
  public.get_my_shared_space()
from public, anon;
grant execute on function
  public.create_space_join_code(),
  public.withdraw_space_join_code(),
  public.admit_join_request(uuid),
  public.turn_away_join_request(uuid),
  public.peek_space_join_code(text),
  public.request_to_join_space(text, text),
  public.cancel_join_request(uuid),
  public.get_my_shared_space()
to authenticated;
