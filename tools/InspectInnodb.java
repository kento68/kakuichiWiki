import java.nio.file.Path;
import java.sql.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** InnoDBの設定・管理情報のみを読み取り調査する。認証情報や業務データは出力しない。 */
public final class InspectInnodb {
    public static void main(String[] args) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(Path.of(args[0]).toFile());
        Element resource = null;
        NodeList contexts = doc.getElementsByTagName("Context");
        for (int i = 0; i < contexts.getLength(); i++) {
            Element context = (Element) contexts.item(i);
            if ("/userMaster".equals(context.getAttribute("path"))) {
                resource = (Element) context.getElementsByTagName("Resource").item(0);
            }
        }
        if (resource == null) throw new IllegalStateException("既存接続設定が見つかりません。");
        try (Connection c = DriverManager.getConnection(resource.getAttribute("url"), resource.getAttribute("username"), resource.getAttribute("password")); Statement s = c.createStatement()) {
            // 調査中の誤更新を防ぐため、セッションを読取専用にする。
            c.setReadOnly(true);
            String[] queries = {
                "SELECT VERSION(), @@port, @@innodb_force_recovery, @@innodb_page_size, @@innodb_file_per_table",
                "SHOW GLOBAL STATUS WHERE Variable_name IN ('Innodb_lsn_current','Innodb_lsn_flushed','Innodb_lsn_last_checkpoint','Uptime')",
                "SELECT TABLE_SCHEMA,ENGINE,COUNT(*) AS TABLES_COUNT FROM information_schema.TABLES WHERE TABLE_SCHEMA NOT IN ('information_schema','performance_schema') GROUP BY TABLE_SCHEMA,ENGINE ORDER BY TABLE_SCHEMA,ENGINE",
                "SELECT t.NAME,i.NAME,i.INDEX_ID,i.SPACE,i.PAGE_NO FROM information_schema.INNODB_SYS_INDEXES i JOIN information_schema.INNODB_SYS_TABLES t ON t.TABLE_ID=i.TABLE_ID WHERE i.SPACE=0 ORDER BY i.PAGE_NO"
            };
            for (String query : queries) {
                System.out.println("QUERY: " + query);
                try (ResultSet rs = s.executeQuery(query)) {
                    while (rs.next()) {
                        for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
                            if (i > 1) System.out.print(" | ");
                            System.out.print(rs.getString(i));
                        }
                        System.out.println();
                    }
                }
            }
            // トランザクション内のSQLなどは出さず、LSNと保留I/Oのみを抽出する。
            try (ResultSet rs = s.executeQuery("SHOW ENGINE INNODB STATUS")) {
                if (rs.next()) for (String line : rs.getString(3).split("\\R")) {
                    if (line.matches("(?i).*(log sequence number|log flushed up to|last checkpoint at|pending normal aio|pending flushes).*")) System.out.println(line);
                }
            }
        }
    }
}
