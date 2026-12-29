#!/usr/bin/env python3
"""يحدّث رقم الإصدار والحجم ولينك التحميل فى index.html (وdownload.html بقى تحويل ليه)
من آخر Release على GitHub. لو أى حاجة مش مظبوطة، الملفات ما بتتلمسش
وزرار التحميل بيفضل شغال على آخر قيمة سليمة."""
import json
import os
import re
import sys
import urllib.request

REPO = os.environ.get("GITHUB_REPOSITORY", "MohamedEskander1994/almuslim-app")
TOKEN = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN") or ""
API = f"https://api.github.com/repos/{REPO}/releases?per_page=30"

PAGES = ["index.html"]  # download.html بقى تحويل لـindex.html، مش صفحة مستقلة


def fetch_releases():
    req = urllib.request.Request(API, headers={
        "Accept": "application/vnd.github+json",
        "User-Agent": "almuslim-site-updater",
        **({"Authorization": f"Bearer {TOKEN}"} if TOKEN else {}),
    })
    with urllib.request.urlopen(req, timeout=20) as r:
        return json.loads(r.read().decode("utf-8"))


def pick_apk(releases):
    for rel in releases:
        if rel.get("draft") or rel.get("prerelease"):
            continue
        for asset in rel.get("assets") or []:
            name = asset.get("name") or ""
            url = asset.get("browser_download_url") or ""
            size = asset.get("size") or 0
            if name.endswith(".apk") and url and size > 0:
                tag = rel.get("tag_name") or ""
                version = tag[1:] if tag[:1] in ("v", "V") else tag
                if not re.fullmatch(r"\d+(\.\d+){1,3}", version or ""):
                    continue
                return version, url, size
    return None



AR_MONTHS = ["يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
             "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"]


def arabic_date(dt):
    """٢٣ ديسمبر ٢٠٢٦ — نفس شكل التاريخ اللى الصفحة بتعرضه."""
    digits = str.maketrans("0123456789", "٠١٢٣٤٥٦٧٨٩")
    return f"{dt.day} {AR_MONTHS[dt.month - 1]} {dt.year}".translate(digits)


def update(path, version, url, size_mib):
    with open(path, encoding="utf-8") as f:
        src = f.read()
    out = src
    # لينك زرار التحميل (الصفحتين)
    out = re.sub(r'(id="android-dl-btn"[^>]*?href=")[^"]*(")',
                 lambda m: m.group(1) + url + m.group(2), out)
    # رقم الإصدار
    out = re.sub(r'(الإصدار\s*<bdi[^>]*>)[^<]*(</bdi>)',
                 lambda m: m.group(1) + version + m.group(2), out)
    # الحجم
    out = re.sub(r'(<bdi[^>]*>)\d+(?:\.\d+)?(</bdi>\s*ميجابايت)',
                 lambda m: m.group(1) + size_mib + m.group(2), out)
    if out != src:
        with open(path, "w", encoding="utf-8") as f:
            f.write(out)
        return True
    return False


def main():
    try:
        releases = fetch_releases()
    except Exception as e:  # شبكة/حد استخدام/توكن: نسيب الصفحة زى ما هى
        print(f"skip: could not read releases ({e})")
        return 0
    picked = pick_apk(releases)
    if not picked:
        print("skip: no release with an apk asset")
        return 0
    version, url, size = picked
    size_mib = f"{size / (1024 * 1024):.1f}"
    # تحقّق أخير قبل اللمس: اللينك لازم يكون شكل release حقيقى
    if f"/releases/download/" not in url or not url.endswith(".apk"):
        print(f"skip: unexpected asset url {url}")
        return 0
    changed = [p for p in PAGES if os.path.exists(p) and update(p, version, url, size_mib)]
    # ملف الإصدار اللى الصفحة بتقراه بلا كاش (عشان مفيش حد يشوف إصدار قديم من الكاش)
    try:
        import datetime
        doc = {
            "version": version,
            "sizeMb": size_mib,
            "url": url,
            "lastUpdated": arabic_date(datetime.datetime.now(datetime.timezone.utc)),
            "releasePage": f"https://github.com/{REPO}/releases/tag/v{version}",
            "savedAt": datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.000Z"),
        }
        with open("release.json", "w", encoding="utf-8") as f:
            json.dump(doc, f, ensure_ascii=False, indent=2)
            f.write("\n")
        changed.append("release.json")
    except Exception as e:
        print(f"warn: release.json not written ({e})")
    print(f"release {version} · {size_mib} MiB · {url}")
    print("changed: " + (", ".join(changed) if changed else "nothing"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
