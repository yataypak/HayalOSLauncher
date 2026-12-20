"""Fetch full, openly available editions for APK assets, never snippets."""
import concurrent.futures
import hashlib
import io
import json
import pathlib
import re
import urllib.parse
import urllib.request
import zipfile
import xml.etree.ElementTree as ET
from collections import Counter

ROOT = pathlib.Path(__file__).resolve().parents[1] / "app/src/main/assets/haybook"
OUT = ROOT / "starter"
OUT.mkdir(exist_ok=True)
PLAN = json.loads((ROOT / "starter_plan.json").read_text(encoding="utf-8"))
UA = "HayalOS HayBook starter pack (https://github.com/yataypak/HayalOSLauncher)"
LIMIT = 40_000_000

def fetch(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": UA}), timeout=35) as response:
        if urllib.parse.urlparse(response.geturl()).scheme != "https":
            raise ValueError("Non-HTTPS redirect")
        data = response.read(LIMIT + 1)
        if len(data) > LIMIT:
            raise ValueError("File too large")
        return data

def check(row, data):
    minimum = row["minChars"]
    if row.get("wikiPage"):
        with zipfile.ZipFile(io.BytesIO(data)) as book:
            if book.read("mimetype") != b"application/epub+zip":
                raise ValueError("Invalid EPUB")
            count = 0
            for entry in book.infolist():
                if entry.filename.lower().endswith((".xhtml", ".html", ".htm")):
                    if entry.file_size > 2_000_000:
                        raise ValueError("Oversized chapter")
                    root = ET.fromstring(book.read(entry))
                    count += len(" ".join(root.itertext()))
            if count < minimum:
                raise ValueError("Incomplete/short EPUB")
    else:
        text = data.decode("utf-8-sig")
        start = re.search(r"\*\*\*\s*START OF (?:THE |THIS )?PROJECT GUTENBERG", text, re.I)
        end = re.search(r"\*\*\*\s*END OF (?:THE |THIS )?PROJECT GUTENBERG", text, re.I)
        if not start or not end or end.start() - start.end() < minimum:
            raise ValueError("Missing full-text boundaries or short text")

def prepare(row):
    wiki = row.get("wikiPage")
    filename = ("wiki" + str(abs(row["id"])) + ".epub") if wiki else ("pg" + str(row["id"]) + ".txt")
    path = OUT / filename
    urls = (["https://ws-export.wmcloud.org/?" + urllib.parse.urlencode({"lang":"tr","format":"epub-3","page":wiki})] if wiki else [
        f"https://www.gutenberg.org/cache/epub/{row['id']}/pg{row['id']}.txt",
        f"https://www.gutenberg.org/files/{row['id']}/{row['id']}-0.txt",
    ])
    try:
        if path.exists():
            data = path.read_bytes()
            check(row, data)
        else:
            for url in urls:
                try:
                    data = fetch(url)
                    check(row, data)
                    break
                except Exception as exc:
                    last = exc
            else:
                raise last
            path.write_bytes(data)
        return dict(row, file=filename, sha256=hashlib.sha256(data).hexdigest())
    except Exception as exc:
        path.unlink(missing_ok=True)
        print("::warning::HayBook " + str(row["id"]) + ": " + str(exc)[:180], flush=True)
        return None

def main():
    # Limited concurrency; cache successful editions between CI builds.
    with concurrent.futures.ThreadPoolExecutor(max_workers=3) as pool:
        results = [row for row in pool.map(prepare, PLAN) if row is not None]
    (OUT / "manifest.json").write_text(json.dumps(results, ensure_ascii=False), encoding="utf-8")
    counts = Counter(row["category"] for row in results)
    print("HayBook verified downloads:", len(results), "/", len(PLAN), dict(counts), flush=True)
    for category, required in Counter(row["category"] for row in PLAN).items():
        if counts[category] < min(required, 5):
            print(f"::warning::HayBook {category}: {counts[category]} full files; missing entries remain downloadable.")
    # Network outages must not disable launcher releases. Only verified files are advertised as installed.

if __name__ == "__main__":
    main()
