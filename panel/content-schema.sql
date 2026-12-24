-- content-schema.sql — شغّله مرة واحدة في Supabase ← SQL Editor
-- بيضيف جداول المحتوى + bucket التخزين اللي تبويب «المحتوى» في اللوحة بيستخدمهم.
-- ملاحظة: بيستخدم public.is_admin() اللي موجودة في schema.sql الأصلي. لو ظهر خطأ إنها مش موجودة،
-- شغّل schema.sql الأصلي الأول (اللي فيه جدول الأدمن ودالة is_admin).

-- 1) رقم نسخة المحتوى (صف واحد بس)
create table if not exists public.content_state (
  id int primary key default 1 check (id = 1),
  version bigint not null default 1,
  published_at timestamptz not null default now()
);
insert into public.content_state (id, version) values (1, 1) on conflict (id) do nothing;

-- 2) فهرس ملفات المحتوى
-- version = 0 معناها الملف اتغيّر ولسه منتشرش؛ وقت «نشر نسخة جديدة» بيتحطّ عليها رقم النسخة الجديد.
create table if not exists public.content_files (
  path text primary key,
  grp text not null default 'other',
  version bigint not null default 0,
  bytes bigint not null default 0,
  gz_bytes bigint not null default 0,
  sha256 text,
  deleted boolean not null default false,
  updated_at timestamptz not null default now()
);
create index if not exists content_files_version_idx on public.content_files (version);

alter table public.content_state enable row level security;
alter table public.content_files enable row level security;

-- 3) القراءة للكل (التطبيق بيقرا من غير تسجيل دخول)، والكتابة للأدمن بس
drop policy if exists content_state_read on public.content_state;
create policy content_state_read on public.content_state
  for select to anon, authenticated using (true);

drop policy if exists content_state_write on public.content_state;
create policy content_state_write on public.content_state
  for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists content_files_read on public.content_files;
create policy content_files_read on public.content_files
  for select to anon, authenticated using (true);

drop policy if exists content_files_write on public.content_files;
create policy content_files_write on public.content_files
  for all to authenticated using (public.is_admin()) with check (public.is_admin());

-- 4) bucket التخزين (قراءة عامة عشان التطبيق ينزّل من غير تسجيل دخول، وكتابة للأدمن بس)
insert into storage.buckets (id, name, public)
values ('content', 'content', true)
on conflict (id) do update set public = true;

drop policy if exists content_obj_read on storage.objects;
create policy content_obj_read on storage.objects
  for select to anon, authenticated using (bucket_id = 'content');

drop policy if exists content_obj_write on storage.objects;
create policy content_obj_write on storage.objects
  for all to authenticated
  using (bucket_id = 'content' and public.is_admin())
  with check (bucket_id = 'content' and public.is_admin());

-- 5) تأكيد
select 'content_state' as t, count(*) from public.content_state
union all
select 'content_files', count(*) from public.content_files;
