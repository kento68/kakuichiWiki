"""登録済み記事の画面表示と出典表示を読み取り確認する。"""
from pathlib import Path
from urllib.request import urlopen
import html

root = Path(__file__).resolve().parents[1]
receipt = root / 'config/local/mrp-import-20261007/receipt.tsv'
rows = receipt.read_text(encoding='utf-8').splitlines()
for row in rows:
    article_id, title = row.split('\t', 1)
    with urlopen('http://localhost:8080/kakuichiWiki/word?id=' + article_id, timeout=15) as response:
        page = html.unescape(response.read().decode('utf-8'))
        if response.status != 200 or title not in page or '取込元SHA-256' not in page:
            raise RuntimeError('表示確認に失敗した記事ID: ' + article_id)
print('HTTP_VERIFIED=' + str(len(rows)))
