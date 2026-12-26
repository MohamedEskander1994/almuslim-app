#!/usr/bin/env python3
"""تحديث تفاضلى للتطبيق: يبني patch بين APK قديم وAPK جديد.

الصيغة (AMDP1): رأس + أوامر (نسخ من القديم / بيانات جديدة)، والكل مضغوط gzip.
التطبيق بيفكّ الضغط، بينفّذ الأوامر، ويتأكد من sha256 الناتج قبل التثبيت.
"""
import sys, zlib, struct, hashlib, os

MAGIC = b"AMDP1\n"
BLOCK = 4096
MIN_MATCH = BLOCK           # أى تطابق أقل من بلوك ما يستاهلش


def varint(n):
    out = bytearray()
    while True:
        b = n & 0x7F
        n >>= 7
        if n:
            out.append(b | 0x80)
        else:
            out.append(b)
            return bytes(out)


def build(old, new):
    old_len = len(old)
    # فهرس: hash كل بلوك فى القديم -> أول مواضع
    index = {}
    for off in range(0, old_len - BLOCK + 1, BLOCK):
        h = zlib.adler32(old[off:off + BLOCK])
        index.setdefault(h, []).append(off)

    out = bytearray()
    out += MAGIC
    out += varint(BLOCK)
    out += varint(len(new))
    out += hashlib.sha256(new).digest()

    pos = 0
    lit = bytearray()

    def flush_lit():
        nonlocal lit
        if lit:
            out.extend(b"\x02")
            out.extend(varint(len(lit)))
            out.extend(lit)
            lit = bytearray()

    n = len(new)
    while pos < n:
        best_off, best_len = -1, 0
        if pos + BLOCK <= n:
            h = zlib.adler32(new[pos:pos + BLOCK])
            for off in index.get(h, ())[:8]:
                if old[off:off + BLOCK] != new[pos:pos + BLOCK]:
                    continue
                # نمدّد التطابق بلوك ورا بلوك
                ln = BLOCK
                while (pos + ln + BLOCK <= n and off + ln + BLOCK <= old_len and
                       old[off + ln:off + ln + BLOCK] == new[pos + ln:pos + ln + BLOCK]):
                    ln += BLOCK
                # ونمدّده بايت بايت فى آخره
                while pos + ln < n and off + ln < old_len and old[off + ln] == new[pos + ln]:
                    ln += 1
                if ln > best_len:
                    best_off, best_len = off, ln
                if best_len >= BLOCK * 8:
                    break
        if best_len >= MIN_MATCH:
            flush_lit()
            out.extend(b"\x01")
            out.extend(varint(best_len))
            out.extend(varint(best_off))
            pos += best_len
        else:
            lit.append(new[pos])
            pos += 1
    flush_lit()
    return bytes(out)


def main():
    if len(sys.argv) != 4:
        print("usage: apk-delta.py <old.apk> <new.apk> <out.patch>", file=sys.stderr)
        return 2
    old = open(sys.argv[1], "rb").read()
    new = open(sys.argv[2], "rb").read()
    raw = build(old, new)
    # gzip معناها: zlib wrapper — Java InflaterInputStream بيقراها عادى
    comp = zlib.compress(raw, 9)
    with open(sys.argv[3], "wb") as f:
        f.write(comp)
    print("old=%d new=%d raw=%d patch=%d (%.2f%% من الـAPK)" % (
        len(old), len(new), len(raw), len(comp), 100.0 * len(comp) / len(new)))
    print("sha256_new=" + hashlib.sha256(new).hexdigest())
    return 0


if __name__ == "__main__":
    sys.exit(main())
