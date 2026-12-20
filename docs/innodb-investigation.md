# InnoDB不整合の調査結果

調査日：2026-10-07。対象：既存XAMPP MariaDB 10.4.28（3307）。

追記：その後のユーザー指示により、隔離環境で全DB再構築・再起動検証を実施し合格した。詳細は[全DB復元・再構築の検証結果](database-rebuild-rehearsal.md)を参照。以下は再構築検証前の読取調査記録。

## 結論

DBとWikiは稼働しているが、InnoDBシステム表領域と更新ログのLSN不整合は未解決。
既存ログで少なくとも2026-09-20から同種のエラーを確認した。今回のWiki追加やmysql.db修復より前から存在する。
今回実施したのは稼働DBの管理情報の読取り、ログ調査、停止時バックアップの読取り検査。停止・設定変更・修復・データ更新は実施していない。

## 確認結果

| 対象 | 結果 |
| --- | --- |
| 稼働DB | MariaDB 10.4.28、3307、innodb_force_recovery=0 |
| InnoDBページサイズ | 16,384バイト |
| テーブル単位の表領域設定 | innodb_file_per_table=1 |
| 調査時のLSN | 19,124,991。ディスク反映済みLSNも同値 |
| 最終チェックポイント | 19,124,982 |
| 保留I/O | 調査時、読取り・書込み・fsyncとも0 |
| InnoDBテーブル | 管理情報では計60テーブル（Wiki10を含む） |
| Wikiトップ | HTTP 200 |
| 最新ログ | 9:23:42の起動時エラー以後、再確認時まで追記なし |

「ログの追記なし」は「修復済み」を意味しない。再起動による再現試験は行っていない。

## 過去ログの証拠

- 2026-09-20 22:16:18：redoログLSN 300,288に対し、システム表領域ヘッダLSN 65,228,832。複数ページで「LSNが未来」のエラー。
- 2026-10-06 19:48:54：space=0/page=435のLSN 27,820,721に対し、システムLSN 18,999,497。
- 2026-10-07 09:23:42：同じページのLSN 27,820,721に対し、システムLSN 19,092,333。

システム表領域とredoログの履歴が一致していないことを示す。過去のファイル差替え・不揃いな復元などは候補だが、原因となった操作履歴がなく断定できない。

## 停止時バックアップの検査

対象：`config/local/mariadb-full-backup-20261007-092339/data`。
MariaDB付属のinnochecksumを、書込みオプションを付けずに実行。

- ibdata1と60個のibd、計61ファイル：すべて終了コード0。
- ibdata1のpage=435：space=0、ページ種別17855（B-tree index）、LSN 27,820,721、index ID=2。
- 上記ヘッダの解釈はMariaDB 10.4.28ソースのfil0fil.h、page0page.hに基づく。
- 当該ページが現在どの内部索引から参照されているか、割当て状態、業務データへの具体的影響は未確定。

チェックサム検査はページのチェックサムを検証する。更新ログとの時系列整合性、全行の論理整合性、外部キー、欠落データ、バックアップの復元可能性を保証しない。
全件SELECT・全件CHECK TABLE・論理ダンプ・別インスタンスへの復元検証は未実施。

## 影響と次の対応

問題のspace=0は共有システム表領域であり、Wikiだけの問題とは限定できない。
現在の動作確認成功と既存DB全体の健全性は別に扱う。

次の段階では、保管済みバックアップの複製を隔離環境で起動し、全DBの論理エクスポートと新しいデータ領域への復元を試験する。
テーブル定義・件数・索引・外部キー・権限と各業務アプリの動作を確認してから、本番停止を伴う移行計画を確定する。
本番移行時には試験後の更新分を含む最新バックアップが必要。

ibdata1やredoログだけを削除・交換して済ませない。innodb_force_recoveryは破損を修復する設定ではなく、通常起動できない場合にデータを救出するための設定である。

## 参照

- [MariaDB：InnoDB Recovery Modes](https://mariadb.com/docs/server/server-usage/storage-engines/innodb/innodb-troubleshooting/innodb-recovery-modes)
- [MariaDB：InnoDB System Tablespaces](https://mariadb.com/docs/server/server-usage/storage-engines/innodb/innodb-tablespaces/innodb-system-tablespaces)
- [MariaDB 10.4.28：fil0fil.h](https://raw.githubusercontent.com/MariaDB/server/mariadb-10.4.28/storage/innobase/include/fil0fil.h)
- [MariaDB 10.4.28：page0page.h](https://raw.githubusercontent.com/MariaDB/server/mariadb-10.4.28/storage/innobase/include/page0page.h)

再調査用の読取専用ツール：`tools/InspectInnodb.java`。認証情報は既存Tomcat設定から読み、出力しない。
