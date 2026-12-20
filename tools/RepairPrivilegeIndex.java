import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/**
 * 利用者が承認したmysql.dbの索引修復専用ツール。
 * 書込みロック下で元ファイルを退避し、データファイルを変更しないQUICK修復だけを実施する。
 * QUICKが失敗した場合は停止し、広範な修復・DB初期化へ自動的に切り替えない。
 */
public final class RepairPrivilegeIndex {
    private static String hash(Path file)throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
    }
    private static boolean tableOperation(Statement statement,String sql)throws SQLException {
        boolean ok=false;
        try(ResultSet rs=statement.executeQuery(sql)){
            while(rs.next()){
                String type=rs.getString(3),message=rs.getString(4);
                System.out.println(rs.getString(1)+" | "+type+" | "+message);
                if("status".equals(type) && "OK".equals(message))ok=true;
                if("error".equals(type))return false;
            }
        }
        return ok;
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=3 || !"--approved-mysql-db-index-repair".equals(args[2]))
            throw new IllegalArgumentException("共有テーブル修復の明示承認が必要です。");
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document doc=f.newDocumentBuilder().parse(Path.of(args[0]).toFile());
        Element resource=null;NodeList contexts=doc.getElementsByTagName("Context");
        for(int i=0;i<contexts.getLength();i++){
            Element context=(Element)contexts.item(i);
            if("/userMaster".equals(context.getAttribute("path")))resource=(Element)context.getElementsByTagName("Resource").item(0);
        }
        if(resource==null || !resource.getAttribute("url").startsWith("jdbc:mysql://localhost:3307/"))throw new IllegalStateException("接続先不一致");
        try(Connection c=DriverManager.getConnection(resource.getAttribute("url"),resource.getAttribute("username"),resource.getAttribute("password"));Statement s=c.createStatement()){
            s.setQueryTimeout(30);s.execute("SET SESSION lock_wait_timeout=10");
            Path datadir;
            try(ResultSet rs=s.executeQuery("SELECT @@datadir")){rs.next();datadir=Path.of(rs.getString(1)).toAbsolutePath().normalize();}
            Path expected=Path.of(".").toAbsolutePath().normalize();
            if(!datadir.equals(expected))throw new IllegalStateException("確認済みのデータディレクトリと一致しません。");
            Path backup=Path.of(args[1]).resolve("mysql-db-backup-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")));
            Files.createDirectory(backup);
            String before;
            // サーバーを停止せず、短時間だけ全DBの書込みを待機させてファイルを整合した状態で退避する。
            s.execute("FLUSH TABLES WITH READ LOCK");
            try{
                StringBuilder manifest=new StringBuilder();
                for(String name:new String[]{"db.frm","db.MAI","db.MAD"}){
                    Path source=datadir.resolve("mysql").resolve(name);
                    Files.copy(source,backup.resolve(name));
                    manifest.append(name).append(" ").append(hash(backup.resolve(name))).append("\n");
                }
                Files.writeString(backup.resolve("sha256.txt"),manifest);
                before=hash(backup.resolve("db.MAD"));
            }finally{s.execute("UNLOCK TABLES");}
            System.out.println("修復前バックアップ: "+backup);
            if(!tableOperation(s,"REPAIR NO_WRITE_TO_BINLOG TABLE mysql.db QUICK"))
                throw new IllegalStateException("索引のみの修復に失敗しました。追加修復は実施していません。");
            if(!before.equals(hash(datadir.resolve("mysql/db.MAD"))))
                throw new IllegalStateException("データファイルの内容に変化があるため、権限付与は停止しました。");
            if(!tableOperation(s,"CHECK TABLE mysql.db"))throw new IllegalStateException("修復後の整合性確認に失敗しました。");
            s.execute("GRANT SELECT,INSERT,UPDATE,DELETE ON kakuichiWiki.* TO 'kakuichiWiki_app'@'localhost'");
            System.out.println("データファイル不変を確認し、Wiki専用権限を付与しました。");
        }
    }
}
