"""
يبني تخطيط صفحات المصحف من مصدر المطبوع (zonetecde/mushaf-layout v2، mushaf/QPC1).
المدخل: ملفات qpc/page-NNN.json (٦٠٤ صفحة) + نص التطبيق الحالي.
المخرج: صفحات بنفس هيكل quran-lines.json، بنفس كلمات التطبيق بالظبط (٧٧٤٢٩ كلمة)،
والفرق الوحيد هو مواضع قطع السطور وسطور البسملة وأسماء السور.

قاعدة الربط: بالنص مش بالرقم — المصدر بيضيف رقم الآية ككلمة في آخرها فبتتشال.
"""
import json, glob, difflib
from collections import defaultdict

QA='/tmp/native/almuslim-native/app/src/main/assets/quran-lines.json'
asset=json.load(open(QA))
ours=defaultdict(list)
for pg in asset['pages']:
    for line in pg['l']:
        for it in line:
            if isinstance(it,list) and len(it)==3:
                for w in it[2]: ours[(it[0],it[1])].append(w)

ds={}
for f in sorted(glob.glob('qpc/page-*.json')):
    d=json.load(open(f)); ds[d['page']]=d['lines']

# 1) خريطة فهرس كلمة المصدر -> فهرس كلمتنا، لكل آية
DIGITS=set('٠١٢٣٤٥٦٧٨٩')
def is_num(t): return bool(t) and all(ch in DIGITS for ch in t)
src_words=defaultdict(list)
for pg,lines in ds.items():
    for ln in lines:
        for w in (ln.get('words') or []):
            s,a,i=map(int,w['location'].split(':'))
            if is_num(w['word']): continue
            src_words[(s,a)].append((i,w['word']))
idx_map={}
for key,pairs in src_words.items():
    o=ours.get(key,[])
    if not o: continue
    pairs.sort()
    if len(pairs)==len(o):
        for (i,_),j in zip(pairs,range(len(o))): idx_map[(key[0],key[1],i)]=j
    else:
        dwords=[p[1] for p in pairs]
        sm=difflib.SequenceMatcher(a=dwords,b=o,autojunk=False)
        m={}
        for tag,i1,i2,j1,j2 in sm.get_opcodes():
            if tag=='equal':
                for k in range(i2-i1): m[i1+k]=j1+k
            elif tag=='replace':
                for k in range(i2-i1):
                    if j2>j1: m[i1+k]=j1+min(k,j2-j1-1)
            elif tag=='insert':  # كلمات عندنا مش عند المصدر
                pass
        # أي كلمة مصدر ملهاش مقابل: ناخد أقرب فهرس
        last=0
        for i in sorted(i for i,_ in pairs):
            if i in m: last=m[i]
            else: m[i]=last
        idx_map.update({(key[0],key[1],i):j for i,j in m.items()})

# 2) لكل آية: خريطة كلمتنا -> رقم السطر (من أول إشارة)
word_line={}
for pg,lines in ds.items():
    for ln in lines:
        for w in (ln.get('words') or []):
            s,a,i=map(int,w['location'].split(':'))
            if is_num(w['word']): continue
            j=idx_map.get((s,a,i))
            if j is None: continue
            k=(s,a,j)
            if k not in word_line: word_line[k]=ln['line']

# 3) الكلمات اللي ملهاش سطر: تاخد سطر اللي قبلها
for key,words in ours.items():
    for j in range(len(words)):
        if (key[0],key[1],j) not in word_line:
            prev=word_line.get((key[0],key[1],j-1)) or word_line.get((key[0],key[1],j+1)) or 1
            word_line[(key[0],key[1],j)]=prev

# 4) بناء الصفحات بكلماتنا
pages=[]
for pg in range(1,605):
    out=[]
    for ln in ds[pg]:
        t=ln.get('type')
        if t=='surah-header':
            # رقم السورة = أول آية في السطر النصي اللي بعده
            n=None
            out.append({'t':'surah','name':ln.get('text',''),'line':ln['line']})
        elif t=='basmala':
            out.append({'t':'basmala','line':ln['line']})
        else:
            items=[]; cur=None
            for w in (ln.get('words') or []):
                if is_num(w['word']): continue
                s,a,i=map(int,w['location'].split(':'))
                j=idx_map.get((s,a,i))
                if j is None: continue
                if word_line.get((s,a,j))!=ln['line']: continue
                word=ours[(s,a)][j]
                if cur!=(s,a):
                    if cur is not None: items.append([cur[0],cur[1],[]])
                    items.append([s,a,[word]]); cur=(s,a)
                else:
                    items[-1][2].append(word)
            if items: items.append([cur[0],cur[1],[]])
            out.append({'t':'text','items':items,'line':ln['line']})
    pages.append(out)

tot=sum(len(it[2]) for pg in pages for l in pg if l['t']=='text' for it in l['items'])
print('total words',tot)
# تحقق: كل آية كلماتها بنفس ترتيبنا
built=defaultdict(list)
for pg in pages:
    for l in pg:
        if l['t']=='text':
            for it in l['items']:
                built[(it[0],it[1])].extend(it[2])
bad=[k for k in ours if built.get(k)!=ours[k]]
print('ayahs with different words/order:',len(bad), bad[:5])
json.dump(pages, open('/tmp/print/newpages2.json','w'), ensure_ascii=False)
print('saved')
