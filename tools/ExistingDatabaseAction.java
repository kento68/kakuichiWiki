import java.nio.file.Path;
import java.sql.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** 既存DBに対する承認済み停止・復旧後確認。資格情報を引数やログに出さない。 */
public final class ExistingDatabaseAction {
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("server.xmlと操作名を指定してください。");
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
            s.setQueryTimeout(30);
            if("approved-shutdown".equals(args[1])){
                s.execute("SHUTDOWN");System.out.println("既存MariaDBへ正常停止を要求しました。");
            }else if("verify-and-grant".equals(args[1]) || "repair-copied-index-and-grant".equals(args[1])){
                // オフラインで復旧したAriaテーブルの識別情報を、再起動後のサーバーへ合わせる。
                if("repair-copied-index-and-grant".equals(args[1])){
                    boolean repaired=false;
                    try(ResultSet rs=s.executeQuery("REPAIR NO_WRITE_TO_BINLOG TABLE mysql.db QUICK")){
                        while(rs.next()){
                            System.out.println(rs.getString(1)+" | "+rs.getString(3)+" | "+rs.getString(4));
                            if("status".equalsIgnoreCase(rs.getString(3)) && "OK".equals(rs.getString(4)))repaired=true;
                            if("error".equalsIgnoreCase(rs.getString(3)))throw new IllegalStateException("識別情報の修復に失敗しました。");
                        }
                    }
                    if(!repaired)throw new IllegalStateException("修復成功を確認できませんでした。");
                }
                boolean ok=false;
                try(ResultSet rs=s.executeQuery("CHECK TABLE mysql.db")){
                    while(rs.next()){
                        System.out.println(rs.getString(1)+" | "+rs.getString(3)+" | "+rs.getString(4));
                        if("status".equalsIgnoreCase(rs.getString(3)) && "OK".equals(rs.getString(4)))ok=true;
                        if("error".equalsIgnoreCase(rs.getString(3)))throw new IllegalStateException("権限テーブルの検査に失敗しました。");
                    }
                }
                if(!ok)throw new IllegalStateException("正常状態を確認できませんでした。");
                try(ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM mysql.db")){rs.next();int count=rs.getInt(1);System.out.println("復旧した権限行数="+count);if(count!=3)throw new IllegalStateException("復旧行数が想定と一致しません。");}
                s.execute("GRANT SELECT,INSERT,UPDATE,DELETE ON kakuichiWiki.* TO 'kakuichiWiki_app'@'localhost'");
                System.out.println("Wiki専用DBの権限を付与しました。");
            }else throw new IllegalArgumentException("許可されていない操作です。");
        }
    }
}
