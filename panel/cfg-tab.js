/* ---------------- إعدادات التطبيق (app_config) ----------------
   مستند واحد بيوصل للتطبيق: اسم التطبيق، سطر التواصل، رابط الخصوصية،
   دوائر الرئيسية، تبويبات الشريط السفلي، ونصوص الواجهة. */
var CFG_CIRCLES = [
  ['prayer','الصلاة'],['quran','القرآن'],['hadith','الحديث'],['tasbeeh','المسبحة'],
  ['tasmee','التسميع'],['qibla','القبلة'],['podcast','بودكاست'],['library','المكتبة']
];
var CFG_TABS = [['home','الرئيسية'],['prayer','الصلاة'],['quran','القرآن'],['adhkar','الأذكار'],['radio','الإذاعة']];
var CFG_APP = {
  name: 'المُسْلِم',
  contactName: 'محمد السيد إسكندر',
  contactPhone: '01013940384',
  privacyUrl: 'https://mohamedeskander1994.github.io/almuslim-app/privacy.html'
};

function cfgNormalize(doc){
  doc = doc || {};
  var app = doc.app || {};
  function list(name, defs){
    var out = [];
    var src = Array.isArray(doc[name]) ? doc[name] : [];
    src.forEach(function(e){
      if (!e || !e.key) return;
      var def = defs.filter(function(d){ return d[0] === e.key; })[0];
      if (!def) return;
      if (out.some(function(o){ return o.key === e.key; })) return;
      out.push({ key: e.key, label: String(e.label || '').trim() || def[1], on: e.on !== false });
    });
    defs.forEach(function(d){
      if (!out.some(function(o){ return o.key === d[0]; })) out.push({ key: d[0], label: d[1], on: true });
    });
    return out;
  }
  return {
    version: Number(doc.version || 0) || 0,
    app: {
      name: String(app.name || '').trim() || CFG_APP.name,
      contactName: String(app.contactName || '').trim() || CFG_APP.contactName,
      contactPhone: String(app.contactPhone || '').trim() || CFG_APP.contactPhone,
      privacyUrl: String(app.privacyUrl || '').trim() || CFG_APP.privacyUrl
    },
    circles: list('circles', CFG_CIRCLES),
    tabs: list('tabs', CFG_TABS),
    strings: (doc.strings && typeof doc.strings === 'object') ? doc.strings : {},
    announce: String(doc.announce || '')
  };
}

function loadConfig(){
  guard(Promise.all([
    rest('GET','app_settings?select=key,value'),
    fetch('panel/ui-strings.json',{cache:'no-store'}).then(function(r){ return r.ok ? r.json() : []; }).catch(function(){ return []; })
  ])).then(function(r){
    var rows = r[0] || [];
    var row = rows.filter(function(x){ return x.key === 'app_config'; })[0];
    var ver = rows.filter(function(x){ return x.key === 'app_config_version'; })[0];
    S.cfg = {
      doc: cfgNormalize(row ? parseJson(row.value, null) : null),
      strings: r[1] || [],
      version: ver ? String(ver.value) : '0',
      q: ''
    };
    renderConfig();
  });
}

function cfgRows(kind){
  var d = S.cfg.doc;
  var list = kind === 'circle' ? d.circles : d.tabs;
  return list.map(function(e, i){
    return '<div class="row" data-cfg="' + kind + '" data-i="' + i + '" style="margin:5px 0">' +
      '<label class="row" style="margin:0;font-weight:400"><input type="checkbox" data-f="on"' + (e.on ? ' checked' : '') + '> ظاهر</label>' +
      '<div class="grow"><input data-f="label" value="' + esc(e.label) + '"></div>' +
      '<button class="b sec sm" type="button" data-act="cfg-up" data-kind="' + kind + '" data-i="' + i + '"' + (i === 0 ? ' disabled' : '') + '>▲</button>' +
      '<button class="b sec sm" type="button" data-act="cfg-down" data-kind="' + kind + '" data-i="' + i + '"' + (i === list.length - 1 ? ' disabled' : '') + '>▼</button>' +
      '</div>';
  }).join('');
}

function cfgStringsCard(){
  var over = S.cfg.doc.strings || {};
  var q = (S.cfg.q || '').trim();
  var edited = Object.keys(over).length;
  var keys = S.cfg.strings.filter(function(k){ return !q || k.indexOf(q) >= 0 || String(over[k] || '').indexOf(q) >= 0; });
  var h = '<div class="card"><h3>نصوص الواجهة</h3>' +
    '<p class="mut">' + S.cfg.strings.length + ' نص في التطبيق، معدّل منها ' + edited + '. سيب الخانة فاضية عشان النص يفضل زي ما هو. اكتب في الخانة عشان تغيّره في كل الشاشات.</p>' +
    '<label for="cfg-q">دوّر على نص</label><input id="cfg-q" placeholder="مثال: المصحف" value="' + esc(q) + '">' +
    '<div style="max-height:420px;overflow:auto;margin-top:10px">';
  if (!keys.length) h += '<p class="mut">مفيش نص بالكلمة دي.</p>';
  keys.forEach(function(k){
    var v = over[k] || '';
    h += '<div data-strrow style="margin:0 0 6px"><div class="mut" style="margin-bottom:2px">' + esc(k) + '</div>' +
      '<input data-str="' + esc(k) + '" value="' + esc(v) + '" placeholder="' + esc(k) + '"></div>';
  });
  h += '</div><p class="mut" id="cfg-qinfo" style="margin:6px 0 0"></p></div>';
  return h;
}

