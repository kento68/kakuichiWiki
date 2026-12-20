import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import dao.*;
import model.WordInfo;
import util.FormInputValidator;

/** セル出典付きのExcel抽出結果を既存Wikiへ追加する。既存記事は上書きしない。 */
public final class ImportMrpWorkbook {
    private static String text(Element e,String name){return e.getElementsByTagName(name).item(0).getTextContent();}
    private static Document read(Path path)throws Exception {
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        return f.newDocumentBuilder().parse(path.toFile());
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=1||!(args[0].equals("preview")||args[0].equals("commit")))throw new IllegalArgumentException("preview または commit を指定してください。");
        Path root=Path.of("").toAbsolutePath(),dir=root.resolve("config/local/mrp-import-20261007");
        Document data=read(dir.resolve("articles.xml"));
        String sourceHash=data.getDocumentElement().getAttribute("sha256");
        Path source=root.resolve(data.getDocumentElement().getAttribute("source")).normalize();
        if(!source.getParent().equals(root))throw new IllegalArgumentException("取込元パスが不正です。");
        String actualHash=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(source)));
        if(!sourceHash.equals(actualHash))throw new IllegalStateException("抽出後にExcelが変更されています。");
        Element resource=(Element)read(root.resolve("config/local/wiki-context.xml")).getElementsByTagName("Resource").item(0);
        List<WordInfo> words=new ArrayList<>();List<List<String>> tags=new ArrayList<>();List<String> categories=new ArrayList<>();
        NodeList articles=data.getElementsByTagName("article");
        Set<String> unique=new HashSet<>();
        for(int i=0;i<articles.getLength();i++){
            Element a=(Element)articles.item(i);WordInfo w=new WordInfo();
            // 画面登録と同じ正規化・必須・不正文字チェックを使い、取込だけ制約を迂回しない。
            w.setWord(FormInputValidator.text(text(a,"word"),"用語名",120,true,false));
            w.setReading(FormInputValidator.text(text(a,"reading"),"読み方",160,false,false));
            w.setEnglishName(FormInputValidator.text(text(a,"englishName"),"英語名",160,false,false));
            w.setSummary(FormInputValidator.text(text(a,"summary"),"概要",1000,true,true));
            w.setContent(FormInputValidator.text(text(a,"content"),"本文",10000,true,true));
            w.setInternalUsage(FormInputValidator.text(text(a,"internalUsage"),"社内での使われ方",10000,false,true));
            w.setNotes(FormInputValidator.text(text(a,"notes"),"注意事項",10000,false,true));
            if(!unique.add(w.getWord()))throw new IllegalStateException("抽出結果内に重複があります。");
            List<String> articleTags=new ArrayList<>();NodeList ts=a.getElementsByTagName("tag");
            for(int j=0;j<ts.getLength();j++)articleTags.add(FormInputValidator.text(ts.item(j).getTextContent(),"タグ",40,true,false));
            words.add(w);tags.add(new ArrayList<>(new LinkedHashSet<>(articleTags)));categories.add(text(a,"category"));
        }
        try(Connection c=DriverManager.getConnection(resource.getAttribute("url"),resource.getAttribute("username"),resource.getAttribute("password"))){
            if(!SqlSupport.query(c,"SELECT DATABASE(),@@port",r->r.getString(1).equalsIgnoreCase("kakuichiwiki")&&r.getInt(2)==3307).get(0))throw new IllegalStateException("接続先が既存Wikiではありません。");
            long admin=SqlSupport.query(c,"SELECT id FROM users WHERE login_id=? AND role='ADMIN' AND active=TRUE",r->r.getLong(1),"admin").stream().findFirst().orElseThrow();
            if(SqlSupport.query(c,"SELECT GET_LOCK(?,10)",r->r.getInt(1),"kakuichiwiki_excel_import").get(0)!=1)throw new IllegalStateException("別の取込が実行中です。");
            try {
                c.setAutoCommit(false);int existing=0;
                for(int i=0;i<words.size();i++){
                    WordInfo w=words.get(i);
                    w.setCategoryId(SqlSupport.query(c,"SELECT id FROM categories WHERE category_name=?",r->r.getLong(1),categories.get(i)).stream().findFirst().orElseThrow());
                    List<Long> ids=SqlSupport.query(c,"SELECT id FROM words WHERE word=?",r->r.getLong(1),w.getWord());
                    if(!ids.isEmpty()){
                        if(ids.size()!=1)throw new IllegalStateException("既存の同名記事が複数あります: "+w.getWord());
                        WordInfo old=new WordDAO().findOne(c,ids.get(0));
                        if(old==null||!old.getContent().equals(w.getContent())||!old.getNotes().equals(w.getNotes())||!old.getSummary().equals(w.getSummary())||old.getCategoryId()!=w.getCategoryId()||!old.getEnglishName().equals(w.getEnglishName()))throw new IllegalStateException("既存記事を上書きせず停止しました: "+w.getWord());
                        w.setId(old.getId());existing++;
                    }
                }
                System.out.println("VALIDATED="+words.size()+" EXISTING_IDENTICAL="+existing+" NEW="+(words.size()-existing));
                if(args[0].equals("preview")){c.rollback();return;}
                if(!Files.isRegularFile(dir.resolve("before-import.sql")))throw new IllegalStateException("取込前バックアップがありません。");
                if(existing!=0&&existing!=words.size())throw new IllegalStateException("部分的な既存取込を検出しました。自動追記せず確認してください。");
                List<String> receipt=new ArrayList<>();
                for(int i=0;i<words.size();i++){
                    WordInfo w=words.get(i);
                    if(w.getId()==0){w.setId(new WordDAO().insertOne(c,w,admin));new TagDAO().replace(c,w.getId(),tags.get(i));}
                    receipt.add(w.getId()+"\t"+w.getWord());
                }
                // 各記事からレビュー全体へ戻れるよう関連を設定し、親側はフォーム上限以内の8件に絞る。
                if(existing==0){
                    long parent=words.get(0).getId();
                    for(int i=1;i<words.size();i++)SqlSupport.update(c,"INSERT INTO word_relations(word_id,related_word_id) VALUES(?,?)",words.get(i).getId(),parent);
                    for(int i=words.size()-8;i<words.size();i++)SqlSupport.update(c,"INSERT INTO word_relations(word_id,related_word_id) VALUES(?,?)",parent,words.get(i).getId());
                }
                for(int i=0;i<words.size();i++){
                    WordInfo actual=new WordDAO().findOne(c,words.get(i).getId());
                    if(!actual.getContent().equals(words.get(i).getContent())||!actual.getNotes().equals(words.get(i).getNotes()))throw new IllegalStateException("保存内容の照合不一致です。");
                    Set<String> savedTags=new HashSet<>();actual.getTags().forEach(t->savedTags.add(t.getTagName()));
                    if(!savedTags.equals(new HashSet<>(tags.get(i))))throw new IllegalStateException("タグの照合不一致です。");
                }
                // 全件成功時のみ確定し、失敗時はタグ・関連を含めて全体をロールバックする。
                Files.write(dir.resolve("pending-receipt.tsv"),receipt,StandardCharsets.UTF_8);
                c.commit();
                Files.move(dir.resolve("pending-receipt.tsv"),dir.resolve("receipt.tsv"),StandardCopyOption.REPLACE_EXISTING);
                System.out.println("COMMITTED="+(words.size()-existing)+" VERIFIED="+words.size()+" INDEX_ID="+words.get(0).getId());
            }catch(Exception e){c.rollback();throw e;}
            finally{c.setAutoCommit(true);SqlSupport.query(c,"SELECT RELEASE_LOCK(?)",r->r.getInt(1),"kakuichiwiki_excel_import");}
        }
    }
}
