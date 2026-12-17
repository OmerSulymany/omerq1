#!/usr/bin/env python3
"""Embed the traditional headings transcribed by Hebrew Wikisource, CC BY-SA 4.0."""
import json,re,urllib.parse,urllib.request,pathlib,time
from html.parser import HTMLParser
REV=2981798
URL='https://he.wikisource.org/w/api.php?'+urllib.parse.urlencode({'action':'parse','oldid':REV,'prop':'text','format':'json','formatversion':2})
class Blocks(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts=[]
    def handle_starttag(self,tag,attrs):
        if tag in ('p','div','li','br','h2','h3','h4','dt','dd','tr','td','th'): self.parts.append('\n')
    def handle_endtag(self,tag):
        if tag in ('p','div','li','h2','h3','h4','dt','dd','tr','td','th'): self.parts.append('\n')
    def handle_data(self,data): self.parts.append(data)
def gem(n):
    s=''
    for k,c in [(100,'ק'),(90,'צ'),(80,'פ'),(70,'ע'),(60,'ס'),(50,'נ'),(40,'מ'),(30,'ל'),(20,'כ')]:
        while n>=k: s+=c; n-=k
    if n in (15,16): return s+('טו' if n==15 else 'טז')
    if n>=10: s+='י'; n-=10
    return s+('אבגדהוזחט'[n-1] if n else '')
def parse(raw):
    p=Blocks(); p.feed(raw)
    lines=[re.sub(r'\s+',' ',x).strip() for x in ''.join(p.parts).splitlines()]
    lines=[re.sub(r'[\u200e\u200f\u202a-\u202e]','',x) for x in lines if x]
    out={}; pos=0
    for n in range(1,151):
        pattern=r'^'+gem(n)+r'[.׃]\s*(.*)$'
        while pos<len(lines) and not re.match(pattern,lines[pos]): pos+=1
        if pos>=len(lines): raise ValueError(f'Missing heading {n}')
        first=re.match(pattern,lines[pos]).group(1).strip()
        pos+=1
        if not first:
            if pos>=len(lines): raise ValueError(f'Missing text {n}')
            first=lines[pos]; pos+=1
        if len(first)<8 or not re.search('[א-ת]',first): raise ValueError(f'Invalid heading {n}')
        out[n]=first
    if len(out)!=150 or 'אוהב' not in out[20] or 'צרה' not in out[20] or 'מצרים' not in out[78]: raise ValueError('Heading alignment failed')
    return out
def fetch():
    for i in range(3):
        try:
            req=urllib.request.Request(URL,headers={'User-Agent':'TehillimReader/2.1 (offline liturgical reader; https://github.com/OmerSulymany/omerq1)'})
            with urllib.request.urlopen(req,timeout=40) as f: return json.load(f)['parse']['text']
        except Exception:
            if i==2: raise
            time.sleep(2**i)
out=parse(fetch())
path=pathlib.Path('app/src/main/assets/index.html')
s=path.read_text(encoding='utf-8')
s=re.sub(r'<script id="traditional-intros" type="application/json">.*?</script>','',s,flags=re.S)
block='<script id="traditional-intros" type="application/json">'+json.dumps(out,ensure_ascii=False).replace('<','\\u003c')+'</script>'
marker='<script>\nconst $='
if marker not in s: raise ValueError('Insertion marker missing')
s=s.replace(marker,block+marker,1)
s=s.replace('כותרות מסורתיות: תהלים מנוקד ומפוסק / תוכן, ויקיטקסט (CC BY-SA 4.0), כאשר שולבו בבנייה; אחרת מוצגים תקצירים מסומנים. פרק כ׳ כולל כותרת לפי צילום המשתמש.','כותרות מסורתיות: תמלול תורמי ויקיטקסט, תהלים מנוקד ומפוסק/תוכן, גרסה 2981798, CC BY-SA 4.0. כתובת המקור: https://he.wikisource.org/w/index.php?oldid=2981798 . רישיון: https://creativecommons.org/licenses/by-sa/4.0/ . נוסח זה כולל התאמות כתיב ואינו העתק מאומת של מהדורת אהל יוסף יצחק.')
path.write_text(s,encoding='utf-8')
check=re.search(r'<script id="traditional-intros" type="application/json">(.*?)</script>',s,re.S)
assert check and len(json.loads(check.group(1)))==150
print('Verified 150 traditional headings; embedded offline.')
