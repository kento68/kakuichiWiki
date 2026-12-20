import java.nio.file.Path;
import java.sql.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** 既存Tomcatの接続設定でDBを読み取り確認する。認証情報は画面やログへ出力しない。 */
public final class InspectDatabase {
    public static void main(String[] args) throws Exception {
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document doc=factory.newDocumentBuilder().parse(Path.of(args[0]).toFile());
        NodeList contexts=doc.getElementsByTagName("Context");
        Element resource=null;
        for(int i=0;i<contexts.getLength();i++){
            Element context=(Element)contexts.item(i);
            if("/userMaster".equals(context.getAttribute("path")))
                resource=(Element)context.getElementsByTagName("Resource").item(0);
        }
        if(resource==null)throw new IllegalStateException("既存接続設定が見つかりません。");
        try(Connection c=DriverManager.getConnection(resource.getAttribute("url"),resource.getAttribute("username"),resource.getAttribute("password"));Statement s=c.createStatement()){
            try(ResultSet rs=s.executeQuery("SELECT VERSION(),@@port,@@lower_case_table_names")){
                rs.next();System.out.println("DB_VERSION="+rs.getString(1));System.out.println("PORT="+rs.getInt(2));System.out.println("LOWER_CASE_TABLE_NAMES="+rs.getInt(3));
            }
            try(ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='kakuichiWiki'")){rs.next();System.out.println("WIKI_DATABASE_EXISTS="+(rs.getInt(1)>0));}
            try(ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM mysql.user WHERE User='kakuichiWiki_app'")){rs.next();System.out.println("WIKI_APP_USER_EXISTS="+(rs.getInt(1)>0));}
            if(args.length>1 && "check".equals(args[1])){
                // 認証情報の値は出さず、権限テーブルの整合性とWiki初期データだけを確認する。
                for(String table:new String[]{"mysql.db","mysql.global_priv","mysql.tables_priv"}){
                    try(ResultSet rs=s.executeQuery("CHECK TABLE "+table)){
                        while(rs.next())System.out.println(rs.getString(1)+" | "+rs.getString(3)+" | "+rs.getString(4));
                    }
                }
                try(ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='kakuichiWiki'")){rs.next();System.out.println("WIKI_TABLES="+rs.getInt(1));}
                try(ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM kakuichiWiki.users WHERE role='ADMIN'")){rs.next();System.out.println("WIKI_ADMINS="+rs.getInt(1));}
            }
        }
    }
}
