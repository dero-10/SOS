-- SOS demo community: 9 helpers, 7 students, 7 public requests with helper replies, and 13 reviews.
-- Run once in the SQL Editor AFTER schema.sql. The request/reply/review part skips itself when requests already exist.
-- The people are fake auth users (no password, cannot log in) with @seed.sos.invalid emails.
-- The three "always online" helpers get last_seen_at far in the future so they show as Online in demos.

do $$
declare
  p record; uid uuid; rid bigint; h text; i int;
begin
  for p in select * from (values
    ('Chris','chris','Product Design','Universitas Pelita Harapan', array['Design','UI/UX','Graphic Design','Adobe Illustrator','Adobe Photoshop'], true, true),
    ('Faith','faith','Visual communication design','Universitas Pelita Harapan', array['Design','Graphic Design','Illustration'], true, true),
    ('John','john','Product design','University of Somerset', array['Design','3D Modeling','Adobe Photoshop'], true, true),
    ('Mary','mary','Product design','Universitas Pelita Harapan', array['Design','Product design','3D Modeling'], true, false),
    ('User 2','user2','Product design','Universitas Pelita Harapan', array['Design','UI/UX'], true, false),
    ('Abby','abby','English Literature','Universitas Pelita Harapan', array['Writing'], true, false),
    ('William','william','Informatics','Universitas Pelita Harapan', array['Programming'], true, false),
    ('Coco','coco','Mathematics','Universitas Pelita Harapan', array['Math'], true, false),
    ('Billy','billy','Fine Arts','Universitas Pelita Harapan', array['Illustration','Graphic Design'], true, false),
    ('Joshua','joshua','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Sarah','sarah','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Daniel','daniel','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Mia','mia','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Kevin','kevin','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Nadia','nadia','Design','Universitas Pelita Harapan', array[]::text[], false, false),
    ('Rafi','rafi','Design','Universitas Pelita Harapan', array[]::text[], false, false)
  ) as t(name, slug, major, uni, skills, is_helper, always_online)
  loop
    if not exists (select 1 from auth.users where email = p.slug || '@seed.sos.invalid') then
      uid := gen_random_uuid();
      insert into auth.users (instance_id,id,aud,role,email,encrypted_password,email_confirmed_at,raw_app_meta_data,raw_user_meta_data,created_at,updated_at,confirmation_token,recovery_token,email_change,email_change_token_new)
      values ('00000000-0000-0000-0000-000000000000', uid, 'authenticated','authenticated', p.slug || '@seed.sos.invalid', '', now(),
              '{"provider":"email","providers":["email"]}'::jsonb, jsonb_build_object('name', p.name), now(), now(), '','','','');
      update public.profiles
         set major = p.major, university = p.uni, skills = p.skills, is_helper = p.is_helper,
             portfolio = case when p.is_helper then 'Portfolio' || replace(p.name,' ','') || '.com' else '' end,
             linkedin_url = 'https://www.linkedin.com',
             last_seen_at = case when p.always_online then '2099-01-01'::timestamptz else now() - interval '5 hours' end
       where id = uid;
    end if;
  end loop;

  if not exists (select 1 from public.requests limit 1) then
    -- community requests with helper replies
    for p in select * from (values
      ('joshua','Need help with mobile UI design','I want to create a clean and modern homepage layout but don''t know how to structure it properly.', array['Design','UI/UX'], 0, 3, 15000, 300, array['chris','faith','john','user2']),
      ('sarah','How to make a UI Kit?','I''m new to design systems and want to build a reusable UI kit in Figma for my class project.', array['Design','UI/UX'], 1, 1, 15000, 240, array['faith','mary','chris']),
      ('daniel','Make an illustration for a project','I need a flat illustration of a study group for my project cover page.', array['Design','Illustration'], 2, 0, 250000, 180, array['billy','mary']),
      ('mia','I need critiques for my final design project','Looking for honest feedback on the layout and colors of my final design project.', array['Design','Graphic Design'], 0, 1, 15000, 120, array['chris']),
      ('kevin','Make a landing page for my app','I have the copy and branding ready and need a responsive landing page designed.', array['Design','UI/UX'], 2, 14, 100000, 90, array['john','chris','faith']),
      ('nadia','Proofread my scholarship essay','Please check grammar and flow of my 800 word scholarship essay.', array['Writing'], 1, 4, 30000, 70, array['abby']),
      ('rafi','Explain Kotlin coroutines scopes','I keep mixing up viewModelScope and GlobalScope in my Android project.', array['Programming'], 0, 2, 20000, 40, array['william'])
    ) as t(author, title, details, tags, est, days, budget, ago_min, repliers)
    loop
      insert into public.requests (user_id, title, details, tags, estimated_time, deadline, budget, created_at)
      values ((select id from public.profiles where email = p.author || '@seed.sos.invalid'), p.title, p.details, p.tags, p.est,
              current_date + p.days, p.budget, now() - (p.ago_min || ' minutes')::interval)
      returning id into rid;
      i := 0;
      foreach h in array p.repliers loop
        i := i + 1;
        insert into public.replies (request_id, author_id, message, link, created_at)
        values (rid, (select id from public.profiles where email = h || '@seed.sos.invalid'),
                'Hi, I can help with this. Here is my portfolio, feel free to check it first.',
                'Portfolio' || initcap(h) || '.com', now() - (p.ago_min || ' minutes')::interval + (i * 10 || ' minutes')::interval);
      end loop;
    end loop;

    -- finished helps: private done requests + reviews (they feed helper_stats and "Recent Helps")
    for p in select * from (values
      ('chris','Modern Landing Page Design', array['Design','UI/UX'], 2, 5),
      ('chris','Build landing page', array['Design','UI/UX'], 7, 5),
      ('chris','Logo design review', array['Design','Graphic Design'], 14, 5),
      ('faith','Poster layout feedback', array['Design','Graphic Design'], 3, 5),
      ('faith','Children''s book illustration', array['Design','Illustration'], 10, 5),
      ('john','3D product mockup', array['Design','3D Modeling'], 4, 5),
      ('john','Photo retouching', array['Design','Adobe Photoshop'], 12, 4),
      ('mary','Product sketch critique', array['Design','Product design'], 5, 5),
      ('user2','Mobile app wireframes', array['Design','UI/UX'], 6, 5),
      ('abby','Essay proofreading', array['Writing'], 2, 5),
      ('william','Fix Kotlin coroutine bug', array['Programming'], 3, 5),
      ('coco','Calculus problem set', array['Math'], 8, 5),
      ('billy','Character illustration', array['Illustration'], 9, 4)
    ) as t(helper, title, tags, days_ago, stars)
    loop
      insert into public.requests (user_id, helper_id, title, details, tags, deadline, budget, status, created_at)
      values ((select id from public.profiles where email = 'joshua@seed.sos.invalid'),
              (select id from public.profiles where email = p.helper || '@seed.sos.invalid'),
              p.title, 'Completed help request.', p.tags, current_date, 0, 'done', now() - (p.days_ago || ' days')::interval)
      returning id into rid;
      insert into public.reviews (request_id, helper_id, reviewer_id, stars, title, tags, created_at)
      values (rid, (select id from public.profiles where email = p.helper || '@seed.sos.invalid'),
              (select id from public.profiles where email = 'joshua@seed.sos.invalid'),
              p.stars, p.title, p.tags, now() - (p.days_ago || ' days')::interval);
    end loop;
  end if;
end $$;
