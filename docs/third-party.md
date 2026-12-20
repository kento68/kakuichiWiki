# 使用ライブラリ

実行に必要な4つのJARのみをWEB-INF/libへ追加した。Servlet APIはTomcatから参照する。

| ファイル | 用途 | 入手元 |
|---|---|---|
| jstl-api-1.2.jar | JSTL API | 同じワークスペースのuserMaster |
| jstl-impl-1.2.jar | JSTL実装 | 同じワークスペースのuserMaster |
| mysql-connector-j-8.2.0.jar | MySQL JDBC | 同じワークスペースのuserMaster |
| jbcrypt-0.4.jar | BCrypt | https://repo.maven.apache.org/maven2/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar |

各JARのライセンス・配布条件は同梱メタデータと提供元のライセンスを参照する。
AntとTomcatの検証用ライブラリはWARへ追加しない。

SHA-256：

    jbcrypt-0.4.jar             E183F6F59404FC1E12073CFEA4ACE7EA103C900463CD21FB609A7C617ECDF624
    jstl-api-1.2.jar            41DBCE651D90E3521CBBF1DE02A511609749D17C095131DA6ED43396E0FA0EB1
    jstl-impl-1.2.jar           0A3FA70180610B5E5001EF9D61F7C873308615BF782124F74EF31F8C790F6AA2
    mysql-connector-j-8.2.0.jar 06F14FBD664D0E382347489E66495CA27AB7E6C2E1D9969A496931736197465F
