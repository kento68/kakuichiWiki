import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;
import util.PasswordUtil;

/**
 * 既存ローカルDBサーバーへWiki専用DB・最小権限アカウントを初回作成する。
 * 接続情報は既存Tomcatからメモリ上へ読み、画面・コマンド引数へ出力しない。
 * 同名DB・ユーザーがある場合は上書きせず停止する。
 */
public final class ProvisionExistingDatabase {
    private static String secret() {
        byte[] bytes=new byte[24];new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private static long count(Connection c,String sql)throws SQLException {
        try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("既存server.xmlとプロジェクトルートを指定してください。");
        Path root=Path.of(args[1]).toAbsolutePath();Path local=root.resolve("config/local");
        if(!Files.isDirectory(local))throw new IllegalStateException("先にアクセス制限したconfig/localを作成してください。");
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document current=factory.newDocumentBuilder().parse(Path.of(args[0]).toFile());
        NodeList contexts=current.getElementsByTagName("Context");Element source=null;
        for(int i=0;i<contexts.getLength();i++){
            Element context=(Element)contexts.item(i);
            if("/userMaster".equals(context.getAttribute("path")))source=(Element)context.getElementsByTagName("Resource").item(0);
        }
        if(source==null || !source.getAttribute("url").startsWith("jdbc:mysql://localhost:3307/"))
            throw new IllegalStateException("確認済みのローカル3307番接続ではないため停止しました。");
        String databasePassword=secret(),adminPassword=secret();
        try(Connection c=DriverManager.getConnection(source.getAttribute("url"),source.getAttribute("username"),source.getAttribute("password"))){
            if(count(c,"SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='kakuichiWiki'")>0
                || count(c,"SELECT COUNT(*) FROM mysql.user WHERE User='kakuichiWiki_app'")>0)
                throw new IllegalStateException("Wiki用DBまたはアカウントが既にあります。上書きせず停止します。");
            // 中途失敗時でも生成済み資格情報を回収できるよう、先に保護済みフォルダへ保存する。
            Files.writeString(local.resolve("initial-admin.txt"),"Kakuichi Wiki 初期管理者\nURL: http://localhost:8080/kakuichiWiki/login\nログインID: admin\nパスワード: "+adminPassword+"\n初回ログイン後、管理者ページのユーザー管理で変更してください。\n",StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            Document config=factory.newDocumentBuilder().newDocument();
            Element context=config.createElement("Context");config.appendChild(context);
            context.setAttribute("path","/kakuichiWiki");context.setAttribute("docBase",root.resolve("src/main/webapp").toString().replace('\\','/'));
            context.setAttribute("reloadable","true");context.setAttribute("source","org.eclipse.jst.jee.server:kakuichiWiki");
            Element resources=config.createElement("Resources");context.appendChild(resources);
            Element classes=config.createElement("PreResources");resources.appendChild(classes);
            classes.setAttribute("className","org.apache.catalina.webresources.DirResourceSet");
            classes.setAttribute("base",root.resolve("build/classes").toString().replace('\\','/'));
            classes.setAttribute("webAppMount","/WEB-INF/classes");classes.setAttribute("internalPath","/");
            Element cookie=config.createElement("CookieProcessor");cookie.setAttribute("className","org.apache.tomcat.util.http.Rfc6265CookieProcessor");cookie.setAttribute("sameSiteCookies","lax");context.appendChild(cookie);
            Element resource=config.createElement("Resource");context.appendChild(resource);
            resource.setAttribute("name","jdbc/kakuichiWiki");resource.setAttribute("auth","Container");resource.setAttribute("type","javax.sql.DataSource");
            resource.setAttribute("driverClassName","com.mysql.cj.jdbc.Driver");
            resource.setAttribute("url","jdbc:mysql://localhost:3307/kakuichiWiki?useUnicode=true&characterEncoding=UTF-8&connectionTimeZone=Asia/Tokyo");
            resource.setAttribute("username","kakuichiWiki_app");resource.setAttribute("password",databasePassword);
            resource.setAttribute("maxTotal","20");resource.setAttribute("maxIdle","5");resource.setAttribute("maxWaitMillis","10000");resource.setAttribute("initialSize","0");
            resource.setAttribute("validationQuery","SELECT 1");resource.setAttribute("testOnBorrow","true");
            Transformer transformer=TransformerFactory.newInstance().newTransformer();transformer.setOutputProperty(OutputKeys.INDENT,"yes");
            transformer.transform(new DOMSource(config),new StreamResult(local.resolve("wiki-context.xml").toFile()));
            // 変更するテーブルは今回作成するWiki専用DB内だけ。既存業務テーブルは更新しない。
            for(String file:new String[]{"01_schema.sql","02_categories.sql"}){
                String sql=Files.readString(root.resolve("sql").resolve(file),StandardCharsets.UTF_8).replaceAll("(?m)^--.*$","");
                for(String statement:sql.split(";"))if(!statement.isBlank())try(Statement s=c.createStatement()){s.execute(statement);}
            }
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO kakuichiWiki.users(login_id,password,user_name,role,active) VALUES('admin',?,'管理者','ADMIN',TRUE)")){
                ps.setString(1,PasswordUtil.hash(adminPassword));ps.executeUpdate();
            }
            // パスワードは安全なBase64URL文字だけで生成。DDL識別子とユーザー名は固定値。
            try(Statement s=c.createStatement()){
                s.execute("CREATE USER 'kakuichiWiki_app'@'localhost' IDENTIFIED BY '"+databasePassword+"'");
                s.execute("GRANT SELECT,INSERT,UPDATE,DELETE ON kakuichiWiki.* TO 'kakuichiWiki_app'@'localhost'");
            }
        }
        try(Connection app=DriverManager.getConnection("jdbc:mysql://localhost:3307/kakuichiWiki","kakuichiWiki_app",databasePassword)){
            if(count(app,"SELECT COUNT(*) FROM categories")!=11 || count(app,"SELECT COUNT(*) FROM users WHERE role='ADMIN' AND active=TRUE")!=1)
                throw new IllegalStateException("初期データの検証に失敗しました。");
        }
        System.out.println("Wiki専用DB・接続ユーザー・初期管理者を作成し、接続を確認しました。");
        System.out.println("認証情報はconfig/local内のアクセス制限したファイルへ保存しました。");
    }
}
