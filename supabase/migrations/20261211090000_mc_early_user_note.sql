-- Mission Control: a fourth account template, 'early_user_thanks' (owner decision 2026-12-11). The first 50 registered
-- accounts get 90 days of complimentary Pro as a gift, and this note tells them so and asks, with no strings, for
-- three answers by reply. It is never tied to a Google Play rating or review (Play policy forbids rewarding them).
--
-- Like 'complimentary_pro' it needs a running complimentary grant, and its context carries that grant's dates plus
-- the account's first name for the greeting (from the name the person gave, or none). Two changes, both in place:
-- the email log's template check, and email_send_prepare (copied from 20261116090300, with the new branch only).

alter table mc.email_sends drop constraint if exists email_sends_template_check;
alter table mc.email_sends add constraint email_sends_template_check
  check (template in ('complimentary_pro', 'about_purchase', 'deletion_scheduled', 'early_user_thanks', 'test'));

-- Prepares one email from a fixed template: to an account's verified address, or 'test' to the admin's own. Mission
-- Control sends it right after and records the result with email_send_result.
create or replace function mc_api.email_send_prepare(p_template text, p_user uuid default null)
returns jsonb
language plpgsql
volatile
security definer
set search_path = ''
as $$
declare
  v_refusal text := mc.gate('emails.send', false, 20);
  v_recipient text;
  v_id uuid;
  v_context jsonb := '{}'::jsonb;
  v_name text;
begin
  if v_refusal is not null then
    return mc.refused(v_refusal);
  end if;
  if p_template is null or p_template not in ('complimentary_pro', 'about_purchase', 'deletion_scheduled', 'early_user_thanks', 'test') then
    return mc.failed('invalid', 'Unknown template');
  end if;
  if p_template = 'test' then
    select a.email into v_recipient from mc.admins a where a.user_id = auth.uid();
  else
    select u.email, coalesce(u.raw_user_meta_data ->> 'full_name', u.raw_user_meta_data ->> 'name')
      into v_recipient, v_name
      from auth.users u where u.id = p_user and u.email_confirmed_at is not null;
    if v_recipient is null then
      return mc.failed('no_verified_email', 'This account has no verified email address');
    end if;
    if p_template in ('complimentary_pro', 'early_user_thanks') then
      v_context := (select jsonb_build_object('kind', g.kind, 'ends_at', g.ends_at, 'services_end_at', g.services_end_at)
                    from mc.entitlement_grants g
                    where g.user_id = p_user and g.revoked_at is null and (g.ends_at is null or g.services_end_at > now())
                    order by g.granted_at desc limit 1);
      if v_context is null then
        return mc.failed('no_grant', 'This account has no running complimentary grant');
      end if;
      if p_template = 'early_user_thanks' then
        -- The first word of the name, kept short and to letters, marks and a few joiners, or null for a plain "Hi,".
        v_name := nullif(left(split_part(btrim(coalesce(v_name, '')), ' ', 1), 40), '');
        if v_name is not null and v_name !~ '^[[:alpha:]][[:alpha:].''-]*$' then
          v_name := null;
        end if;
        v_context := v_context || jsonb_build_object('first_name', v_name);
      end if;
    elsif p_template = 'deletion_scheduled' then
      v_context := (select jsonb_build_object('run_after', d.run_after) from mc.deletion_requests d
                    where d.user_id = p_user and d.cancelled_at is null and d.executed_at is null);
      if v_context is null then
        return mc.failed('no_deletion', 'No deletion is scheduled for this account');
      end if;
    end if;
  end if;
  insert into mc.email_sends (user_id, template, recipient, sent_by) values (p_user, p_template, v_recipient, auth.uid())
    returning id into v_id;
  perform mc.audit('emails.send', p_user, v_id::text, null, 'pending', null, null, p_template);
  return jsonb_build_object('ok', true, 'send_id', v_id, 'recipient', v_recipient, 'context', v_context);
end;
$$;
