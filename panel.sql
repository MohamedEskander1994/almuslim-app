-- لوحة التحكم: الأقسام والمحتوى
-- شغّل الملف ده مرة واحدة في Supabase → SQL Editor.
-- بي creat جدولين بس، ومش بيلمس أي جدول موجود.

create table if not exists public.sections (
  id         text primary key,
  title      text not null,
  icon       text,
  route      text,
  schema     jsonb not null default '[]'::jsonb,
  sort       int  not null default 1,
  active     boolean not null default true,
  updated_at timestamptz not null default now()
);

create table if not exists public.section_items (
  id         bigserial primary key,
  section_id text not null references public.sections(id) on delete cascade,
  data       jsonb not null default '{}'::jsonb,
  sort       int  not null default 1,
  active     boolean not null default true,
  updated_at timestamptz not null default now()
);

create index if not exists section_items_section_idx on public.section_items (section_id, sort);

-- ---------------------------------------------------------------- الحماية
-- الكتابة مسموحة للأدمن بس، والقراية للكل على العناصر الظاهرة.
-- public.is_admin() لازم تكون موجودة في المشروع (اللوحة بتنادي rpc/is_admin).
-- لو مش موجودة، البلوك ده بيعملها من جدول admins بالإيميل.

create table if not exists public.admins (email text primary key);

do $do$
begin
  if not exists (
    select 1 from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'is_admin'
  ) then
    execute $f$
      create function public.is_admin() returns boolean
      language sql stable security definer set search_path = public as $b$
        select exists (
          select 1 from public.admins a
          where lower(a.email) = lower(coalesce(auth.jwt() ->> 'email', ''))
        );
      $b$;
    $f$;
  end if;
end $do$;

-- لو is_admin() كانت موجودة من قبل، لازم تفضل security definer عشان تقدر تقرا admins بعد القفل
do $do$
begin
  if exists (
    select 1 from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'is_admin' and p.pronargs = 0
  ) then
    execute 'alter function public.is_admin() security definer';
    execute 'alter function public.is_admin() set search_path = public';
  end if;
end $do$;

-- admins: مفيش أي وصول من العميل — لا قراية ولا كتابة ولا تعديل. is_admin() بس هي اللي بتقراها.
alter table public.admins enable row level security;
revoke all on table public.admins from public, anon, authenticated;

-- sections / section_items: قراية للكل، وكتابة للأدمن بس (السياسات تحت)
alter table public.sections      enable row level security;
alter table public.section_items enable row level security;

revoke all on table public.sections, public.section_items from anon;
grant select on table public.sections, public.section_items to anon, authenticated;
grant insert, update, delete on table public.sections, public.section_items to authenticated;

-- المفتاح التسلسلي لـ section_items محتاج إذن للأدمن عشان يقدر يضيف
do $do$
begin
  if exists (
    select 1 from pg_class c join pg_namespace n on n.oid = c.relnamespace
    where n.nspname = 'public' and c.relname = 'section_items_id_seq' and c.relkind = 'S'
  ) then
    execute 'revoke all on sequence public.section_items_id_seq from anon';
    execute 'grant usage, select on sequence public.section_items_id_seq to authenticated';
  end if;
end $do$;

-- is_admin() بتتنادى من سياسة القراية كمان، فمحتاجة تشتغل بمفتاح anon كمان
-- (بترجع false لأي حد مش أدمن، ومش بتكشف أي حاجة من admins)
do $do$
begin
  if exists (
    select 1 from pg_proc p join pg_namespace n on n.oid = p.pronamespace
    where n.nspname = 'public' and p.proname = 'is_admin' and p.pronargs = 0
  ) then
    execute 'grant execute on function public.is_admin() to anon, authenticated';
  end if;
end $do$;

drop policy if exists sections_read on public.sections;
create policy sections_read on public.sections
  for select using (active or public.is_admin());

drop policy if exists sections_write on public.sections;
create policy sections_write on public.sections
  for all using (public.is_admin()) with check (public.is_admin());

drop policy if exists section_items_read on public.section_items;
create policy section_items_read on public.section_items
  for select using (active or public.is_admin());

drop policy if exists section_items_write on public.section_items;
create policy section_items_write on public.section_items
  for all using (public.is_admin()) with check (public.is_admin());

-- ---------------------------------------------------------------- الأقسام الأساسية
-- كل قسم = صف + schema. أي قسم جديد بعد كده = صف واحد، مفيش كود ولا نشر.

insert into public.sections (id, title, icon, route, sort, schema) values
  ('mushaf', 'إعدادات صفحة المصحف', 'quran', '#/quran', 1, '[
    {"k":"label","label":"الاسم في اللوحة","type":"text"},
    {"k":"font","label":"حجم الخط","type":"choice","options":[{"v":"small","label":"صغير"},{"v":"medium","label":"متوسط"},{"v":"large","label":"كبير"}],"default":"medium"},
    {"k":"leading","label":"تباعد السطور","type":"number","default":1.8},
    {"k":"bg","label":"لون الصفحة","type":"color","default":"#fbf5e6"},
    {"k":"active","label":"مفعّل","type":"bool","default":true}
  ]'::jsonb),
  ('khatma', 'خطة الختمة', 'calendar', '#/khatma', 2, '[
    {"k":"label","label":"اسم الخطة","type":"text"},
    {"k":"days","label":"عدد الأيام","type":"number","default":30},
    {"k":"pagesPerDay","label":"صفحات في اليوم","type":"number"},
    {"k":"note","label":"ملاحظة","type":"longtext"}
  ]'::jsonb),
  ('tasmi3', 'التسميع', 'mic', '#/quran', 3, '[
    {"k":"label","label":"العنوان","type":"text"},
    {"k":"surah","label":"السورة","type":"number"},
    {"k":"from","label":"من آية","type":"number"},
    {"k":"to","label":"إلى آية","type":"number"},
    {"k":"hint","label":"تلميح","type":"longtext"}
  ]'::jsonb),
  ('hisn', 'حصن المسلم', 'shield', '#/adhkar', 4, '[
    {"k":"title","label":"الباب","type":"text"},
    {"k":"text","label":"الذكر","type":"longtext"},
    {"k":"count","label":"العدد","type":"number","default":1},
    {"k":"ref","label":"المرجع","type":"text"},
    {"k":"active","label":"ظاهر","type":"bool","default":true}
  ]'::jsonb)
on conflict (id) do nothing;

-- إضافة حسابك كأدمن (بدّل الإيميل):
-- insert into public.admins (email) values ('your@email.com') on conflict do nothing;
