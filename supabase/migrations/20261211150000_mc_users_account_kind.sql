-- Mission Control: the Users directory can leave out internal accounts (owner 2026-12-11). list_users gains p_kind, a
-- comma-separated list of 'customer' (neither an admin login nor marked internal), 'internal' and 'admin'; an account
-- matches when it is any of them. It is the last parameter, with a default, so callers that don't send it see every
-- account as before. A new signature means dropping the old one and granting the new one exactly as 20261116090300
-- granted it (to authenticated only; mc_api functions refuse anyone who isn't an admin themselves).

drop function if exists mc_api.list_users(text, text, text, text, text, integer, integer);

create or replace function mc_api.list_users(
  p_query text default null, p_plan text default null, p_status text default null, p_activity text default null,
  p_version text default null, p_limit integer default 50, p_offset integer default 0, p_kind text default null
)
returns jsonb
language plpgsql
volatile
security definer
set search_path = ''
as $$
declare
  v_refusal text := mc.gate('users.list');
  v_limit integer := least(greatest(coalesce(p_limit, 50), 1), 200);
  v_offset integer := greatest(coalesce(p_offset, 0), 0);
  v_q text := nullif(btrim(coalesce(p_query, '')), '');
  v_today_start timestamptz := date_trunc('day', now() at time zone mc.tz()) at time zone mc.tz();
  v_total integer;
  v_rows jsonb;
  -- Each filter is a comma-separated list (one value, as before, is a list of one); blanks are dropped.
  v_plans text[] := (select array_agg(btrim(x)) from unnest(string_to_array(p_plan, ',')) x where btrim(x) <> '');
  v_statuses text[] := (select array_agg(btrim(x)) from unnest(string_to_array(p_status, ',')) x where btrim(x) <> '');
  v_activity text[] := (select array_agg(btrim(x)) from unnest(string_to_array(p_activity, ',')) x where btrim(x) <> '');
  v_versions text[] := (select array_agg(btrim(x)) from unnest(string_to_array(p_version, ',')) x where btrim(x) <> '');
  -- 'customer' (neither an admin login nor marked internal), 'internal', 'admin'.
  v_kinds text[] := (select array_agg(btrim(x)) from unnest(string_to_array(p_kind, ',')) x where btrim(x) <> '');
begin
  if v_refusal is not null then
    return mc.refused(v_refusal);
  end if;
  with base as (
    select u.id, u.email, u.created_at, u.raw_user_meta_data ->> 'full_name' as name,
           mc.status_of(u.id) as status, mc.plan_of(u.id) as plan, mc.last_seen(u.id) as last_seen_at,
           c.app_version, c.version_code,
           exists (select 1 from mc.admins a where a.user_id = u.id) as is_admin,
           (select i.label from mc.internal_accounts i where i.user_id = u.id) as internal_label
    from auth.users u
    left join mc.account_clients c on c.user_id = u.id
    where v_q is null or u.email ilike mc.like_any(v_q) or u.id::text = lower(v_q)
  ), filtered as (
    select b.* from base b
    where (v_plans is null or b.plan = any (v_plans) or ('paid' = any (v_plans) and b.plan in ('lifetime', 'subscription')))
      and (v_statuses is null or b.status = any (v_statuses))
      and (v_kinds is null
           or ('customer' = any (v_kinds) and not b.is_admin and b.internal_label is null)
           or ('internal' = any (v_kinds) and b.internal_label is not null)
           or ('admin' = any (v_kinds) and b.is_admin))
      and (v_versions is null or b.app_version = any (v_versions) or ('not_reported' = any (v_versions) and b.app_version is null))
      and (v_activity is null
           or ('today' = any (v_activity) and b.last_seen_at >= v_today_start)
           or ('7d' = any (v_activity) and b.last_seen_at >= now() - interval '7 days')
           or ('30d' = any (v_activity) and b.last_seen_at >= now() - interval '30 days')
           or ('inactive_30d' = any (v_activity) and (b.last_seen_at is null or b.last_seen_at < now() - interval '30 days')))
  ), numbered as (
    select f.*, row_number() over (order by f.created_at desc, f.id) as rn from filtered f
  )
  select (select count(*) from filtered)::integer,
         coalesce((select jsonb_agg(to_jsonb(n) - 'rn' order by n.rn) from numbered n where n.rn > v_offset and n.rn <= v_offset + v_limit), '[]'::jsonb)
    into v_total, v_rows;
  return jsonb_build_object('ok', true, 'total', v_total, 'rows', v_rows, 'limit', v_limit, 'offset', v_offset,
    'versions', (select coalesce(jsonb_agg(distinct c.app_version), '[]'::jsonb) from mc.account_clients c));
end;
$$;

revoke all on function mc_api.list_users(text, text, text, text, text, integer, integer, text) from public, anon, authenticated, service_role;
grant execute on function mc_api.list_users(text, text, text, text, text, integer, integer, text) to authenticated;