function renderConfig(){
  var d = S.cfg.doc;
  var h = '<div class="card"><h2>إعدادات التطبيق</h2>' +
    '<p class="mut">اللي هنا بيوصل للتطبيق من غير نسخة جديدة: اسم التطبيق، سطر التواصل، رابط الخصوصية، دوائر الرئيسية، تبويبات الشريط السفلي، وأي نص في الواجهة. النسخة المنشورة دلوقتي: <b>' + esc(S.cfg.version) + '</b></p></div>';
  h += '<div class="card"><h3>التطبيق</h3>' +
    '<label for="cfg-name">اسم التطبيق (اللي فوق في الرئيسية)</label><input id="cfg-name" value="' + esc(d.app.name) + '">' +
    '<div class="row"><div class="grow"><label for="cfg-cname">اسم التواصل</label><input id="cfg-cname" value="' + esc(d.app.contactName) + '"></div>' +
    '<div class="grow"><label for="cfg-cphone">رقم التواصل</label><input id="cfg-cphone" dir="ltr" value="' + esc(d.app.contactPhone) + '"></div></div>' +
    '<label for="cfg-privacy">رابط سياسة الخصوصية</label><input id="cfg-privacy" dir="ltr" value="' + esc(d.app.privacyUrl) + '">' +
    '</div>';
  h += '<div class="card"><h3>دوائر الرئيسية</h3><p class="mut">شيل العلامة من أي دائرة عايز تخفيها، وحرّكها بـ▲▼. الترتيب هو ترتيب الظهور في الرئيسية.</p>' + cfgRows('circle') + '</div>';
  h += '<div class="card"><h3>الشريط السفلي</h3><p class="mut">نفس الحكاية: الظهور والترتيب.</p>' + cfgRows('tab') + '</div>';
  h += cfgStringsCard();
  h += '<div class="card"><p><button class="b" data-act="cfg-save" type="button">حفظ ونشر للتطبيق</button></p>' +
    '<p class="mut">الحفظ بيزوّد رقم نسخة الإعدادات، والتطبيقات بتاخد التغيير أول ما تفتح.</p></div>';
  shell(h);
  var sb = document.getElementById('cfg-q');
  if (sb) sb.oninput = function(){
    var q = this.value.trim();
    var shown = 0, total = 0;
    Array.prototype.forEach.call(document.querySelectorAll('[data-strrow]'), function(el){
      total++;
      var ok = !q || el.textContent.indexOf(q) >= 0;
      el.style.display = ok ? '' : 'none';
      if (ok) shown++;
    });
    var info = document.getElementById('cfg-qinfo');
    if (info) info.textContent = q ? (shown + ' من ' + total + ' نص') : '';
  };
}

function cfgCollect(){
  Array.prototype.forEach.call(document.querySelectorAll('[data-cfg]'), function(row){
    var kind = row.getAttribute('data-cfg'), i = Number(row.getAttribute('data-i'));
    var list = kind === 'circle' ? S.cfg.doc.circles : S.cfg.doc.tabs;
    if (!list[i]) return;
    var lab = row.querySelector('[data-f=label]').value.trim();
    list[i].label = lab || list[i].label;
    list[i].on = row.querySelector('[data-f=on]').checked;
  });
  var name = document.getElementById('cfg-name');
  if (name) S.cfg.doc.app.name = name.value.trim() || CFG_APP.name;
  var cname = document.getElementById('cfg-cname');
  if (cname) S.cfg.doc.app.contactName = cname.value.trim() || CFG_APP.contactName;
  var cphone = document.getElementById('cfg-cphone');
  if (cphone) S.cfg.doc.app.contactPhone = cphone.value.trim() || CFG_APP.contactPhone;
  var privacy = document.getElementById('cfg-privacy');
  if (privacy) S.cfg.doc.app.privacyUrl = privacy.value.trim() || CFG_APP.privacyUrl;
  var strings = {};
  Array.prototype.forEach.call(document.querySelectorAll('[data-str]'), function(el){
    var key = el.getAttribute('data-str'), v = el.value.trim();
    if (v && v !== key) strings[key] = v;
  });
  S.cfg.doc.strings = strings;
}

function saveConfig(){
  cfgCollect();
  var d = S.cfg.doc;
  var next = (parseInt(S.cfg.version, 10) || 0) + 1;
  d.version = next;
  var stamp = new Date().toISOString();
  var rows = [
    { key: 'app_config', value: JSON.stringify(d), updated_at: stamp },
    { key: 'app_config_version', value: String(next), updated_at: stamp }
  ];
  toast('بيتم النشر…');
  return guard(rest('POST','app_settings?on_conflict=key', rows, 'resolution=merge-duplicates,return=minimal')).then(function(){
    toast('اتنشرت — النسخة ' + next + '. التطبيقات هتاخد التغيير أول ما تفتح.');
    loadConfig();
  });
}
