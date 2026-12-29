#!/usr/bin/env python3
"""ينشر إصدار APK اترفع من اللوحة.

اللوحة بترفع الملف على أجزاء فى bucket «content/apk-pending/<id>/» وبتسجّل طلب فى
app_settings (المفتاح apk_upload_request). السكربت ده بيقرا الطلب، ويجمّع الأجزاء،
وينشئ release على GitHub فيه الـAPK + الباتش التفاضلى، وبعد كده بيكتب release.json
بالقيم الحقيقية (الحجم + sha256 للـAPK والباتش)، بيحدّث صفحات الموقع، وبيكوميت كل ده.

بيتشغّل من GitHub Action (كل ربع ساعة) أو بإيد من Actions → apk-release → Run workflow.
"""
import datetime
import hashlib
import json
import os
import re
import subprocess
import sys
import tempfile
import urllib.request

SB = os.environ.get("SB", "https://syxjciwipyirpflovljv.supabase.co")
KEY = os.environ.get("SB_KEY", "")
REPO = os.environ.get("GITHUB_REPOSITORY", "MohamedEskander1994/almuslim-app")

AR_MONTHS = ["يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
             "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"]


def arabic_date(dt):
    digits = str.maketrans("0123456789", "٠١٢٣٤٥٦٧٨٩")
    return f"{dt.day} {AR_MONTHS[dt.month - 1]} {dt.year}".translate(digits)


def api_get(path):
    req = urllib.request.Request(SB + path, headers={
        "apikey": KEY, "Authorization": "Bearer " + KEY,
    })
    with urllib.request.urlopen(req, timeout=60) as r:
        return json.loads(r.read().decode("utf-8") or "[]")


def gh(*args, **kw):
    return subprocess.check_output(["gh", *args], **kw).decode("utf-8", "replace")


def ver_num(v):
    return tuple(int(x) for x in str(v).lstrip("vV").split(".") if x.isdigit())


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def published_tags():
    rel = json.loads(gh("release", "list", "--json", "tagName", "--limit", "30") or "[]")
    return [r["tagName"] for r in rel if str(r.get("tagName", "")).startswith("v")]


