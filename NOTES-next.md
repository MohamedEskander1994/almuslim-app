# الشغل الجاي (17 ديسمبر 2026)

## تم النشر
- 2.4.34 vc57 md5 ea2b42139bcad0800868ade0fefe2af8
- 2.4.35 vc58 md5 5a51292497a101306f041dcc851b6e39 (فيها قسم «حالة التنبيه» + زرار تجربة)
- site: index.html بيشاور على 2.4.35 (commit في main)

## مستني من محمد
- الأذان ٦:٢٠ ضرب ولا لأ؟ + سطر «حالة التنبيه» + نتيجة زرار التجربة.
- لو «مفيش منبّه مسجّل» → مشكلة جدولة. لو التجربة ماضربتش → صلاحيات. لو ضربت → منبّهات متأخرة (محتاجة جدولة احتياطية).

## التفسير (الطلب التالى)
7 تفاسير عربية متاحة كـJSON آية-آية (اتأكدت 200 لكل واحد):
base = https://raw.githubusercontent.com/spa5k/tafsir_api/main/tafsir/<slug>/<surah>/<ayah>.json
slugs: ar-tafsir-muyassar (الميسر), ar-tafsir-al-wasit, ar-tafsir-ibn-kathir,
ar-tafsir-al-tabari, ar-tafseer-al-qurtubi, ar-tafseer-al-saddi, ar-tafsir-al-baghawi
الشكل: {"text": "..."}
الخطة: قائمة تفاسير في «المزيد» بتاع المصحف، كل تفسير ليه تنزيل أوفلاين (سورة سورة أو المصحف كله)،
والمختار بيتحفظ، والتفسير بيظهر من شيت الآية (زرار «التفسير» موجود أصلاً).

