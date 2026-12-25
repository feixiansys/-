#!/usr/bin/env python3
"""把 hunterhug/china-history 的 HTML 转成 App 内置的离线内容包。

用法: python3 tools/build_content.py <仓库目录> <输出 assets 目录>
生成: books.json、books/<id>.json、p/<id>/<章节>_{o,b}.html、css/reader.css、js/reader.js
"""
import html as htmllib
import json
import os
import re
import shutil
import sys

BOOK_ORDER = [
    "史记", "汉书", "后汉书", "三国志", "晋书", "宋书", "南齐书", "梁书", "陈书",
    "魏书", "北齐书", "周书", "隋书", "南史", "北史", "旧唐书", "新唐书",
    "旧五代史", "新五代史", "宋史", "辽史", "金史", "元史", "明史",
]

ROW_RE = re.compile(r"<p class=['\"]chapter['\"]>(.*?)</p>", re.S)
H2_RE = re.compile(r"<h2[^>]*>(.*?)</h2>", re.S)
LINK_RE = re.compile(r"<a[^>]*href=['\"]([^'\"]+)['\"][^>]*>（(原文|译文|白话|段译)）</a>")
TAG_RE = re.compile(r"<[^>]+>")


def text_of(fragment):
    return htmllib.unescape(TAG_RE.sub("", fragment)).strip()


def read(path):
    with open(path, encoding="utf-8", errors="ignore") as f:
        return f.read()


def parse_index(book_dir):
    """解析目录页，返回 (meta, sections)。sections: [{title, chapters:[{title, links:{版本:相对路径}}]}]"""
    idx_files = [f for f in os.listdir(book_dir) if f.endswith(".html")]
    if not idx_files:
        raise FileNotFoundError(book_dir)
    index = os.path.join(book_dir, idx_files[0])
    src = read(index)
    meta = {}
    m = re.search(r"<h1[^>]*id=['\"]title['\"][^>]*>(.*?)</h1>", src, re.S)
    meta["title"] = text_of(m.group(1)) if m else os.path.basename(book_dir)
    m = re.search(r"<p[^>]*id=['\"]author['\"][^>]*>(.*?)</p>", src, re.S)
    meta["author"] = text_of(m.group(1)) if m else ""
    m = re.search(r"<p[^>]*id=['\"]intro['\"][^>]*>(.*?)</p>", src, re.S)
    meta["intro"] = text_of(m.group(1)) if m else ""

    body = src[src.find("<body"):]
    sections = []
    pending = None  # 当前小节
    pos = 0
    events = []
    for m in H2_RE.finditer(body):
        events.append((m.start(), "h2", m.group(1)))
    for m in ROW_RE.finditer(body):
        events.append((m.start(), "row", m.group(1)))
    events.sort(key=lambda e: e[0])

    for _, kind, payload in events:
        if kind == "h2":
            title = text_of(payload)
            # 目录页的小节标题 h2 往往重复，跳过空标题
            if title:
                pending = {"title": title, "chapters": []}
                sections.append(pending)
        else:
            links = {}
            for href, label in LINK_RE.findall(payload):
                links[label] = os.path.normpath(href.lstrip("./"))
            first = payload.split("<a")[0]
            title = text_of(first)
            if not title:
                continue
            if pending is None:
                pending = {"title": "", "chapters": []}
                sections.append(pending)
            pending["chapters"].append({"title": title, "links": links})
    return meta, sections


def clean_chapter(src):
    """只保留 h1 + 正文段落，去掉导航、页脚、脚本和版本跳转链接。"""
    i = src.find("<h1")
    if i < 0:
        return None
    end = len(src)
    for marker in ("<div class='pn'>", '<div class="pn">', "<footer"):
        k = src.find(marker, i)
        if k >= 0:
            end = min(end, k)
    content = src[i:end]
    content = re.sub(r"<span[^>]*font-size:small[^>]*>.*?</span>", "", content, flags=re.S)
    content = re.sub(r"<a\b[^>]*>", "", content)
    content = content.replace("</a>", "")
    content = re.sub(r"<script.*?</script>", "", content, flags=re.S)
    content = content.strip()
    if not content.startswith("<h1"):
        return None
    return content


