import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import dao.HistoryDAO;
import dao.SqlSupport;
import dao.WordDAO;
import model.WordInfo;
import util.FormInputValidator;

/** 文章整理前の全記事を退避し、版数を照合して履歴付きで一括更新する作業用ツール。 */
public class RewriteWikiArticles {
    private static Document read(Path path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(path.toFile());
    }
    private static String text(Element e, String key) {
        return e.getElementsByTagName(key).item(0).getTextContent();
    }
    public static void main(String[] args) throws Exception {
        if(args.length != 1 || !java.util.Set.of("export", "preview", "commit").contains(args[0]))
            throw new IllegalArgumentException("export / preview / commit を指定してください。");
        Path dir = Path.of("config/local/article-rewrite-20261007");
        Files.createDirectories(dir);
        Element resource = (Element)read(Path.of("config/local/wiki-context.xml")).getElementsByTagName("Resource").item(0);
        try(Connection c = DriverManager.getConnection(resource.getAttribute("url"), resource.getAttribute("username"), resource.getAttribute("password"))) {
            if(!SqlSupport.query(c,"SELECT DATABASE(),@@port",r -> r.getString(1).equalsIgnoreCase("kakuichiwiki") && r.getInt(2)==3307).get(0))
                throw new IllegalStateException("対象Wiki以外には接続しません。");
            if(args[0].equals("export")) {
                Path backup = dir.resolve("before.xml");
                if(Files.exists(backup)) throw new IllegalStateException("元記事のバックアップは上書きしません。");
                Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
                Element root = doc.createElement("articles"); doc.appendChild(root);
                // 内容・カテゴリ・更新者等を退避。秘密情報を含むユーザーテーブルは出力しない。
                SqlSupport.query(c,"SELECT * FROM words WHERE deleted_at IS NULL ORDER BY id",rs -> {
                    Element a = doc.createElement("article"); root.appendChild(a);
                    for(int i=1;i<=rs.getMetaData().getColumnCount();i++) {
                        Element field = doc.createElement(rs.getMetaData().getColumnName(i));
                        String value=rs.getString(i); field.setTextContent(value==null?"":value); a.appendChild(field);
                    }
                    return 0;
                });
                var transformer = TransformerFactory.newInstance().newTransformer();
                transformer.setOutputProperty("encoding","UTF-8");
                transformer.transform(new DOMSource(doc),new StreamResult(backup.toFile()));
                System.out.println("EXPORTED="+root.getChildNodes().getLength()); return;
            }
            if(!Files.isRegularFile(dir.resolve("before.xml"))) throw new IllegalStateException("退避ファイルが必要です。");
            Document edits=read(dir.resolve("revised.xml"));
            NodeList articles=edits.getElementsByTagName("article");
            c.setAutoCommit(false);
            try {
                long editor=SqlSupport.query(c,"SELECT id FROM users WHERE login_id=? AND role='ADMIN' AND active=TRUE",r->r.getLong(1),"admin").stream().findFirst().orElseThrow();
                java.util.Set<Long> ids=new java.util.HashSet<>();
                for(int i=0;i<articles.getLength();i++) {
                    Element a=(Element)articles.item(i);
                    long id=FormInputValidator.id(text(a,"id"),"記事ID");
                    long version=FormInputValidator.id(text(a,"version"),"版数");
                    if(!ids.add(id)) throw new IllegalStateException("記事IDが重複しています。");
                    // 更新対象行を固定し、同時編集があれば全件を戻して上書きを防止する。
                    var versions=SqlSupport.query(c,"SELECT version FROM words WHERE id=? AND deleted_at IS NULL FOR UPDATE",r->r.getLong(1),id);
                    if(versions.size()!=1 || versions.get(0)!=version) throw new IllegalStateException("編集中に更新された記事: "+id);
                    WordInfo w=new WordDAO().findOne(c,id);
                    if(!w.getWord().equals(text(a,"word"))) throw new IllegalStateException("用語名不一致: "+id);
                    // form入力と同じ正規化・不正文字・必須チェックをDB更新の直前に適用する。
                    w.setSummary(FormInputValidator.text(text(a,"summary"),"概要",1000,true,true));
                    w.setContent(FormInputValidator.text(text(a,"content"),"本文",10000,true,true));
                    w.setInternalUsage(FormInputValidator.text(text(a,"internal_usage"),"社内での使われ方",10000,false,true));
                    w.setNotes(FormInputValidator.text(text(a,"notes"),"注意事項",10000,false,true));
                    if(args[0].equals("commit")) {
                        new HistoryDAO().snapshot(c,id,editor,"説明文を読みやすく整理。元資料の未確定事項と出典を保持。");
                        new WordDAO().updateOne(c,w,editor);
                        WordInfo saved=new WordDAO().findOne(c,id);
                        if(!saved.getContent().equals(w.getContent()) || !saved.getSummary().equals(w.getSummary()))
                            throw new IllegalStateException("更新後の内容が一致しません。");
                    }
                }
                if(args[0].equals("commit")) c.commit(); else c.rollback();
                System.out.println(args[0].toUpperCase()+"="+articles.getLength());
            } catch(Exception e) { c.rollback(); throw e; }
        }
    }
}
