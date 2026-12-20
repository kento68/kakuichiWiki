"""Excelを変更せず、セル出典付きのWiki登録データへ変換する。"""
from pathlib import Path
import hashlib
import datetime
import xml.etree.ElementTree as ET
import openpyxl

root = Path(__file__).resolve().parents[1]
source = root / 'MRP_能率_進捗_不良率_算出基準レビュー依頼.xlsx'
out = root / 'config/local/mrp-import-20261007'
out.mkdir(exist_ok=True)
book = openpyxl.load_workbook(source, data_only=False)
cached = openpyxl.load_workbook(source, data_only=True)
sheet, examples = book.worksheets
digest = hashlib.sha256(source.read_bytes()).hexdigest()
payload = ET.Element('import', source=source.name, sha256=digest)
parent = 'MRP・能率・進捗・不良率 算出基準レビュー'

def value(v):
    if v is None:
        return ''
    if isinstance(v, datetime.datetime):
        return v.strftime('%Y-%m-%d')
    # 見出しの縦線は、既存フォームで禁止されているため安全な区切りへ置き換える。
    return str(v).replace('｜', ' / ')

def article(title, category, summary, content, notes, tags, english='', provenance=''):
    item = ET.SubElement(payload, 'article')
    for key, text in dict(word=title, category=category, summary=summary,
                          content=content, internalUsage='', notes=notes,
                          englishName=english, reading='', provenance=provenance).items():
        ET.SubElement(item, key).text = text
    for tag in ['算出基準レビュー', 'Excel取込'] + tags:
        ET.SubElement(item, 'tag').text = tag

intro = []
for r in list(range(1,10)) + list(range(68,75)):
    for c in range(1,6):
        cell=sheet.cell(r,c)
        if cell.value is not None:
            intro.append(f'{cell.coordinate}: {value(cell.value)}')
article(parent, '生産管理', 'MRP・能率・進捗・不良率の算出基準を確認するレビュー資料。原資料のレビュー判定欄は未記入。',
        '\n'.join(intro), '原資料はレビュー用のたたき台。承認済みの算出基準として扱わない。各用語・計算例は関連する記事を参照。',
        ['要確認'], provenance=f'{sheet.title} A1:J74')

# 同名の行は消さず、同一記事内に行番号とともに保存する。
groups = {}
group = ''
for r in range(12,66):
    group = value(sheet.cell(r,1).value) or group
    title = value(sheet.cell(r,2).value)
    if title:
        groups.setdefault(title, []).append((r,group))
for title, entries in groups.items():
    body=[]
    for r, group in entries:
        body.append(f'出典行: {sheet.title} {r}行 / 区分: {group}')
        for c in range(2,11):
            v=sheet.cell(r,c).value
            label=value(sheet.cell(11,c).value)
            body.append(f'{label}: {value(v) if v is not None else "未記入"}')
    has_definition=any(sheet.cell(r,c).value is not None for r,_ in entries for c in range(3,8))
    summary=next((value(sheet.cell(r,3).value) for r,_ in entries if sheet.cell(r,3).value), '原資料に名称のみ記載。定義・算出方法は未記入。')
    note='レビュー判定欄は未記入。本文中の確認メモを正式承認と解釈しない。'
    if title=='正味所要量':
        note+='\n要確認: レビュー依頼E17は安全在庫も控除する式だが、例計算G9は総所要量から現在庫・入荷予定だけを控除している。原文を保持している。'
    if title=='標準工数':
        note+='\n要確認: 標準CTが秒の場合、工数を分で表すには60で割る。例計算G19にはこの換算があり、レビュー依頼E43は換算を省略している。'
    if title=='生産能率【可動率】':
        note+='\n要確認: 例計算G20は段取り・実作業・清掃の合計だが、生産能率G21の分母はG20でなくB22。時間の集計範囲は原資料で要確認。'
    article(title, '品質' if entries[0][1]=='不良' else 'システム' if entries[0][1]=='アスプラス' else '生産管理',
            summary, '\n\n'.join(body), note, [entries[0][1], '要確認']+([] if has_definition else ['定義未記入']),
            provenance=f'{sheet.title} '+','.join(str(r) for r,_ in entries)+'行')

for r in range(70,74):
    title=value(sheet.cell(r,6).value)
    article(title,'生産管理',value(sheet.cell(r,8).value),
            '\n'.join(f'{sheet.cell(r,c).coordinate}: {value(sheet.cell(r,c).value)}' for c in range(6,9)),
            'レビュー資料の略称欄から登録。', ['略称'], english=value(sheet.cell(r,7).value),provenance=f'{sheet.title} F{r}:H{r}')

# 数式は文字列として保管し、実行しない。保存済み計算値がなければ未保存と明記する。
for start,end,label in [(4,14,'MRP'),(17,23,'能率'),(26,31,'進捗'),(35,44,'不良率')]:
    lines=[]
    for row in examples.iter_rows(min_row=start,max_row=end):
        for cell in row:
            if cell.value is None:
                continue
            if cell.data_type=='f':
                saved=cached[examples.title][cell.coordinate].value
                lines.append(f'{cell.coordinate}: 数式 {cell.value} / 保存済み結果: {value(saved) if saved is not None else "未保存"}')
            else:
                displayed=value(cell.value)
                if isinstance(cell.value,(int,float)) and '%' in cell.number_format:
                    displayed=f'{cell.value*100:g}% (元の数値 {cell.value})'
                lines.append(f'{cell.coordinate}: {displayed}')
    note='数式・入力値は出典どおりに保存。Excelの計算式をDB上で実行する機能は追加していない。'
    if label=='MRP':note+='\nレビュー依頼E17と例計算G9で、安全在庫を控除するかが異なる。'
    if label=='能率':note+='\nG20は段取り・実作業・清掃の合計。G21とG22はB22を使用しており、時間の集計範囲の確認が必要。'
    article(f'{label}の算出例 (レビュー資料)', '品質' if label=='不良率' else '生産管理',
            f'{label}の算出基準レビュー用の入力値・計算式。',
            value(examples['A1'].value)+'\n'+value(examples['A2'].value)+'\n\n'+'\n'.join(lines), note, [label,'計算例','要確認'],
            provenance=f'{examples.title} A{start}:H{end}')

for item in payload:
    notes=item.find('notes')
    notes.text += '\n\n出典: '+source.name+'\n範囲: '+item.findtext('provenance')+'\n取込元SHA-256: '+digest
ET.indent(payload)
ET.ElementTree(payload).write(out/'articles.xml',encoding='utf-8',xml_declaration=True)
print(f'ARTICLES={len(payload)} SOURCE_ROWS=54 UNIQUE_TERMS={len(groups)} FORMULAS=19')