PAGE_TMPL = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="stylesheet" href="../../css/reader.css">
<title>{title}</title>
</head>
<body>
<article>
{content}
</article>
<script src="../../js/reader.js"></script>
</body>
</html>
"""

READER_CSS = """*{box-sizing:border-box;-webkit-tap-highlight-color:transparent}
:root{--fs:19px;--bg:#f6efdf;--fg:#2f2b26;--muted:#7d7466;--line:#e0d5c0;--accent:#9a2b2b}
html{background:var(--bg)}
body{margin:0;background:var(--bg);color:var(--fg);
font-family:"Noto Serif SC","Source Han Serif SC","Songti SC","STSong","SimSun",serif;
font-size:var(--fs);line-height:1.95;text-align:justify;-webkit-text-size-adjust:100%}
article{max-width:46em;margin:0 auto;padding:20px 20px 96px}
article h1{font-size:1.3em;line-height:1.6;text-align:center;letter-spacing:1px;margin:14px 0 26px;font-weight:700}
article h2{font-size:1.1em;text-align:center;margin:1.4em 0 .8em;font-weight:700}
article p{margin:0 0 .75em;text-indent:2em;text-justify:inter-ideograph}
article p + p{margin-top:.1em}
article table{border-collapse:collapse;width:100%;font-size:.85em;margin:1em 0}
article td,article th{border:1px solid var(--line);padding:4px 6px}
body.night{--bg:#14161a;--fg:#c6c2b8;--muted:#8d8779;--line:#2c3038;--accent:#cf8f8f}
"""

READER_JS = """(function(){
  var last=0;
  function report(){
    var d=document.documentElement;
    var max=d.scrollHeight-window.innerHeight;
    var p=max>8?Math.min(1,Math.max(0,window.scrollY/max)):0;
    if(window.Android&&Android.onScroll)Android.onScroll(Math.round(p*1000));
  }
  window.addEventListener('scroll',function(){
    var n=Date.now();
    if(n-last>180){last=n;report();}
  },{passive:true});
  window.__apply=function(fs,night){
    document.documentElement.style.setProperty('--fs',fs+'px');
    document.body.classList.toggle('night',!!night);
  };
  window.__goto=function(p){
    var d=document.documentElement;
    var max=d.scrollHeight-window.innerHeight;
    window.scrollTo(0,Math.round(max*p/1000));
  };
})();
"""


def main():
    src_root, out_root = sys.argv[1], sys.argv[2]
    if os.path.isdir(out_root):
        shutil.rmtree(out_root)
    for sub in ("books", "p", "css", "js"):
        os.makedirs(os.path.join(out_root, sub), exist_ok=True)
    with open(os.path.join(out_root, "css", "reader.css"), "w", encoding="utf-8") as f:
        f.write(READER_CSS)
    with open(os.path.join(out_root, "js", "reader.js"), "w", encoding="utf-8") as f:
        f.write(READER_JS)

    books = []
    for idx, title in enumerate(BOOK_ORDER, 1):
        bid = "b%02d" % idx
        book_dir = os.path.join(src_root, title)
        alt_dir = os.path.join(src_root, title + "-白话")
        if not os.path.isdir(book_dir):
            print("跳过（缺目录）:", title)
            continue
        meta, sections = parse_index(book_dir)
        os.makedirs(os.path.join(out_root, "p", bid), exist_ok=True)

        # 白话目录按 (小节, 章节) 建索引
        alt_map = {}
        if os.path.isdir(alt_dir):
            _, alt_sections = parse_index(alt_dir)
            for sec in alt_sections:
                for ch in sec["chapters"]:
                    path = ch["links"].get("白话") or ch["links"].get("译文")
                    if path:
                        alt_map[(sec["title"], ch["title"])] = os.path.join(alt_dir, path)
                        alt_map[(None, ch["title"])] = os.path.join(alt_dir, path)

        out_sections = []
        seq = 0
        missing = 0
        for sec in sections:
            out_chapters = []
            for ch in sec["chapters"]:
                orig_rel = ch["links"].get("原文")
                bai_rel = ch["links"].get("译文") or ch["links"].get("白话")
                orig_path = os.path.join(book_dir, orig_rel) if orig_rel else None
                bai_path = os.path.join(book_dir, bai_rel) if bai_rel else None
                if bai_path is None:
                    bai_path = alt_map.get((sec["title"], ch["title"])) or alt_map.get((None, ch["title"]))
                if orig_path is None:
                    # 极少数书目录只挂了白话
                    orig_path = bai_path
                    bai_path = None
                if not orig_path or not os.path.isfile(orig_path):
                    missing += 1
                    continue
                content = clean_chapter(read(orig_path))
                if not content:
                    missing += 1
                    continue
                seq += 1
                stem = "%04d" % seq
                orig_out = "p/%s/%s_o.html" % (bid, stem)
                with open(os.path.join(out_root, orig_out), "w", encoding="utf-8") as f:
                    f.write(PAGE_TMPL.format(title=htmllib.escape("%s·%s" % (title, ch["title"])),
                                             content=content))
                bai_out = None
                if bai_path and os.path.isfile(bai_path):
                    bai_content = clean_chapter(read(bai_path))
                    if bai_content:
                        bai_out = "p/%s/%s_b.html" % (bid, stem)
                        with open(os.path.join(out_root, bai_out), "w", encoding="utf-8") as f:
                            f.write(PAGE_TMPL.format(title=htmllib.escape("%s·%s·白话" % (title, ch["title"])),
                                                     content=bai_content))
                out_chapters.append({"t": ch["title"], "o": orig_out, "b": bai_out})
            if out_chapters:
                out_sections.append({"title": sec["title"], "chapters": out_chapters})

        author = meta["author"]
        if author.startswith(title + "，"):
            author = author[len(title) + 1:]
        intro = meta["intro"]
        if intro.startswith("介绍："):
            intro = intro[len("介绍："):]
        book = {"id": bid, "title": title, "author": author, "intro": intro, "sections": out_sections}
        with open(os.path.join(out_root, "books", bid + ".json"), "w", encoding="utf-8") as f:
            json.dump(book, f, ensure_ascii=False, separators=(",", ":"))
        books.append({"id": bid, "title": title, "author": author, "intro": intro})
        nchap = sum(len(s["chapters"]) for s in out_sections)
        nbai = sum(1 for s in out_sections for c in s["chapters"] if c["b"])
        print("%-3s %-6s 章节 %4d  白话 %4d  缺失 %d" % (bid, title, nchap, nbai, missing))

    with open(os.path.join(out_root, "books.json"), "w", encoding="utf-8") as f:
        json.dump({"books": books}, f, ensure_ascii=False, separators=(",", ":"))
    print("完成：%d 部书" % len(books))


if __name__ == "__main__":
    main()