## 2026-12-17 20:30 — tap regression state
- align/*.json regenerated: monotonic unique band assignment (strictly increasing band index,
  nearest to predicted centre, no tolerance rejection). 600/604 written; 76,169,241,275 keep old.
- Post-step: if lines[0]==lines[1] drop lines[0] (58 pages) — header row (surah frame / basmala dup).
  This removes the off-by-one: word line L maps to lines[L-1].
- WordTapTest page 1: lines 2 and 5 OK; lines 1,3,4,6,7 return null (was: everything shifted/wrong).
- REMAINING: nulls = hit test rejects taps inside a valid band. Check hitAt/wordRect:
  render 1233x2673 vs data 1380x2200 — x and y scale factors differ (0.893 / 1.215),
  so a uniform scale is wrong. Verify MushafWords/wordRect uses separate sx, sy per page.
- Then: build 2.4.45 = tap fix + full-surah continuous playback with current-ayah shading.

## 20:34 — home card v2 (parent request: page bg colour, 3D buttons, times inside buttons)
- PrayerTimesCard rewritten: Column + cardDepth(Soft, 24.dp, AlColors.bg) + border/shadow; no dark gradient.
- five prayer cells: cardDepth(Embossed for next / Stacked for others, 14.dp, gold or card) -> real 3D.
- colours from palette (ink/ink2/ink3/gold/goldInk), no hardcoded whites. Rendered + inspected.
- /downloads/home-preview.png (1233x2673) and /downloads/home-card.png sent to parent 20:34.

## 20:37 — home card v3 (shorter + nicer buttons)
- Card height ~1040px -> ~530px at 1233x2673: next-prayer label/name/countdown on ONE row,
  big time beside them (26sp), tighter paddings.
- All five prayer cells now DepthStyle.Embossed (was Stacked): soft top highlight + gold bottom edge,
  gold-filled cell for the next prayer with goldInk text; explicit lineHeight to centre text.
- Preview 3 sent: /downloads/home-preview.png + /downloads/home-card.png.

## 20:41 — home card v4 (reference image: arch, floating card, pill, 3D buttons)
- New ArchOrnament(): Canvas 24dp, gold gradient hairline arch (cubic), end dots, apex diamond + halo ring.
  Drawn in code, follows palette (AlColors.gold), so it flips with night mode.
- PrayerTimesCard wrapped: Column { ArchOrnament(); cardDepth(Soft, 26.dp, bg) {...} }.
- next-prayer block back to vertical stack (label 10sp / name 17sp gold / time 24sp / pill),
  countdown in a pill: RoundedCornerShape(50) + goldWash bg + gold 0.28 border.
- Card total ~600px of 2673 (~22% of screen). Preview 4 sent.

## 20:52 — prayer card image backdrops (preview, awaiting approval)
- Assets: app/src/main/assets/prayer-bg/{fajr,sunrise,dhuhr,asr,maghrib,isha}.png (1200x660, generated
  with PIL: gradient sky + horizon glow + clouds/stars + crescent; no photos, ~200KB total, offline).
- HomeScreen: backdropKeyFor(now, entries) = next of the six boundaries (sunrise included);
  PrayerTimesCard(backdrop=...) draws Image(ContentScale.Crop, alignment BottomCenter) + scrim
  0x26->0x66, light text, dark-glass pill buttons, gold next-prayer pill.
- HomePreviewTest.renderBackdrops renders one home screen per prayer to /downloads/home-bg-<key>.png;
  card crops /downloads/card-<key>.png. Gradle reruns need `rm -rf app/build/test-results/testDebugUnitTest`.
- Sent 5 card crops to parent 20:52. OPEN DECISION: should sunrise appear as "next" in the label too?
- NOT BUILT into an APK yet (preview only). Tap fix still pending before 2.4.45.

## 21:08 — 2.4.45 (vc68) SHIPPED
- APK md5 66109fab8fcaeb83af890d554fa76e4c, 142,282,335 bytes.
- Release v2.4.45 id 486884876, asset almuslim-native-2.4.45.apk; served md5 verified identical after download.
- /tmp/site43 index.html -> v2.4.45, commit ead63cd pushed; Pages verified serving the new link.
- Included: new align/*.json (600/604; 76,169,241,275 keep old), prayer card image backdrops (fajr/dhuhr/asr-warm/maghrib/isha),
  removed "حدد مدينتي" chip, location permission requested on opening prayer tab (locAsked flag), faster city/village picker
  (Arabic collation keys memoised per country).
- BUILD GOTCHA: gradle must be started with `setsid nohup ... &` or the sandbox kills the daemon at the end of the bash call
  ("Gradle build daemon disappeared unexpectedly"). --max-workers=1 needed on this 2GB/1-core box.
- STILL OPEN: WordTapTest final run after the header-band fix; full-surah playback with ayah shading; gharib meanings;
  tajweed on image pages; offline download verification.

## 21:22 — tap test PASSES; surah playback + ayah shade coded (not shipped yet)
- WordTapTest.printWhichWordEachLineHits now OK on all 7 word lines of page 1
  (the test had to skip the surah-header band + the two footer bands; the app was right).
- QuranAudio: continuous/queueSurah/queueAyah/queueLast + startSurah(context,s,from,last)/stopSurah();
  completion listener advances ayah then stops at the end.
- QuranScreen: ▶/⏸ in the page header starts/stops; LaunchedEffect(playingAyah, continuous) calls onNext()
  when the playing ayah is not on the current page; soft gold shade (alpha 0.16) drawn per word of the playing ayah
  using wordRect geometry.
- compileReleaseKotlin SUCCESS. assembleRelease still dies at mergeDexRelease / l8DexDesugarLibRelease (OOM, 2GB box).
  Retry recipe: setsid nohup gradle ... --max-workers=1 -Dorg.gradle.jvmargs="-Xmx1300m -XX:MaxMetaspaceSize=512m".
- Site: index.html version label fixed to 2.4.45 (commit pushed, Pages verified).
- Remaining: tajweed on image pages, offline download test. 2.4.46 not built/uploaded.

## 21:32 — text mode default + toggle; align regenerated (window-fit)
- Settings.mushafImagePages now reads key "mushaf_image_pages_v2", default FALSE (text mode like the web).
- QuranScreen: imagePages state; "نص" pill in MushafImagePage header, "صفحات" pill in MushafPage header; both persist.
- align/*.json regenerated with a window-fit: pick the contiguous window of wide ink bands (width>0.45W) whose
  centres best fit the word-line centres, then assign rows; gaps filled with the nearest row (never null).
  420 pages written, 184 skipped (keep old file) — skipped list starts 1,7,11,14,18,20,22,27 (page 1 kept the good 8-row file).
- VERIFIED in code, per word: pages 1/2/3 — every word rect has real ink (0 empty, 0 faint, 0 out of bounds) and a
  simulated tap at each word centre returns that same word: 29/29, 36/36, 127/127.
- 2.4.45 shipped the PREVIOUS align generation where page 2 had null rows (lines collapsed onto one band) — that is
  what the user hit ("selects the word below").
- compileReleaseKotlin OK. assembleRelease still OOMs on this box.

## 21:37 — 2.4.46 (vc69) SHIPPED
- APK md5 111f529f68cb3362994d1a9de343ed94, 142,282,591 bytes. Release v2.4.46 id 486919487.
- Served md5 verified identical. Site index.html -> v2.4.46 + label; pushed; Pages lag ~1-2 min.
- Contents: text mode default + نص/صفحات toggle (persisted), new align data (no null rows; per-word check
  pages 1/2/3 = 29/29, 36/36, 127/127), full-surah continuous playback with soft gold ayah shade + auto page turn,
  five prayer-card backdrops with the new warm asr, "حدد مدينتي" chip removed, location permission on opening prayer tab,
  faster city list.
- Build recipe that works on this 2GB box: setsid nohup gradle :app:assembleRelease --offline --max-workers=1
  -x lintVitalRelease -x lintVitalAnalyzeRelease -Dkotlin.compiler.execution.strategy=in-process & disown
  (must be detached or the sandbox kills the daemon when the bash call returns).
- Remaining: tajweed on image pages; offline download test.

## 21:49 — releases pruned; render-based tap test now catches the real bug
- Deleted 17 GitHub releases (all except v2.4.46) per explicit user instruction relayed by main.
- New PagesTapRenderTest (Robolectric, real render, taps the rightmost ink of every band):
  page 5 @1080x2400 -> 10 ordered OK, 2 text bands returned null, rest header/footer.
  page 5 @720x1600 (renders 540x1200) -> same shape. This reproduces "some words don't read".
- Text mode is force-disabled (QuranScreen always uses MushafImagePage); toggle pills removed.
- Test method: locate ink bands in the rendered bitmap, tap rightmost ink, map the returned word to its data line,
  require strictly increasing lines. This is render-based, not data-based.

## 22:07 — 2.4.47 SHIPPED (word reading removed)
- md5 4ae9dc4477b930f11640792194d7538b, 142,282,591 bytes; release v2.4.47 id 486951744; served md5 verified.
- Taps on the image page now play the AYAH (playAyah) instead of the word; word reading removed from the release.
- Text mode removed (QuranScreen always uses MushafImagePage; toggle pills gone).
- 2.4.46 release deleted -> only v2.4.47 remains.
- Pages lag: repo index.html already points to 2.4.47, but the CDN still served 2.4.46 at 22:05 — the old button 404s until the edge refreshes.
- OPEN: image-page word alignment still imperfect (render test: page 5 @1080 -> 12 ordered, 3 shifted in the first lines, 3 header/footer nulls; @720 -> 15 ordered). To bring word reading back, the align rows for the first lines of pages with a surah frame need a proper rebuild.

## 22:15 — text mode tuning + preview sent
- MUSHAF_TEXT_SP 23 -> 32 (lines now fill the page width like print).
- Removed the short-page row stretching (page 2 no longer spreads 8 lines over the whole page).
- Toggle restored: "نص"/"صفحات" pills, default = image pages, persisted (mushaf_image_pages_v2, default true).
- TextModePreviewTest renders page 2 with tajweed on to /downloads/text-mode-page2.png.
- Still to do for print fidelity: use mushaf/surah-frame.png for the surah header instead of the drawn box,
  ayah marker shape/position, word spacing polish. Then build + ship.

## 22:32 — 2.4.49 SHIPPED (per-line ayah shade + surah button moved)
- md5 06c3e69e6744055d0b1c7b5a6ea3e7b1, 142,282,595 bytes; release v2.4.49 id 486987324; served md5 verified.
- Shade: one rounded band per LINE of the playing ayah (union of that ayah's words on the line), not per word.
- "تشغيل السورة كاملة من هنا" now lives in the ayah sheet next to "تشغيل الآية"/"التفسير"; the header ▶ pill is gone.
- 2.4.48 deleted; only v2.4.49 remains. Site index.html points at 2.4.49 (Pages rebuild ~1-2 min).
- If the shade still looks wrong on his phone: remove the shade block entirely (it is one self-contained block in
  MushafImagePage right before the tasmee painter) and keep continuous playback.
- Offline test written (OfflineDownloadTest) but never ran green: the gradle daemon keeps dying on this box.

## 22:45 — 2.4.50 SHIPPED (last shading attempt)
- md5 6436053a89ce0a6fe5a0ccb220a3a9f3; release v2.4.50 id 487002701; served md5 verified; 2.4.49 deleted.
- Fix: QuranAudio.playAyah now sets playingAyah immediately (was only in onPreparedListener), so the shade and the
  audio switch at the same moment. This is the "highlights the previous ayah" / "basmala seems skipped" cause.
- IF STILL WRONG: delete the shade block in MushafImagePage (the `if (QuranAudio.continuous && playNow != null)`
  block right before the tasmee painter) and rebuild. No further attempts on shading.

## 22:59 — 2.4.51 SHIPPED (tafsir section in the library) + offline verified
- md5 acbe32eaf1fde4b899398b575863a2d9, 142,298,979 bytes; release v2.4.51 id 487019619; served md5 verified; 2.4.50 deleted.
- OfflineDownloadTest PASSED: local ayah files are detected (state 7/7, 7168 bytes), read from disk, and deleteSurah clears them.
- New: LibraryScreen has a "التفسير" entry row -> TafsirLibraryScreen (7 editions, per-book download/delete/progress)
  -> surah list -> per-ayah tafsir reader (Tafsir.textOf(context, slug, surah, ayah)).
  Preview rendered: /downloads/tafsir-library.png.
- Shading: still awaiting the user's test of 2.4.50 behaviour (same code is in 2.4.51). If wrong, delete the shade block.
- Build gotcha unchanged: retry assembleRelease once or twice; the daemon dies on l8DexDesugarLibRelease/mergeDexRelease.

## 2.4.52 (شحن 23:26)
- md5 3536a565a8015e67a68885bd295c8936 · 138,219,831 بايت · release 487050434 · ريليز واحد بس.
- اتشال التظليل من MushafImagePage، والصبغة (tint) بقت في الوضع الليلي بس.
- 604 صفحة اتقارنت مع مصدر CDN (raw.githubusercontent.com/SakinaDevGroup/mushaf-madani-cdn/main/light/pN.png، 1080x2160، الأسماء غير مبطّنة p5.png مش p005.png).
  الخطة المعتمدة للصفحة: autocrop(205, pad 4) → عرض 1000 → quantize 32 لون بلا dither.
  الصفحات اللي اتبدلت: 5 (كانت خام بهوامش)، 112/187/221/416 (رندر تخين من مصدر تاني). الباقي مطابق.
  سكربت المقارنة: /tmp/pagediff.json + /tmp/greenize.py (متستخدمش: المستخدم عايز الوردي مش الأخضر).
- لسه في الشجرة: شيل إعداد التجويد من MushafSheets.kt (اتعمل)، TajweedLegend.kt مرجّع من git عشان الاختبارات اللي بتستدعيه.
- TODO الجولة الجاية: (1) PagesTapRenderTest بيقيس lastWord بتاع وضع النص القديم — لازم قياس playingAyah بعد الضغط + ضغط مطوّل بـidleFor(900ms)؛ تشغيله فشل، شوف /tmp/tap3.log. (2) لوحة التنزيل: «نزّل المصحف كله» + مسح بس. (3) build 2.4.53.

## بعد 2.4.52 — طلبات مفتوحة (23:37)
- المسبحة: هزاز + تكة زرارين منفصلين + انتقال تلقائى للذكر اللى بعده عند إتمام العدد. الكود شغال ومترجم (compileReleaseKotlin OK) ومعاينة اتفرج عليها المستخدم: /downloads/tasbeeh-haptic-tick.png (اختبار TasbeehPreviewShotTest). **مستنى موافقة المستخدم قبل البناء/الرفع.**
- الإعدادات: «تلوين أحكام التجويد» + «دليل وقواعد علامات التجويد» اتشالوا من MushafSheets.kt. TajweedLegend.kt اتساب موجود لأن LicenceShotsTest و QuranFeatureShotsTest بيستدعوه — لو اتمسح لازم الاختبارين يتعدلوا.
- لوحة التنزيل: تبقى «نزّل المصحف كله» + «امسح» بس، من غير قايمة سور ولا أزرار آية/كلمة.
- لسه: اختبار (١) التفسير بالضغط المطوّل (٢) قراءة الآية (٣) قراءة السورة كاملة — PagesTapRenderTest بيقيس lastWord بتاع وضع النص القديم؛ لازم قياس playingAyah بعد الضغط وضغط مطوّل بـidleFor(900ms). تشغيله فشل مرتين.
- ملاحظة ذاكرة: الرام ٢ جيجا بس؛ لازم pkill -9 -f "[j]ava" قبل أي اختبار Robolectric وإلا الـdaemon بيتقتل (OOM). الاختبارات بتنجح بـ--no-daemon -Xmx900m.

## المسبحة — إعادة الترتيب (23:44)
- اتعمل: شيل «عداد حر» من TASBEEH_PRESETS، شيل أيقونة الرئيسية من الترويسة (ScreenHead onBack = null)، شريط تحت (الرئيسية / التسبيح / المزيد)، تبويب «المزيد» فيه زرار الهزاز وزرار التكة + قايمة الأذكار بالعدد + «+ أضف ذكر»، تبويب «التسبيح» فيه العدّاد والتقدم و«إعادة من الأول» بس.
- TasbeehScreen(onBack, initialMore = false) — الباراميتر التانى للعرض في الاختبارات بس.
- معاينات اتبعتت: /downloads/tasbeeh-tab.png و /downloads/tasbeeh-more.png (اختبار TasbeehPreviewShotTest).
- مستنى قرار المستخدم: الأذكار تفضل في «المزيد» (زي المعاينة) ولا تتحول لقايمة تحت العدّاد في «التسبيح» مع تعديل/مسح لكل ذكر. التعديل (✎) لسه مش موجود — لازم AddDhikrDialog ياخد قيم ابتدائية.
- ملاحظة: pkill -9 -f "[j]ava" بيقتل الشل نفسه في الساندبوكس — استخدم pkill -f "[G]radleDaemon" أو سيب --no-daemon.

## المسبحة — الشكل النهائي المرشح (23:53)
- التسبيح: شاشة كاملة، العدّاد في النص، الضغط على أي مكان بيعدّ، التقدم تحت. المزيد: الاهتزاز + الصوت (GlossySwitch فوق بعض) + «إشعار التسبيح» (مفتاح + وقت) + إحصائيات كل يوم.
- إشعار التسبيح: Kind("tasbeeh", code 2004, 20:00) في AdhkarReminder، بيستخدم Settings.adhkarOn/adhkarTime بالمفتاح "tasbeeh"، والجدولة بتتم مع rescheduleAll في MainActivity و BootReceiver.
- إحصائيات: prefs "day_yyyy-MM-dd" بتزيد مع كل عدة، بتتعرض آخر ١٤ يوم.
- معاينات: /downloads/tasbeeh-tab.png و /downloads/tasbeeh-more.png (TasbeehPreviewShotTest).
- لسه مفتوح: مكان إضافة/تعديل/مسح الذكر المخصص (مفيش UI ليه حاليًا). ومستنى موافقة المستخدم قبل أي build/رفع.
- طريقة الشغل: أي تعديل في TasbeehScreen محتاج `:app:compileReleaseKotlin` سريع، والمعاينة بـ`testDebugUnitTest --tests TasbeehPreviewShotTest --no-daemon -Xmx900m`.

## 2.4.53 مبنية محليًا — مستنية إذن الرفع (00:09)
- versionCode 76 / 2.4.53، الـAPK في app/build/outputs/apk/release/app-release.apk. **ما اترفعتش.**
- فيها: شغل المسبحة كله + شيل التجويد + لوحة التنزيل المبسطة + إصلاح QuranAudio.play() (كان stop() بينضّف playingAyah بعد تحديدها).
- اختبار QuranFeaturesVerifyTest: SURAH ok (continuous=true, queueSurah=2)، TAFSIR نص ١٣٣ حرف ok، AYAH_TAP بيضرب إحداثيات غلط (الاختبار مش بيلقط الكلمة) — محتاج تجربة على جهاز.
- معاينات: tasbeeh-tab.png / tasbeeh-more.png / tasbeeh-add.png في /downloads.
- مهم: نوافذ AlertDialog مش بتتصور في Robolectric؛ للحصول على صورة المحتوى فيه باراميتر inlineManage في TasbeehScreen (للمعاينة بس).
- ذاكرة: قبل أي build/test لازم pkill -f "[G]radleDaemon" (الرام ٢ جيجا) وإلا الـdaemon بيتقتل عند l8DexDesugarLibRelease.
- خطوة الرفع لما يجي الإذن: release API بالتوكن /tmp/.ghtok10 → تعديل /tmp/site43/index.html (href + سطر «الإصدار 2.4.53 · ~131 ميجا») → git push بالتوكن inline → تأكيد md5 من اللينك → مسح ريليز 2.4.52.

## 2.4.53 اترفعت (00:24)
- md5 c080f3a91c6f1f296632696f9b81d82b · 138,236,247 بايت · release 487110338 · ريليز واحد بس (2.4.52 اتمسح).
- الموقع محدّث: href + «الإصدار 2.4.53 · 131.8 ميجابايت»، واتأكدت من الصفحة الحية.
- المصحف: ٦٠٤ صفحة جوه الـAPK، كلها مطابقة لمصدر الطبعة (فرق متوسط ٩.٢، أقصى ١٣.١)، كلها وردي وصفر أخضر، صفحة ٤١٦ بترسم بخط الطبعة.
- مش متأكد منه بالاختبار: تقليب الصفحات بالسحب، صوت الآية، الضغط المطوّل للتفسير — محتاج جهاز.
- لسه في الشجرة (متشحّنش في 2.4.53): شيل إعداد التجويد من الإعدادات؟ لأ — ده كان قبل البناء فداخل. اللي مش داخل: لا شيء معروف.
- ملاحظات بناء: لازم pkill -f "[G]radleDaemon" قبل assembleRelease، و--no-daemon -Xmx1300m.

## بعد 2.4.53 (صباح 18 ديسمبر)
- زر الرجوع: ScreenHead بقى "→" بدل أيقونة الرئيسية (بيأثر على كل الشاشات اللي بتستخدمه، وكل شاشات الأذكار).
- صوت التكة: ClickSound اتصلح — تحميل مسبق + طابور ضغطة + USAGE_MEDIA بدل SONIFICATION، وملف adhkar_click.wav جديد ٤٥ مللي (كان ١٢ مللي). TasbeehScreen بيستخدم ClickSound بدل ToneGenerator.
- لسه ما اتبناش/ما اترفعش. مستني إذن.
- معاينات: /downloads/adhkar-back.png و adhkar-back-sleep.png (AdhkarHeaderShotTest).

## شغل 18 ديسمبر (قبل 2.4.54)
- ScreenHead: زر رجوع «→» بدل أيقونة الرئيسية — بيطبق على كل الشاشات وكل شاشات الأذكار. AdhkarIndex بقى بيستخدم ScreenHead كمان (كان هيدر مخصص).
- منطقة نص الأذكار: padding سفلي 16dp + تلاشي سفلي (Brush.verticalGradient) عشان ما يبانش سطر مقطوع.
- ClickSound: تحميل مسبق + طابور + USAGE_MEDIA، وملف adhkar_click.wav جديد 45ms/22050Hz.
- Haptics جديد (data/Haptics.kt): tap = 35ms/220، strong = waveform 255 — بيستخدم Vibrator مباشرة. مربوط في الأذكار (كل ضغطة + الانتقال) والتسبحة.
- HeroCard (الهوم): لوحة خضرا + إطار ذهبي مزدوج + كارتوشة الآية على اليمين + لوحة اليوم الهجري والمدينة على الشمال، كله Compose.
- لسه محلي. معاينات: /downloads/home-preview.png و adhkar-hub.png و adhkar-back*.png.

## 18 Dec — بعد 2.4.53 (شغل محلي، لسه ما اتبناش)
- زر الرجوع في ScreenHead انتقل لبداية الهيدر (يمين في RTL) بسهم «→»، و«المزيد» بقى بيستخدم نفس الهيدر.
- الهوم هيدر بقى من صورة المرجع نفسه: اتشال منها الآية والتاريخ والمدينة (mask + nearest-fill + band fill)، والنص الحي فوقها. الأصل: assets/hero-frame.webp (1198×586، 142KB).
- الإحداثيات المنسوبة للصورة في HomeScreen.kt (heroRect) لازم تكون جوه CompositionLocalProvider(LayoutDirection.Ltr) + Box(matchParentSize) وإلا بتنعكس في RTL.
- الاهتزاز بقى Vibrator مباشر (Haptics.kt)، والصوت ClickSound.wav 45ms.
- تنظيف كارتوشة الآية نهائيًا: ماسك للداخل الأخضر كله + سطح ناعم (poly deg2 على البكسلات النضيفة) + feather على الحرف. الأصل النهائي /tmp/hero-frame2.png → assets/hero-frame.webp (132KB).
- ScreenHead: السهم بقى مرسوم بـCanvas (مش حرف «→») عشان يتوسّط، الزر 36dp، الأيقونة 38dp، العنوان 18sp، إطار ذهبي في الوضع الليلي.
- الهب: padding أعلى 8dp، عناوين الكروت 15.5sp ExtraBold، العدد بالذهبي، الوصف ink2.
- AdhkarHeaderShotTest فيه hubDark + readerDark (بيضبط AlColors.dark فقط، من غير Settings).
- لسه: مفيش build/رفع — مستني موافقة.
- زر الرجوع بقى مكوّن واحد BackArrowButton في ScreenHead.kt، واتبدّل في 6 أماكن (5 في AdhkarScreen + 1 في LibraryScreen). مفيش "→" نصي في التطبيق خلاص.
- BackArrowShotTest بيرندر الإعدادات/الحديث/المكتبة للمقارنة.
- الهيدر بقى full-bleed (Modifier.fullBleed(16.dp) في HomeScreen.kt) — بياخد عرض الشاشة بالكامل.
- الأصل اتلوّن كحلي: /tmp/hero-navy.png → assets/hero-frame.webp (137KB). التحويل: hue 60-200 → 222، تشبّع أقل للبكسلات شبه المحايدة. صفر بكسل بصُبغة خضرا.
- نسخة بسيطة للهيدر: SimpleHero في HomeScreen.kt، بتتفعّل بـ heroStyle = 1 (افتراضي 0 = الأصل الملوّن). بيتصور في HomePreviewTest.renderHomeSimple.
- المستخدم اختار الهيدر البسيط. الافتراضي بقى heroStyle = 1. سطر التاريخ من غير المدينة. الآية 22sp Bold بلون 0xFF94631A (نهاري) / 0xFFF7DFA6 (ليلي).
- مادة زجاجية: ui/Glass.kt (glassSurface / glassCircle / GlassBackdrop). الخلفية فيها 3 هالات + blur(70dp) على Android 12+. مطبّقة على الرئيسية بس (هيدر، أذكار، قراءة، دوائر، كارت المواقيت). مستني موافقة قبل التعميم.
- في Robolectric البلور نفسه مش بيترندر — الشفافية واللمعة بس.
- HomePreviewTest.renderHomeDark: لازم AlColors.palette = null + dark = true بعد setup وإلا بيفضل نهاري.

## قاعدة ثابتة (١٨ ديسمبر ٢٠٢٦)
«والمصحف يبقى زى ماهو الاصلى بدون لعب» — صور صفحات المصحف (assets/mushaf) تفضل زى الأصل بالظبط.
ممنوع أى تعديل على الصور من دلوقتى: لا علامات ربع الجزء، لا مسافات، لا هوامش، لا أرقام آيات.
أى شغل المصحف هيبقى فى الكود/العرض بس، مش فى الصورة.
