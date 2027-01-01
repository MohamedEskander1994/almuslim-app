// إعدادات الربط بقاعدة البيانات (Supabase).
// المفتاح ده (anon) مصمم يكون علني، والأمان بيتحكم فيه RLS في قاعدة البيانات.
// سيبهم فاضيين والتطبيق هيشتغل بالبيانات اللي جواه عادي.
window.APP_CONFIG = {
  SUPABASE_URL: "https://syxjciwipyirpflovljv.supabase.co",
  SUPABASE_ANON_KEY: "sb_publishable_4z61UsGfbA1NZMWcDaPipQ_d_6jrpi-",
  APP_VERSION: "2.11.133",
  // نقطة نهاية للنشر الفورى (dispatch) — سيبها فاضية لحد ما تتعمل. عمرك ما تحط توكن GitHub هنا:
  // الصفحة دي مفتوحة للكل، وأى توكن فيها يبقى مسروق. التوكن بيتحط فى سيكرت على السيرفر بس.
  DISPATCH_URL: ""
};
