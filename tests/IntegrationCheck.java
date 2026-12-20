import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.regex.*;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.Context;
import org.apache.tomcat.util.descriptor.web.ContextResource;
import util.*;

/**
 * 独立した検証用MySQLだけで実行するHTTP統合テスト。
 * 引数は検証用JDBC URL、検証用Webルート、Tomcat作業ディレクトリ。
 * 既存業務DBへ誤接続しないよう、URLと初期状態を検証してからDDLを適用する。
 */
public final class IntegrationCheck {
    private static Connection db;
    private static String base;
    private static int checks;
    private static final String PASSWORD=System.getenv("DB_PASSWORD");
    private static class Browser {
        final CookieManager cookies=new CookieManager(null,CookiePolicy.ACCEPT_ALL);
        final HttpClient client=HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(java.time.Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
        String token;
        HttpResponse<String> get(String path)throws Exception{
            HttpResponse<String> r=client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(java.time.Duration.ofSeconds(30)).GET().build(),HttpResponse.BodyHandlers.ofString());
            Matcher m=Pattern.compile("name=\"csrfToken\" value=\"([^\"]+)\"").matcher(r.body());if(m.find())token=m.group(1);return r;
        }
        HttpResponse<String> post(String path,Map<String,String> values)throws Exception{
            Map<String,String> data=new LinkedHashMap<>(values);if(!data.containsKey("csrfToken"))data.put("csrfToken",token==null?"":token);
            String body=String.join("&",data.entrySet().stream().map(e->enc(e.getKey())+"="+enc(e.getValue())).toList());
            return client.send(HttpRequest.newBuilder(URI.create(base+path)).timeout(java.time.Duration.ofSeconds(30)).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
        }
        void login(String id)throws Exception{
            expect(get("/login").statusCode()==200,"ログイン画面");
            expect(post("/login",Map.of("loginId",id,"password",PASSWORD)).statusCode()==302,"認証 "+id);
            expect(get("/").statusCode()==200,"ログイン後トップ "+id);
        }
    }
    private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    private static void expect(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    private static long number(String sql)throws SQLException{
        try(Statement st=db.createStatement();ResultSet rs=st.executeQuery(sql)){rs.next();return rs.getLong(1);}
    }
    private static String string(String sql)throws SQLException{
        try(Statement st=db.createStatement();ResultSet rs=st.executeQuery(sql)){rs.next();return rs.getString(1);}
    }
    private static void execute(String sql)throws SQLException{try(Statement st=db.createStatement()){st.execute(sql);}}
    private static Map<String,String> word(String title){Map<String,String> m=new LinkedHashMap<>();
        m.put("word",title);m.put("reading","せいさん");m.put("englishName","Production");m.put("categoryId","1");
        m.put("summary"," 生産計画の概要 ");m.put("content","本文の一行目\n二行目");m.put("internalUsage","社内手順");m.put("notes","注意");
        m.put("tags"," 在庫 , 計画 ");m.put("relations","");m.put("editComment","説明を追記");return m;
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=3 || !args[0].equals("jdbc:mysql://127.0.0.1:13376/?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=UTF-8"))
            throw new IllegalArgumentException("検証専用URL以外では実行できません。");
        // 基本入力とBCryptの検証。全角変換・改行保持・不正文字・秘密文字列を確認する。
        expect(FormValueNormalizer.normalize("　ＡＢＣ１２３　").equals("ABC123"),"全角英数字・前後空白");
        expect(FormValueNormalizer.normalize("田中　 太郎").equals("田中 太郎"),"日本語名の空白統一");
        expect(FormValueNormalizer.normalize("田中\u00a0\u2003太郎").equals("田中 太郎"),"Unicode空白も半角に統一");
        expect(FormValueNormalizer.reading("がっこう カクイチ").equals("ｶﾞｯｺｳ ｶｸｲﾁ"),"読み方の半角カタカナ");
        expect(FormInputValidator.text(" 一行目\r\n 二行目 ","本文",100,true,true).equals("一行目\n二行目"),"本文改行保持");
        try{FormInputValidator.text("<script>","本文",100,true,true);throw new AssertionError("不正文字が通過");}catch(IllegalArgumentException expected){checks++;}
        String hash=PasswordUtil.hash(PASSWORD);expect(!hash.equals(PASSWORD)&&PasswordUtil.verify(PASSWORD,hash)&&!PasswordUtil.verify("wrong",hash),"BCrypt照合");
        Tomcat tomcat=new Tomcat();
        try(Connection c=DriverManager.getConnection(args[0],"root","")){
            db=c;
            expect(number("SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name='kakuichiWiki'")==0,"検証DBが未作成");
            for(String filename:List.of("sql/01_schema.sql","sql/02_categories.sql")){
                String script=Files.readString(Path.of(filename),StandardCharsets.UTF_8).replaceAll("(?m)^--.*$","");
                for(String statement:script.split(";"))if(!statement.isBlank())execute(statement);
            }
            expect(number("SELECT COUNT(*) FROM categories")==11,"DDLと初期カテゴリ");
            try(PreparedStatement ps=c.prepareStatement("INSERT INTO users(login_id,password,user_name,role) VALUES(?,?,?,?)")){
                for(String role:List.of("ADMIN","USER")){ps.setString(1,role.toLowerCase());ps.setString(2,hash);ps.setString(3,role.equals("ADMIN")?"管理者":"作業者");ps.setString(4,role);ps.executeUpdate();}
            }
            tomcat.setBaseDir(args[2]);tomcat.setPort(0);tomcat.getConnector().setProperty("address","127.0.0.1");tomcat.enableNaming();
            Context context=tomcat.addWebapp("/kakuichiWiki",Path.of(args[1]).toAbsolutePath().toString());
            ContextResource resource=new ContextResource();resource.setName("jdbc/kakuichiWiki");resource.setAuth("Container");resource.setType("javax.sql.DataSource");
            resource.setProperty("driverClassName","com.mysql.cj.jdbc.Driver");
            resource.setProperty("url","jdbc:mysql://127.0.0.1:13376/kakuichiWiki?allowPublicKeyRetrieval=true&useSSL=false&characterEncoding=UTF-8");
            resource.setProperty("username","root");resource.setProperty("password","");resource.setProperty("maxTotal","8");
            context.getNamingResources().addResource(resource);
            tomcat.start();base="http://127.0.0.1:"+tomcat.getConnector().getLocalPort()+"/kakuichiWiki";
            expect(context.getState().isAvailable(),"Tomcatコンテキスト起動");
            Browser guest=new Browser(),admin=new Browser(),user=new Browser();
            expect(guest.get("/").statusCode()==200,"匿名トップ");
            expect(guest.get("/css/style.css").statusCode()==200,"CSS配信");
            expect(guest.get("/js/form-validation.js").statusCode()==200,"JavaScript配信");
            expect(guest.get("/word/create").statusCode()==302,"匿名登録拒否");
            expect(guest.get("/admin").statusCode()==302,"匿名管理画面拒否");
            expect(guest.get("/admin/comment-count").statusCode()==302,"匿名通知API拒否");
            expect(guest.get("/WEB-INF/view/wordform.jsp").statusCode()==404,"JSP直接アクセス拒否");
            admin.login("admin");user.login("user");
            expect(user.get("/admin").statusCode()==403,"USER管理画面拒否");
            expect(user.post("/admin/comment/check",Map.of("id","1")).statusCode()==403,"USER管理更新拒否");
            expect(admin.post("/word/create",Map.of("csrfToken","bad")).statusCode()==403,"CSRF拒否");
            expect(user.get("/word/create").statusCode()==200,"登録フォーム");
            expect(user.post("/word/create",word("　ＡＢＣ１２３　")).statusCode()==302,"用語登録");
            long word1=number("SELECT id FROM words WHERE word='ABC123'");
            expect(string("SELECT reading FROM words WHERE id="+word1).equals("ｾｲｻﾝ"),"登録時読み方正規化");
            expect(number("SELECT COUNT(*) FROM word_tags WHERE word_id="+word1)==2,"複数タグ登録");
            expect(guest.get("/search?q="+enc("ＡＢＣ１２３")).body().contains("ABC123"),"全角検索");
            expect(guest.get("/search?q="+enc("在庫 生産")).body().contains("ABC123"),"タグ・本文AND検索");
            expect(guest.get("/search?q="+enc("せいさん")).body().contains("ABC123"),"読み方検索");
            expect(!guest.get("/search?q=%25").body().contains("<h3><a"),"LIKEワイルドカードの文字扱い");
            Map<String,String> related=word("関連先");
            expect(user.post("/word/create",related).statusCode()==302,"関連先登録");
            long word2=number("SELECT MAX(id) FROM words");
            expect(user.get("/word/edit?id="+word1).statusCode()==200,"編集フォーム");
            Map<String,String> edit=word("更新済み");edit.put("id",""+word1);edit.put("version","1");edit.put("relations",""+word2);edit.put("tags","新タグ");
            expect(user.post("/word/edit",edit).statusCode()==302,"記事編集");
            expect(number("SELECT COUNT(*) FROM word_history WHERE word_id="+word1)==1,"変更前履歴");
            expect(number("SELECT COUNT(*) FROM word_history_tags")==2,"変更前タグ履歴");
            expect(number("SELECT version FROM words WHERE id="+word1)==2,"版番号更新");
            expect(guest.get("/history?wordId="+word1).body().contains("ABC123"),"匿名履歴閲覧");
            expect(guest.get("/word?id="+word1).body().contains("関連先"),"関連用語リンク");
            expect(user.post("/word/edit",edit).statusCode()==400,"同時編集の競合拒否");
            expect(number("SELECT COUNT(*) FROM word_history")==1,"競合時履歴を追加しない");
            edit.put("version","2");edit.put("relations","999999");edit.put("word","失敗内容");edit.put("tags","ロールバック");
            expect(user.post("/word/edit",edit).statusCode()==400,"存在しない関連先を拒否");
            expect(string("SELECT word FROM words WHERE id="+word1).equals("更新済み")&&number("SELECT COUNT(*) FROM word_history")==1,"記事・履歴の一括ロールバック");
            edit.put("word","第3版");edit.put("relations","");edit.put("tags","新タグ");
            expect(user.post("/word/edit",edit).statusCode()==302,"関連解除を保存");
            expect(number("SELECT COUNT(*) FROM word_history_relations")==1,"変更前関連用語履歴");
            Map<String,String> invalid=word("<script>");invalid.put("notes","保持する入力");
            HttpResponse<String> failed=user.post("/word/create",invalid);
            expect(failed.statusCode()==400&&failed.body().contains("&lt;script&gt;")&&failed.body().contains("保持する入力"),"不正文字拒否とエスケープした入力保持");
            Map<String,String> invalidId=word("入力を保持");invalidId.put("categoryId","abc");
            expect(user.post("/word/create",invalidId).statusCode()==400,"カテゴリID改ざん時もフォームを表示");
            invalidId.put("id","abc");invalidId.put("version","1");
            expect(user.post("/word/edit",invalidId).statusCode()==400,"用語ID改ざん時もフォームを表示");
            expect(guest.get("/word?id="+word1).body().contains("コメントを書く")==false,"匿名コメント欄非表示");
            expect(user.post("/comment",Map.of("wordId",""+word1,"comment","　コメント投稿　")).statusCode()==302,"コメント投稿");
            long comment=number("SELECT MAX(id) FROM comments");
            expect(admin.get("/admin/comment-count").body().equals("{\"count\":1}"),"未確認通知1件");
            expect(admin.get("/").body().contains("未確認 1"),"ヘッダー通知");
            expect(admin.get("/admin").body().contains("コメント投稿"),"管理ダッシュボード");
            expect(admin.post("/admin/comment/check",Map.of("id",""+comment)).statusCode()==302,"確認済み処理");
            expect(number("SELECT COUNT(*) FROM comments WHERE admin_checked=TRUE AND checked_at IS NOT NULL AND checked_by=1")==1,"確認管理者・日時");
            String checkedAt=string("SELECT checked_at FROM comments WHERE id="+comment);
            admin.post("/admin/comment/check",Map.of("id",""+comment));
            expect(string("SELECT checked_at FROM comments WHERE id="+comment).equals(checkedAt),"再確認で日時を上書きしない");
            expect(admin.get("/admin/comment-count").body().equals("{\"count\":0}"),"未確認件数から除外");
            expect(admin.post("/admin/comment/delete",Map.of("id",""+comment)).statusCode()==302&&number("SELECT COUNT(*) FROM comments")==0,"コメント削除");
            expect(admin.get("/admin/users").statusCode()==200,"ユーザー一覧");
            expect(admin.get("/admin/user/form?id=1").statusCode()==200,"ユーザー編集フォーム");
            Map<String,String> adminEdit=Map.of("id","1","loginId","admin","userName","管理者","department","","role","USER","active","true","password","");
            expect(admin.post("/admin/user/form",adminEdit).statusCode()==400,"最後の管理者保護");
            Map<String,String> newUser=Map.of("loginId","third","userName"," 田中　太郎 ","department"," 技術 ","role","USER","active","true","password",PASSWORD);
            expect(admin.post("/admin/user/form",newUser).statusCode()==302,"ユーザー新規登録");
            expect(string("SELECT user_name FROM users WHERE login_id='third'").equals("田中 太郎"),"名前正規化");
            expect(admin.post("/admin/user/form",newUser).statusCode()==500,"ログインID重複拒否");
            execute("UPDATE users SET active=FALSE WHERE login_id='user'");
            expect(user.get("/word/create").statusCode()==302,"無効化を既存セッションに反映");
            expect(guest.get("/word?id=999999").statusCode()==404,"存在しない用語");
            expect(guest.get("/word?id=abc").statusCode()==400,"不正ID");
            expect(guest.get("/category?id=1").statusCode()==200,"カテゴリ表示");
            long tag=number("SELECT MIN(id) FROM tags");
            expect(guest.get("/tag?id="+tag).statusCode()==200,"タグ表示");
            expect(admin.get("/admin/comment/delete?id=1").statusCode()==405,"GETによる削除拒否");
            expect(admin.post("/admin/word/delete",Map.of("id",""+word1,"version","1")).statusCode()==409,"古い版の削除拒否");
            expect(admin.post("/admin/word/delete",Map.of("id",""+word1,"version","3")).statusCode()==302,"用語論理削除");
            expect(guest.get("/word?id="+word1).statusCode()==404,"削除済み非公開");
            expect(number("SELECT COUNT(*) FROM word_history WHERE word_id="+word1)==2,"削除後も履歴保持");
            expect(admin.post("/logout",Map.of()).statusCode()==302,"ログアウト");
            expect(admin.get("/admin").statusCode()==302,"ログアウト後の権限破棄");
            System.out.println("SUCCESS: "+checks+" checks");
        }finally{try{tomcat.stop();tomcat.destroy();}catch(Exception ignored){}}
    }
}
