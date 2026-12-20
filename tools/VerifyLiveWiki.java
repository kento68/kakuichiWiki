import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import dao.*;
import model.*;

/** 既存環境のWiki導入確認。DB書込みテストは最後に必ずロールバックし、テスト記事を残さない。 */
public final class VerifyLiveWiki {
    private static int checks;
    private static void check(boolean valid,String label){if(!valid)throw new AssertionError(label);System.out.println("PASS "+label);checks++;}
    private static long count(Connection c,String sql)throws SQLException{try(Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){r.next();return r.getLong(1);}}
    private static String token(String html){Matcher m=Pattern.compile("name=\"csrfToken\" value=\"([^\"]+)\"").matcher(html);if(!m.find())throw new IllegalStateException("CSRFトークンがありません。");return m.group(1);}
    private static String encode(String text){return URLEncoder.encode(text,StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception {
        Path root=Path.of(args[0]);
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document doc=f.newDocumentBuilder().parse(root.resolve("config/local/wiki-context.xml").toFile());
        Element resource=(Element)doc.getElementsByTagName("Resource").item(0);
        try(Connection c=DriverManager.getConnection(resource.getAttribute("url"),resource.getAttribute("username"),resource.getAttribute("password"))){
            check(count(c,"SELECT COUNT(*) FROM categories")==11,"専用ユーザーでDB接続・カテゴリ11件");
            check(count(c,"SELECT COUNT(*) FROM users WHERE role='ADMIN' AND active=TRUE")>=1,"初期管理者");
            long before=count(c,"SELECT COUNT(*) FROM words");c.setAutoCommit(false);
            try{
                long adminId=SqlSupport.query(c,"SELECT id FROM users WHERE role='ADMIN' AND active=TRUE ORDER BY id LIMIT 1",r->r.getLong(1)).get(0);
                WordInfo w=new WordInfo();w.setWord("導入確認用ロールバック記事");w.setCategoryId(1);w.setSummary("導入確認");w.setContent("テスト後にロールバック");
                long id=new WordDAO().insertOne(c,w,adminId);w.setId(id);w.setVersion(1);
                new TagDAO().replace(c,id,List.of("導入確認一時タグ"));
                check(SqlSupport.query(c,"SELECT id FROM words WHERE id=? LOCK IN SHARE MODE",r->r.getLong(1),id).size()==1,"MariaDBの共有ロック");
                new HistoryDAO().snapshot(c,id,adminId,"導入確認");w.setContent("更新確認");new WordDAO().updateOne(c,w,adminId);
                check(SqlSupport.query(c,"SELECT version FROM words WHERE id=?",r->r.getLong(1),id).get(0)==2,"記事・タグ・履歴の保存権限");
                SqlSupport.update(c,"DELETE FROM word_tags WHERE word_id=?",id);
            }finally{c.rollback();c.setAutoCommit(true);}
            check(count(c,"SELECT COUNT(*) FROM words")==before,"テスト記事を残さずロールバック");
        }
        String base="http://localhost:8080/kakuichiWiki";
        CookieManager cookies=new CookieManager(null,CookiePolicy.ACCEPT_ALL);
        HttpClient client=HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        for(String path:new String[]{"/","/words","/search?q=MRP","/category","/css/style.css","/js/form-validation.js"}){
            HttpResponse<String> response=client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofString());
            check(response.statusCode()==200,"公開表示 "+path);
        }
        HttpResponse<String> login=client.send(HttpRequest.newBuilder(URI.create(base+"/login")).GET().build(),HttpResponse.BodyHandlers.ofString());
        String password=Files.readAllLines(root.resolve("config/local/initial-admin.txt"),StandardCharsets.UTF_8).stream().filter(l->l.startsWith("パスワード: ")).map(l->l.substring("パスワード: ".length())).findFirst().orElseThrow();
        String body="csrfToken="+encode(token(login.body()))+"&loginId=admin&password="+encode(password);
        HttpResponse<String> authenticated=client.send(HttpRequest.newBuilder(URI.create(base+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        check(authenticated.statusCode()==302,"初期管理者ログイン");
        String csrf="";
        for(String path:new String[]{"/admin","/admin/comments","/admin/users","/admin/user/form","/word/create"}){
            HttpResponse<String> response=client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofString());
            check(response.statusCode()==200,"認証後表示 "+path);csrf=token(response.body());
        }
        HttpResponse<String> notification=client.send(HttpRequest.newBuilder(URI.create(base+"/admin/comment-count")).GET().build(),HttpResponse.BodyHandlers.ofString());
        check(notification.statusCode()==200 && notification.body().matches("\\{\"count\":\\d+\\}"),"通知API");
        HttpResponse<String> forbidden=client.send(HttpRequest.newBuilder(URI.create(base+"/word/create")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("csrfToken=invalid")).build(),HttpResponse.BodyHandlers.ofString());
        check(forbidden.statusCode()==403,"CSRF拒否");
        HttpResponse<String> logout=client.send(HttpRequest.newBuilder(URI.create(base+"/logout")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("csrfToken="+encode(csrf))).build(),HttpResponse.BodyHandlers.ofString());
        check(logout.statusCode()==302,"確認用セッションのログアウト");
        System.out.println("LIVE SUCCESS: "+checks+" checks");
    }
}
