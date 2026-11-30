-- Lucento Shared, inviting with a code (supabase/migrations/20261130120000_shared_join_codes.sql,
-- docs/shared/JOIN_CODES.md). Run with tools/sql-verify (see README.md). Signs in as an Owner, the person they invite,
-- a stranger holding the code, a second person asking, an unverified account, a Free Owner and people who own spaces
-- of their own, and checks that a code only ever lets someone ASK: nobody is in until the Owner admits them.
-- Raises one exception at the end listing every check; the runner reads "VERIFY 0/N failed" as a pass.
do $verify$
declare
  r text[] := '{}';
  v_o uuid := gen_random_uuid(); v_p uuid := gen_random_uuid(); v_x uuid := gen_random_uuid();
  v_q uuid := gen_random_uuid(); v_u uuid := gen_random_uuid(); v_f uuid := gen_random_uuid();
  v_e uuid := gen_random_uuid(); v_b uuid := gen_random_uuid();
  v_r1 uuid := gen_random_uuid(); v_r2 uuid := gen_random_uuid(); v_r3 uuid := gen_random_uuid();
  v_r4 uuid := gen_random_uuid(); v_r5 uuid := gen_random_uuid();
  v_k uuid := gen_random_uuid(); v_y uuid := gen_random_uuid(); v_z uuid := gen_random_uuid();
  v_j jsonb; v_j2 jsonb; v_code text; v_code2 text; v_code3 text; v_code4 text; v_code5 text; v_code6 text;
  v_req uuid; v_req2 uuid; v_req3 uuid; v_inv uuid; v_id uuid;
  v_n integer; v_txt text; v_txt2 text; v_bool boolean;