def main():
    if not KEY:
        print("SB_KEY missing")
        return 1

    rows = api_get("/rest/v1/app_settings?select=value&key=eq.apk_upload_request")
    if not rows:
        print("NO_REQUEST")
        return 0
    req = json.loads(rows[0]["value"])
    rid = req["id"]
    parts = int(req["parts"])
    version = str(req.get("version") or "").strip()
    size = int(req.get("size") or 0)
    if not version:
        print("NO_VERSION")
        return 1

    # حماية: نتجاهل أى إصدار أقدم من آخر إصدار منشور
    tags = published_tags()
    latest = max((ver_num(t) for t in tags), default=())
    if latest and ver_num(version) <= latest:
        print("SKIP older than latest", latest)
        return 0

    # جمع الأجزاء
    out = os.path.join(tempfile.mkdtemp(), "upload.apk")
    with open(out, "wb") as f:
        for i in range(1, parts + 1):
            url = f"{SB}/storage/v1/object/content/apk-pending/{rid}/part-%03d" % i
            r = urllib.request.Request(url, headers={"apikey": KEY, "Authorization": "Bearer " + KEY})
            with urllib.request.urlopen(r, timeout=300) as resp:
                f.write(resp.read())
    got = os.path.getsize(out)
    print("SIZE", got, "EXPECTED", size)
    if size and got != size:
        raise SystemExit("size mismatch")

    tag = "v" + version
    gh("release", "create", tag, out + "#almuslim-" + version + ".apk",
       "--title", version, "--notes", "تحديث مرفوع من لوحة التحكم.", "--latest")
    print("RELEASED", tag)

    # الباتش التفاضلى من آخر إصدار قبله
    patch_path, patch_from = "", ""
    try:
        prev = [t for t in published_tags() if t != tag]
        prev = sorted(prev, key=ver_num)[-1] if prev else ""
        if prev:
            pdir = tempfile.mkdtemp()
            gh("release", "download", prev, "-p", "*.apk", "-D", pdir)
            old = [os.path.join(pdir, n) for n in os.listdir(pdir) if n.endswith(".apk")][0]
            patch_path = os.path.join(pdir, "patch-%s-%s.patch" % (prev.lstrip("v"), version))
            subprocess.run(["python3", "tools/apk-delta.py", old, out, patch_path], check=True)
            gh("release", "upload", tag, patch_path, "--clobber")
            patch_from = prev.lstrip("v")
            print("PATCH", patch_path, "from", patch_from, "size", os.path.getsize(patch_path))
    except Exception as ex:  # الباتش مش شرط: الـAPK ينزل لوحده لو حصلت مشكلة
        print("patch skipped:", ex)
        patch_path = ""

    # صفحات الموقع: نفس السكربت اللى بيحدّث index/download.html
    try:
        subprocess.run(["python3", "tools/update_download.py"], check=False)
    except Exception as ex:
        print("pages update skipped:", ex)

    # release.json بالقيم الحقيقية (هو اللى الصفحة بتقراه قبل أى حاجة)
    now = datetime.datetime.now(datetime.timezone.utc)
    size_mib = "%.1f" % (got / (1024 * 1024))
    doc = {
        "version": version,
        "sizeMb": size_mib,
        "sizeBytes": got,
        "url": "https://github.com/%s/releases/download/%s/almuslim-%s.apk" % (REPO, tag, version),
        "sha256": sha256_file(out),
        "lastUpdated": arabic_date(now),
        "releasePage": "https://github.com/%s/releases/tag/%s" % (REPO, tag),
        "savedAt": now.strftime("%Y-%m-%dT%H:%M:%S.000Z"),
        "patches": [],
    }
    if patch_path and os.path.exists(patch_path):
        psize = os.path.getsize(patch_path)
        doc.update({
            "patchUrl": "https://github.com/%s/releases/download/%s/%s" % (REPO, tag, os.path.basename(patch_path)),
            "patchFrom": patch_from,
            "patchSizeMb": "%.2f" % (psize / (1024 * 1024)),
            "patchSizeBytes": psize,
            "patchSha256": sha256_file(patch_path),
        })
        doc["patches"] = [{
            "from": patch_from,
            "url": doc["patchUrl"],
            "sha256": doc["patchSha256"],
            "size": psize,
        }]
    with open("release.json", "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("release.json written:", version, size_mib, "MiB")

    # رقم الإصدار الاحتياطى فى اللوحة (panel/config.js) — بيتحدّث مع كل نشر
    try:
        cfgp = "panel/config.js"
        if os.path.exists(cfgp):
            txt = open(cfgp, encoding="utf-8").read()
            new_txt = re.sub(r'(APP_VERSION\s*:\s*")[^"]*(")', r'\g<1>%s\g<2>' % version, txt, count=1)
            if new_txt != txt:
                open(cfgp, "w", encoding="utf-8").write(new_txt)
                print("CONFIG_VERSION", version)
    except Exception as ex:
        print("config version bump failed:", ex)

    # كوميت التحديث عشان الموقع المنشور يقراه — لو الـpush فشل، الـrun كله يفشل
    subprocess.run(["git", "config", "user.name", "github-actions[bot]"], check=True)
    subprocess.run(["git", "config", "user.email", "41898282+github-actions[bot]@users.noreply.github.com"], check=True)
    subprocess.run(["git", "add", "release.json", "index.html", "download.html", "panel/config.js"], check=True)
    if subprocess.run(["git", "diff", "--cached", "--quiet"]).returncode != 0:
        subprocess.run(["git", "commit", "-m", "الإصدار %s: تحديث الموقع والـrelease.json تلقائيًا" % version], check=True)
        subprocess.run(["git", "push"], check=True)
        print("COMMITTED")
    else:
        print("nothing to commit")

    # تنظيف الرفع المعلّق: أجزاء الـAPK + طلب الرفع
    hdrs = {"apikey": KEY, "Authorization": "Bearer " + KEY}
    for i in range(1, parts + 1):
        try:
            req = urllib.request.Request(
                f"{SB}/storage/v1/object/content/apk-pending/{rid}/part-%03d" % i,
                headers=hdrs, method="DELETE")
            urllib.request.urlopen(req, timeout=60).read()
        except Exception as ex:
            print("part delete failed:", i, ex)
    print("PENDING_PARTS_CLEANED")
    try:
        req = urllib.request.Request(f"{SB}/rest/v1/app_settings?key=eq.apk_upload_request",
                                     headers=hdrs, method="DELETE")
        urllib.request.urlopen(req, timeout=60).read()
        print("REQUEST_ROW_DELETED")
    except Exception as ex:
        # المفتاح العلنى مش مسموح له يمسح صفوف app_settings — اللوحة بتمسحه أول ما تتفتح
        print("REQUEST_ROW_DELETE_REFUSED:", ex)

    # نسخة واحدة بس على GitHub: نمسح الإصدارات القديمة وتاجاتها بعد نجاح الجديد
    try:
        for t in published_tags():
            if t == tag:
                continue
            gh("release", "delete", t, "--yes", "--cleanup-tag")
            print("old release deleted:", t)
    except Exception as ex:
        print("old release cleanup skipped:", ex)

    print("SHA256_APK", doc["sha256"])
    print("DONE", tag)
    return 0


if __name__ == "__main__":
    sys.exit(main())