begin
  -- ======================================================================== fixtures (as postgres)
  create function pg_temp.as_user(p_uid uuid, p_email text) returns void language plpgsql as $f$
  begin
    perform set_config('request.jwt.claims', json_build_object('sub', p_uid, 'role', 'authenticated', 'email', p_email)::text, true);
    perform set_config('role', 'authenticated', true);
  end $f$;

  insert into auth.users (id, email, email_confirmed_at, aud, role) values
    (v_o, 'olivia@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_p, 'pat@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_x, 'stranger@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_q, 'quinn@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_u, 'unverified@lucento-test.invalid', null, 'authenticated', 'authenticated'),
    (v_f, 'free@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_e, 'eve@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_b, 'busy@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_r1, 'r1@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_r2, 'r2@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_r3, 'r3@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_r4, 'r4@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_r5, 'r5@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_k, 'kim@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_y, 'yara@lucento-test.invalid', now(), 'authenticated', 'authenticated'),
    (v_z, 'zed@lucento-test.invalid', now(), 'authenticated', 'authenticated');

  -- Inviting needs the SHARED capability (Lucento Pro, 20261107090000_entitlements.sql); joining never does. The Owner
  -- and the two other space owners hold it; the people asking to join hold nothing, and the Free Owner holds nothing.
  insert into public.entitlements (user_id, source, status, grants, expires_at, note) values
    (v_o, 'GRANT', 'ACTIVE', array['LOCAL_PRO', 'CLOUD', 'AI_PRO', 'SHARED'], now() + interval '30 days', 'suite fixture'),
    (v_e, 'GRANT', 'ACTIVE', array['LOCAL_PRO', 'CLOUD', 'AI_PRO', 'SHARED'], now() + interval '30 days', 'suite fixture'),
    (v_b, 'GRANT', 'ACTIVE', array['LOCAL_PRO', 'CLOUD', 'AI_PRO', 'SHARED'], now() + interval '30 days', 'suite fixture'),
    (v_y, 'GRANT', 'ACTIVE', array['LOCAL_PRO', 'CLOUD', 'AI_PRO', 'SHARED'], now() + interval '30 days', 'suite fixture'),
    (v_z, 'GRANT', 'ACTIVE', array['LOCAL_PRO', 'CLOUD', 'AI_PRO', 'SHARED'], now() + interval '30 days', 'suite fixture');

  -- ======================================================================== privileges
  select bool_and(not has_function_privilege('anon', f, 'execute') and has_function_privilege('authenticated', f, 'execute'))
    into v_bool
    from unnest(array[
      'public.create_space_join_code()', 'public.withdraw_space_join_code()', 'public.admit_join_request(uuid)',
      'public.turn_away_join_request(uuid)', 'public.peek_space_join_code(text)', 'public.request_to_join_space(text, text)',
      'public.cancel_join_request(uuid)', 'public.get_my_shared_space()'
    ]) f;
  r := r || (case when v_bool then 'ok  P1 the seven new RPCs and get_my_shared_space: signed-in users only, never anon'
                  else 'FAIL P1 RPC privileges' end);
  select bool_and(not has_function_privilege('authenticated', f, 'execute') and not has_function_privilege('anon', f, 'execute'))
    into v_bool
    from unnest(array['lucento_private.email_hint(text)', 'lucento_private.end_join_codes(uuid, text)']) f;
  r := r || (case when v_bool then 'ok  P2 private helpers: owner only' else 'FAIL P2 helper privileges' end);
  select bool_and(not has_table_privilege(role, t, 'select') and not has_table_privilege(role, t, 'insert')
                  and not has_table_privilege(role, t, 'update') and not has_table_privilege(role, t, 'delete')
                  and not has_table_privilege(role, t, 'truncate'))
    into v_bool
    from unnest(array['public.space_join_codes', 'public.space_join_requests']) t, unnest(array['anon', 'authenticated']) role;
  r := r || (case when v_bool then 'ok  P3 code and request tables are RPC-only: no client role reads or writes them'
                  else 'FAIL P3 table privileges' end);
  select count(*) into v_n from pg_policies where schemaname = 'public' and tablename in ('space_join_codes', 'space_join_requests');
  select bool_and(c.relrowsecurity) into v_bool from pg_class c
    where c.oid in ('public.space_join_codes'::regclass, 'public.space_join_requests'::regclass);
  r := r || (case when v_n = 0 and v_bool then 'ok  P4 RLS on with no policy: even a stray grant would show nothing'
                  else 'FAIL P4 policies=' || v_n end);

  -- ======================================================================== the Owner makes a code
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  begin
    perform public.create_space_join_code();
    r := r || 'FAIL J0 code before a space';
  exception when others then
    r := r || (case when sqlerrm like '%no_space%' then 'ok  J0 a code needs a Shared Space first' else 'FAIL J0 ' || sqlerrm end);
  end;
  perform public.create_shared_space('Olivia');
  -- An email invitation from an older app version, still waiting: a new code withdraws it (one way in at a time).
  v_inv := public.create_space_invite('someone@lucento-test.invalid');
  v_j := public.create_space_join_code();
  v_code := v_j->>'code';
  r := r || (case when v_code ~ '^[A-Za-z0-9_-]{22}$'
                       and (v_j->>'expires_at')::timestamptz between now() + interval '6 days 23 hours' and now() + interval '7 days 1 minute'
                  then 'ok  J1 code: 22 url-safe characters, valid seven days'
                  else 'FAIL J1 ' || v_j::text end);
  select status into v_txt from public.space_invites where id = v_inv;
  r := r || (case when v_txt = 'revoked' then 'ok  J2 a new code withdraws the email invitation still waiting' else 'FAIL J2 invite=' || coalesce(v_txt, 'null') end);
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->'join_code'->>'code' = v_code and jsonb_array_length(v_j->'join_requests') = 0
                       and v_j ? 'invites' and v_j ? 'members' and v_j ? 'received' and v_j ? 'owner_email' and v_j ? 'max_partners'
                  then 'ok  J3 the Owner reads their code back (any of their phones); every older key is still there'
                  else 'FAIL J3 ' || v_j::text end);
  begin
    perform public.peek_space_join_code(v_code);
    r := r || 'FAIL J4 owner peeked own code';
  exception when others then
    r := r || (case when sqlerrm like '%own_code%' then 'ok  J4 own code refused' else 'FAIL J4 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- ======================================================================== someone holding the code
  perform pg_temp.as_user(v_x, 'stranger@lucento-test.invalid');
  begin
    select count(*) into v_n from public.space_join_codes;
    r := r || 'FAIL J5 a stranger read the codes table';
  exception when others then
    r := r || (case when sqlstate = '42501' then 'ok  J5 nobody reads codes directly' else 'FAIL J5 ' || sqlstate end);
  end;
  v_j := public.peek_space_join_code(v_code);
  r := r || (case when v_j->>'owner_label' = 'Olivia' and v_j->>'owner_email_hint' = 'o•••@lucento-test.invalid'
                       and not (v_j ? 'owner_id') and not (v_j ? 'code') and not (v_j ? 'owner_email')
                       and v_j->'request' = 'null'::jsonb
                  then 'ok  J6 peeking shows the Owner''s name and an email hint only'
                  else 'FAIL J6 ' || v_j::text end);
  begin
    perform public.peek_space_join_code('not-a-real-code-at-all');
    r := r || 'FAIL J7 unknown code peeked';
  exception when others then
    r := r || (case when sqlerrm like '%code_invalid%' then 'ok  J7 unknown code: code_invalid' else 'FAIL J7 ' || sqlerrm end);
  end;
  begin
    insert into public.space_join_requests (code_id, owner_id, requester_id) select id, owner_id, v_x from public.space_join_codes;
    r := r || 'FAIL J8 direct insert of a request';
  exception when others then
    r := r || (case when sqlstate = '42501' then 'ok  J8 requests can''t be written directly (no grant)' else 'FAIL J8 ' || sqlstate || ' ' || sqlerrm end);
  end;
  execute 'reset role';

  perform pg_temp.as_user(v_u, 'unverified@lucento-test.invalid');
  begin
    perform public.request_to_join_space(v_code, 'Unverified');
    r := r || 'FAIL J9 unverified account asked';
  exception when others then
    r := r || (case when sqlerrm like '%email_unverified%' then 'ok  J9 asking needs a verified email' else 'FAIL J9 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- ======================================================================== Pat asks; Olivia sees it
  perform pg_temp.as_user(v_p, 'pat@lucento-test.invalid');
  v_j := public.request_to_join_space(v_code, 'Pat');
  v_req := (v_j->>'id')::uuid;
  v_j2 := public.request_to_join_space(v_code, 'Pat P');
  r := r || (case when v_j->>'status' = 'pending' and v_j->>'owner_label' = 'Olivia' and (v_j2->>'id')::uuid = v_req
                       and v_j2->>'label' = 'Pat P'
                  then 'ok  J10 asking (a Free account) waits; asking again returns the same request with the new name'
                  else 'FAIL J10 ' || v_j::text || ' / ' || v_j2::text end);
  v_j := public.peek_space_join_code(v_code);
  r := r || (case when (v_j->'request'->>'id')::uuid = v_req then 'ok  J11 peeking again shows the request waiting' else 'FAIL J11 ' || v_j::text end);
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->>'role' is null and v_j->'my_requests'->0->>'status' = 'pending'
                       and v_j->'my_requests'->0->>'owner_label' = 'Olivia' and not (v_j ? 'join_code')
                  then 'ok  J12 the person asking sees their request in get_my_shared_space'
                  else 'FAIL J12 ' || v_j::text end);
  select count(*) into v_n from public.space_members where partner_id = v_p;
  r := r || (case when v_n = 0 then 'ok  J13 asking shares nothing yet' else 'FAIL J13 member before admission' end);
  begin
    perform public.admit_join_request(v_req);
    r := r || 'FAIL J14 requester admitted themselves';
  exception when others then
    r := r || (case when sqlerrm like '%request_not_found%' then 'ok  J14 the person asking can''t let themselves in' else 'FAIL J14 ' || sqlerrm end);
  end;
  execute 'reset role';

  perform pg_temp.as_user(v_x, 'stranger@lucento-test.invalid');
  begin
    perform public.admit_join_request(v_req);
    r := r || 'FAIL J15 stranger admitted a request';
  exception when others then
    r := r || (case when sqlerrm like '%request_not_found%' then 'ok  J15 nobody but the Owner admits' else 'FAIL J15 ' || sqlerrm end);
  end;
  begin
    perform public.cancel_join_request(v_req);
    r := r || 'FAIL J16 stranger cancelled someone''s request';
  exception when others then
    r := r || (case when sqlerrm like '%request_not_found%' then 'ok  J16 nobody but the person asking cancels' else 'FAIL J16 ' || sqlerrm end);
  end;
  begin
    select count(*) into v_n from public.space_join_requests;
    r := r || 'FAIL J17 a stranger read the requests table';
  exception when others then
    r := r || (case when sqlstate = '42501' then 'ok  J17 nobody reads requests directly' else 'FAIL J17 ' || sqlstate end);
  end;
  execute 'reset role';

  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  v_req2 := (public.request_to_join_space(v_code, 'Quinn')->>'id')::uuid;
  execute 'reset role';

  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  select string_agg(e->>'email' || ':' || (e->>'label'), ',' order by e->>'created_at') into v_txt
    from jsonb_array_elements(v_j->'join_requests') e;
  r := r || (case when v_txt = 'pat@lucento-test.invalid:Pat P,quinn@lucento-test.invalid:Quinn'
                  then 'ok  J18 the Owner sees each request''s name and verified email'
                  else 'FAIL J18 ' || coalesce(v_txt, 'null') end);
  begin
    update public.space_join_codes set expires_at = now() + interval '1 year';
    r := r || 'FAIL J19 owner updated a code directly';
  exception when others then
    r := r || (case when sqlstate = '42501' then 'ok  J19 codes can''t be changed directly, even by their Owner' else 'FAIL J19 ' || sqlstate end);
  end;

  -- Olivia lets Pat in.
  v_id := public.admit_join_request(v_req);
  execute 'reset role';
  select count(*) into v_n from public.space_members where owner_id = v_o and partner_id = v_p and partner_label = 'Pat P'
    and partner_email = 'pat@lucento-test.invalid';
  select status into v_txt from public.space_join_requests where id = v_req;
  select status into v_txt2 from public.space_join_requests where id = v_req2;
  r := r || (case when v_id = v_p and v_n = 1 and v_txt = 'admitted' and v_txt2 = 'expired'
                       and (select status from public.space_join_codes where code = v_code) = 'used'
                  then 'ok  J20 admitting: membership, request admitted, code used, the other request ended — together'
                  else 'FAIL J20 id=' || coalesce(v_id::text, 'null') || ' n=' || v_n || ' ' || coalesce(v_txt, 'null') || '/' || coalesce(v_txt2, 'null') end);

  perform pg_temp.as_user(v_p, 'pat@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->>'role' = 'PARTNER' and (v_j->>'owner_id')::uuid = v_o and v_j->'join_code' = 'null'::jsonb
                       and jsonb_array_length(v_j->'join_requests') = 0 and v_j->'my_requests'->0->>'status' = 'admitted'
                  then 'ok  J21 Pat is a Partner now; a Partner never sees the code or requests'
                  else 'FAIL J21 ' || v_j::text end);
  execute 'reset role';

  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  begin
    perform public.peek_space_join_code(v_code);
    r := r || 'FAIL J22 used code still peeks';
  exception when others then
    r := r || (case when sqlerrm like '%code_invalid%' then 'ok  J22 a used code stops working' else 'FAIL J22 ' || sqlerrm end);
  end;
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->'my_requests'->0->>'status' = 'expired' then 'ok  J23 the other person learns their request ended'
                  else 'FAIL J23 ' || v_j::text end);
  execute 'reset role';

  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  begin
    perform public.create_space_join_code();
    r := r || 'FAIL J24 code with the space full';
  exception when others then
    r := r || (case when sqlerrm like '%space_full%' then 'ok  J24 no new code while the one place is taken' else 'FAIL J24 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- A Partner can't ask to join somewhere else.
  perform pg_temp.as_user(v_e, 'eve@lucento-test.invalid');
  perform public.create_shared_space('Eve');
  v_code6 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_p, 'pat@lucento-test.invalid');
  begin
    perform public.request_to_join_space(v_code6, 'Pat');
    r := r || 'FAIL J25 partner asked elsewhere';
  exception when others then
    r := r || (case when sqlerrm like '%already_partner%' then 'ok  J25 a Partner can''t ask to join another space' else 'FAIL J25 ' || sqlerrm end);
  end;
  execute 'reset role';
  perform pg_temp.as_user(v_e, 'eve@lucento-test.invalid');
  perform public.withdraw_space_join_code();
  execute 'reset role';
  r := r || (case when (select count(*) from public.space_join_codes where owner_id = v_e and status = 'active') = 0
                  then 'ok  J26 withdrawing stops the code' else 'FAIL J26 still active' end);

  -- ======================================================================== "Not them", cancelling, replacing, expiry
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.remove_space_partner(v_p);
  v_code2 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_x, 'stranger@lucento-test.invalid');
  v_req3 := (public.request_to_join_space(v_code2, 'Not Pat')->>'id')::uuid;
  execute 'reset role';
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  v_req2 := (public.request_to_join_space(v_code2, 'Quinn')->>'id')::uuid;
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.turn_away_join_request(v_req3);
  v_j := public.get_my_shared_space();
  execute 'reset role';
  r := r || (case when (select status from public.space_join_requests where id = v_req3) = 'turned_away'
                       and (select status from public.space_join_requests where id = v_req2) = 'expired'
                       and (select status from public.space_join_codes where code = v_code2) = 'withdrawn'
                       and v_j->'join_code' = 'null'::jsonb
                       and not exists (select 1 from public.space_members where partner_id = v_x)
                  then 'ok  J27 "Not them": turned away, the code stops working, the others waiting end'
                  else 'FAIL J27 ' || v_j::text end);
  perform pg_temp.as_user(v_x, 'stranger@lucento-test.invalid');
  begin
    perform public.request_to_join_space(v_code2, 'Not Pat');
    r := r || 'FAIL J28 turned-away code reused';
  exception when others then
    r := r || (case when sqlerrm like '%code_invalid%' then 'ok  J28 the turned-away code can''t be used again' else 'FAIL J28 ' || sqlerrm end);
  end;
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->'my_requests'->0->>'status' = 'turned_away' then 'ok  J29 the person turned away is told'
                  else 'FAIL J29 ' || v_j::text end);
  execute 'reset role';

  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_code3 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  v_req2 := (public.request_to_join_space(v_code3, 'Quinn')->>'id')::uuid;
  perform public.cancel_join_request(v_req2);
  begin
    perform public.cancel_join_request(v_req2);
    r := r || 'FAIL J30 cancelled twice';
  exception when others then
    r := r || (case when sqlerrm like '%request_cancelled%' then 'ok  J30 cancelling: the request stops waiting (twice says so)' else 'FAIL J30 ' || sqlerrm end);
  end;
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  begin
    perform public.admit_join_request(v_req2);
    r := r || 'FAIL J31 admitted a cancelled request';
  exception when others then
    r := r || (case when sqlerrm like '%request_cancelled%' and jsonb_array_length(v_j->'join_requests') = 0
                    then 'ok  J31 a cancelled request can''t be admitted and isn''t listed' else 'FAIL J31 ' || sqlerrm end);
  end;
  v_code4 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  begin
    perform public.peek_space_join_code(v_code3);
    r := r || 'FAIL J32 replaced code still works';
  exception when others then
    r := r || (case when sqlerrm like '%code_invalid%' then 'ok  J32 a new code replaces the old one' else 'FAIL J32 ' || sqlerrm end);
  end;
  v_req2 := (public.request_to_join_space(v_code4, 'Quinn')->>'id')::uuid;
  execute 'reset role';
  update public.space_join_codes set expires_at = now() - interval '1 minute' where code = v_code4;
  perform pg_temp.as_user(v_r1, 'r1@lucento-test.invalid');
  begin
    perform public.request_to_join_space(v_code4, 'Late');
    r := r || 'FAIL J33 expired code accepted a request';
  exception when others then
    r := r || (case when sqlerrm like '%code_invalid%' then 'ok  J33 an expired code takes no request' else 'FAIL J33 ' || sqlerrm end);
  end;
  execute 'reset role';
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  r := r || (case when v_j->'my_requests'->0->>'status' = 'expired' then 'ok  J34 a request on an expired code reads expired'
                  else 'FAIL J34 ' || v_j::text end);
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  begin
    perform public.admit_join_request(v_req2);
    r := r || 'FAIL J35 admitted on an expired code';
  exception when others then
    r := r || (case when sqlerrm like '%request_expired%' and v_j->'join_code' = 'null'::jsonb
                    then 'ok  J35 nobody is admitted on an expired code' else 'FAIL J35 ' || sqlerrm end);
  end;

  -- At most five people wait on one code.
  v_code5 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_r1, 'r1@lucento-test.invalid'); perform public.request_to_join_space(v_code5, 'R1'); execute 'reset role';
  perform pg_temp.as_user(v_r2, 'r2@lucento-test.invalid'); perform public.request_to_join_space(v_code5, 'R2'); execute 'reset role';
  perform pg_temp.as_user(v_r3, 'r3@lucento-test.invalid'); perform public.request_to_join_space(v_code5, 'R3'); execute 'reset role';
  perform pg_temp.as_user(v_r4, 'r4@lucento-test.invalid'); perform public.request_to_join_space(v_code5, 'R4'); execute 'reset role';
  perform pg_temp.as_user(v_r5, 'r5@lucento-test.invalid'); perform public.request_to_join_space(v_code5, 'R5'); execute 'reset role';
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  begin
    perform public.request_to_join_space(v_code5, 'Quinn');
    r := r || 'FAIL J36 sixth request accepted';
  exception when others then
    r := r || (case when sqlerrm like '%too_many_requests%' then 'ok  J36 at most five requests wait on one code' else 'FAIL J36 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- ======================================================================== people with a space of their own
  -- Busy: a space with a code out can't ask to join someone else's.
  perform pg_temp.as_user(v_b, 'busy@lucento-test.invalid');
  perform public.create_shared_space('Busy');
  perform public.create_space_join_code();
  begin
    perform public.request_to_join_space(v_code5, 'Busy');
    r := r || 'FAIL J37 owner with a code out asked';
  exception when others then
    r := r || (case when sqlerrm like '%owns_space%' then 'ok  J37 a space with a code out must be ended before asking elsewhere' else 'FAIL J37 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- Eve owns an empty space (her code was withdrawn): she may ask, and admitting her closes it.
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_code5 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_e, 'eve@lucento-test.invalid');
  v_req := (public.request_to_join_space(v_code5, 'Eve')->>'id')::uuid;
  execute 'reset role';
  -- Meanwhile Eve puts a code out again: the Owner's admission checks again and refuses.
  perform pg_temp.as_user(v_e, 'eve@lucento-test.invalid');
  perform public.create_space_join_code();
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  begin
    perform public.admit_join_request(v_req);
    r := r || 'FAIL J38 admitted someone whose own space has a code out';
  exception when others then
    r := r || (case when sqlerrm like '%requester_owns_space%' then 'ok  J38 admission checks the person''s own space again' else 'FAIL J38 ' || sqlerrm end);
  end;
  execute 'reset role';
  perform pg_temp.as_user(v_e, 'eve@lucento-test.invalid');
  perform public.withdraw_space_join_code();
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_id := public.admit_join_request(v_req);
  execute 'reset role';
  r := r || (case when v_id = v_e and exists (select 1 from public.space_members where owner_id = v_o and partner_id = v_e)
                       and not exists (select 1 from public.shared_spaces where owner_id = v_e)
                  then 'ok  J39 admitting someone with an empty space of their own closes it'
                  else 'FAIL J39' end);

  -- ======================================================================== Free Owners
  perform pg_temp.as_user(v_f, 'free@lucento-test.invalid');
  perform public.create_shared_space('Free');
  begin
    perform public.create_space_join_code();
    r := r || 'FAIL J40 Free owner made a code';
  exception when others then
    r := r || (case when sqlerrm like '%space_full%' then 'ok  J40 on Free there is no place, so no code' else 'FAIL J40 ' || sqlerrm end);
  end;
  execute 'reset role';
  -- A code made while on Pro, after the plan lapsed: asking is refused (the server's limit is 0).
  insert into public.space_join_codes (owner_id, code, expires_at) values (v_f, 'lapsedPlanCode0000000001', now() + interval '1 day');
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  begin
    perform public.request_to_join_space('lapsedPlanCode0000000001', 'Quinn');
    r := r || 'FAIL J41 asked into a lapsed space';
  exception when others then
    r := r || (case when sqlerrm like '%space_not_open%' then 'ok  J41 a space whose plan lapsed takes no request' else 'FAIL J41 ' || sqlerrm end);
  end;
  execute 'reset role';

  -- ======================================================================== architecture review, 2026-11-30
  -- Pat (still free, removed earlier) and Quinn start clean for these checks.
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.remove_space_partner(v_e);
  v_code := public.create_space_join_code()->>'code';
  execute 'reset role';

  -- F1: the person asking can't read their own request row (and so never the Owner's account id).
  perform pg_temp.as_user(v_k, 'kim@lucento-test.invalid');
  v_req := (public.request_to_join_space(v_code, 'Kim')->>'id')::uuid;
  begin
    select owner_id into v_id from public.space_join_requests where id = v_req;
    r := r || 'FAIL J43 requester read owner_id';
  exception when others then
    r := r || (case when sqlstate = '42501' then 'ok  J43 the person asking can''t read the Owner''s account id from the table' else 'FAIL J43 ' || sqlstate end);
  end;

  -- F3/F6: asking, cancelling and asking again reuses one row (and renames it).
  perform public.cancel_join_request(v_req);
  v_j := public.request_to_join_space(v_code, 'Kim K');
  execute 'reset role';
  select count(*) into v_n from public.space_join_requests where requester_id = v_k and code_id = (select id from public.space_join_codes where code = v_code);
  r := r || (case when v_n = 1 and (v_j->>'id')::uuid = v_req and v_j->>'status' = 'pending' and v_j->>'label' = 'Kim K'
                  then 'ok  J44 asking again after cancelling brings back the same request (no new rows)'
                  else 'FAIL J44 rows=' || v_n || ' ' || v_j::text end);

  -- F11: names lose control and direction characters.
  perform pg_temp.as_user(v_k, 'kim@lucento-test.invalid');
  v_j := public.request_to_join_space(v_code, 'Ki' || chr(8238) || 'm' || chr(10) || ' X' || chr(8203));
  execute 'reset role';
  r := r || (case when v_j->>'label' = 'Kim X' then 'ok  J45 control and direction characters are taken out of names'
                  else 'FAIL J45 label=' || coalesce(v_j->>'label', 'null') end);

  -- F2/F5: Kim also asks Yara; Yara lets Kim in. Olivia's list leaves Kim out, Kim's request to Olivia reads expired,
  -- and admitting it says Kim shares someone else's finances. Olivia's own rows were never written by Yara's admission.
  perform pg_temp.as_user(v_y, 'yara@lucento-test.invalid');
  perform public.create_shared_space('Yara');
  v_code2 := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_k, 'kim@lucento-test.invalid');
  v_req2 := (public.request_to_join_space(v_code2, 'Kim')->>'id')::uuid;
  execute 'reset role';
  perform pg_temp.as_user(v_y, 'yara@lucento-test.invalid');
  perform public.admit_join_request(v_req2);
  execute 'reset role';
  select status into v_txt from public.space_join_requests where id = v_req;
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  begin
    perform public.admit_join_request(v_req);
    r := r || 'FAIL J46 admitted a Partner of another space';
  exception when others then
    r := r || (case when sqlerrm like '%requester_in_other_space%' and v_txt = 'pending' and jsonb_array_length(v_j->'join_requests') = 0
                    then 'ok  J46 someone let in elsewhere drops off the list, and admitting them says why (no cross-space writes)'
                    else 'FAIL J46 ' || sqlerrm || ' row=' || coalesce(v_txt, 'null') || ' ' || (v_j->'join_requests')::text end);
  end;
  execute 'reset role';
  perform pg_temp.as_user(v_k, 'kim@lucento-test.invalid');
  v_j := public.get_my_shared_space();
  execute 'reset role';
  select string_agg(e->>'status', ',' order by e->>'created_at') into v_txt2 from jsonb_array_elements(v_j->'my_requests') e;
  r := r || (case when v_j->>'role' = 'PARTNER' and v_txt2 like '%expired%' and v_txt2 like '%admitted%'
                  then 'ok  J47 the other request reads expired for the person let in elsewhere'
                  else 'FAIL J47 ' || coalesce(v_txt2, 'null') end);

  -- F4 + F9: an email invitation (older app) waiting beside a code is withdrawn when someone is let in; one that had
  -- already run out reads expired when a new code is made.
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_inv := public.create_space_invite('later@lucento-test.invalid');
  execute 'reset role';
  perform pg_temp.as_user(v_z, 'zed@lucento-test.invalid');
  v_req3 := (public.request_to_join_space(v_code, 'Zed')->>'id')::uuid;
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.admit_join_request(v_req3);
  execute 'reset role';
  select status into v_txt from public.space_invites where id = v_inv;
  r := r || (case when v_txt = 'revoked' then 'ok  J48 letting someone in withdraws an email invitation still waiting'
                  else 'FAIL J48 invite=' || coalesce(v_txt, 'null') end);
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.remove_space_partner(v_z);
  v_inv := public.create_space_invite('stale@lucento-test.invalid');
  execute 'reset role';
  update public.space_invites set expires_at = now() - interval '1 minute' where id = v_inv;
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_code := public.create_space_join_code()->>'code';
  execute 'reset role';
  select status into v_txt from public.space_invites where id = v_inv;
  r := r || (case when v_txt = 'expired' then 'ok  J49 an invitation that ran out reads expired, not withdrawn'
                  else 'FAIL J49 invite=' || coalesce(v_txt, 'null') end);

  -- F10: "Not them" a moment after the person cancelled still retires the code.
  perform pg_temp.as_user(v_z, 'zed@lucento-test.invalid');
  v_req3 := (public.request_to_join_space(v_code, 'Zed')->>'id')::uuid;
  perform public.cancel_join_request(v_req3);
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.turn_away_join_request(v_req3);
  v_j := public.get_my_shared_space();
  execute 'reset role';
  r := r || (case when v_j->'join_code' = 'null'::jsonb and (select status from public.space_join_codes where code = v_code) = 'withdrawn'
                       and (select status from public.space_join_requests where id = v_req3) = 'cancelled'
                  then 'ok  J50 "Not them" retires the code even after the person cancelled'
                  else 'FAIL J50 ' || v_j::text end);

  -- F6: so many codes and requests a day at most (plan_limits, lowered here).
  insert into lucento_private.plan_limits (key, value_int) values ('join_codes_daily', 1), ('join_requests_daily', 1)
    on conflict (key) do update set value_int = excluded.value_int;
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  begin
    perform public.create_space_join_code();
    r := r || 'FAIL J51 code over the daily limit';
  exception when others then
    r := r || (case when sqlerrm like '%code_limit%' then 'ok  J51 codes per day are capped (plan_limits join_codes_daily)' else 'FAIL J51 ' || sqlerrm end);
  end;
  execute 'reset role';
  insert into lucento_private.plan_limits (key, value_int) values ('join_codes_daily', 20)
    on conflict (key) do update set value_int = excluded.value_int;
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  v_code := public.create_space_join_code()->>'code';
  execute 'reset role';
  perform pg_temp.as_user(v_k, 'kim@lucento-test.invalid');
  perform public.leave_shared_space();
  begin
    perform public.request_to_join_space(v_code, 'Kim');
    r := r || 'FAIL J52 request over the daily limit';
  exception when others then
    r := r || (case when sqlerrm like '%request_limit%' then 'ok  J52 requests per day are capped (plan_limits join_requests_daily)' else 'FAIL J52 ' || sqlerrm end);
  end;
  execute 'reset role';
  delete from lucento_private.plan_limits where key in ('join_codes_daily', 'join_requests_daily');

  -- ======================================================================== closing a space takes its codes with it
  perform pg_temp.as_user(v_q, 'quinn@lucento-test.invalid');
  perform public.request_to_join_space(v_code, 'Quinn');
  execute 'reset role';
  perform pg_temp.as_user(v_o, 'olivia@lucento-test.invalid');
  perform public.close_shared_space();
  execute 'reset role';
  r := r || (case when not exists (select 1 from public.space_join_codes where owner_id = v_o)
                       and not exists (select 1 from public.space_join_requests where owner_id = v_o)
                  then 'ok  J42 closing the space removes its codes and requests'
                  else 'FAIL J42' end);

  raise exception E'VERIFY %/% failed\n%',
    (select count(*) from unnest(r) x where x like 'FAIL%'), array_length(r, 1), array_to_string(r, E'\n');
end
$verify$;
