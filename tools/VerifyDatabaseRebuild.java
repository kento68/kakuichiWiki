import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.sql.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** 隔離DBの全表を読み、復元前後の件数・内容・定義・外部キー整合性を比較する。 */
public final class VerifyDatabaseRebuild {
    private static final String EXCLUDE = " NOT IN ('information_schema','performance_schema')";
    private static String quote(String name) { return "`" + name.replace("`", "``") + "`"; }
    private static String hash(byte[] bytes) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    private static String hash(String text) throws Exception { return hash(text.getBytes(StandardCharsets.UTF_8)); }
    // NULLと空文字、列の境界を区別し、行順序に依存しないフィンガープリントを作る。
    private static String rowHash(ResultSet rs) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
            byte[] value = rs.getBytes(i);
            if (value == null) { digest.update((byte)0); continue; }
            digest.update((byte)1);
            digest.update(java.nio.ByteBuffer.allocate(4).putInt(value.length).array());
            digest.update(value);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
    private static String queryHash(Connection c, String sql) throws Exception {
        List<String> rows = new ArrayList<>();
        try (Statement s=c.createStatement(); ResultSet rs=s.executeQuery(sql)) { while (rs.next()) rows.add(rowHash(rs)); }
        Collections.sort(rows);
        return rows.size()+"\t"+hash(String.join("\n",rows));
    }
    public static void main(String[] args) throws Exception {
        int port=Integer.parseInt(args[0]);
        if (port != 13377 && port != 13378) throw new IllegalArgumentException("検証ポートのみ許可します。");
        Path lab=Path.of("config/local/rehearsal-20261007").toAbsolutePath().normalize();
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        Document doc=factory.newDocumentBuilder().parse(Path.of(args[1]).toFile());
        Element resource=null;
        NodeList contexts=doc.getElementsByTagName("Context");
        for(int i=0;i<contexts.getLength();i++) {
            Element context=(Element)contexts.item(i);
            if("/userMaster".equals(context.getAttribute("path")))resource=(Element)context.getElementsByTagName("Resource").item(0);
        }
        if(resource==null)throw new IllegalStateException("管理接続が見つかりません。");
        String role=port==13377?"source":"target";
        Map<String,String> snapshot=new TreeMap<>();
        List<String> checks=new ArrayList<>();
        int failures=0, tables=0, views=0, foreignKeys=0;
        long totalRows=0;
        try(Connection c=DriverManager.getConnection("jdbc:mysql://localhost:"+port+"/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",resource.getAttribute("username"),resource.getAttribute("password"))) {
            // ポートだけでなくサーバー自身が返すデータ領域を照合し、本番への実行を防ぐ。
            try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("SELECT @@datadir,@@port,@@innodb_force_recovery")) {
                rs.next();
                if(!Path.of(rs.getString(1)).toAbsolutePath().normalize().equals(lab.resolve(role+"/data")) || rs.getInt(2)!=port || rs.getInt(3)!=0)throw new IllegalStateException("隔離先または復旧モードが想定と異なります。");
            }
            try(Statement s=c.createStatement()){s.execute("SET SESSION time_zone='+00:00'");}
            c.setReadOnly(true);
            snapshot.put("SCHEMAS",queryHash(c,"SELECT SCHEMA_NAME,DEFAULT_CHARACTER_SET_NAME,DEFAULT_COLLATION_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME"+EXCLUDE));
            List<String[]> objects=new ArrayList<>();
            try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("SELECT TABLE_SCHEMA,TABLE_NAME,TABLE_TYPE FROM information_schema.TABLES WHERE TABLE_SCHEMA"+EXCLUDE+" ORDER BY TABLE_SCHEMA,TABLE_NAME")) {
                while(rs.next())objects.add(new String[]{rs.getString(1),rs.getString(2),rs.getString(3)});
            }
            for(String[] object:objects) {
                String name=object[0]+"."+object[1], qualified=quote(object[0])+"."+quote(object[1]);
                boolean view="VIEW".equals(object[2]);
                if(view)views++;else tables++;
                try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("SHOW CREATE "+(view?"VIEW ":"TABLE ")+qualified)) {
                    rs.next();snapshot.put("DDL:"+name,hash(rs.getString(2)));
                }
                // 全列・全行を読む。業務値や認証情報自体はログへ保存しない。
                String result=queryHash(c,"SELECT * FROM "+qualified);
                long count=Long.parseLong(result.split("\t")[0]);totalRows+=count;
                // 永続統計は再計算されるため、元の値との同一性を復元合否に使用しない。
                boolean statistics=name.equals("mysql.innodb_table_stats")||name.equals("mysql.innodb_index_stats");
                snapshot.put((statistics?"DERIVED:":"ROWS:")+name,result);
                try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("CHECK TABLE "+qualified)) {
                    while(rs.next()) {
                        String type=rs.getString(3),message=rs.getString(4);
                        checks.add(name+"\t"+type+"\t"+message);
                        if("error".equalsIgnoreCase(type)||("status".equalsIgnoreCase(type)&&!"OK".equalsIgnoreCase(message)))failures++;
                    }
                }
            }
            // 外部キー無効化を伴うダンプ復元では、復元後に孤立行を明示的に調べる。
            Map<String,List<String[]>> keys=new TreeMap<>();
            String sql="SELECT TABLE_SCHEMA,TABLE_NAME,CONSTRAINT_NAME,COLUMN_NAME,REFERENCED_TABLE_SCHEMA,REFERENCED_TABLE_NAME,REFERENCED_COLUMN_NAME FROM information_schema.KEY_COLUMN_USAGE WHERE REFERENCED_TABLE_NAME IS NOT NULL ORDER BY TABLE_SCHEMA,TABLE_NAME,CONSTRAINT_NAME,ORDINAL_POSITION";
            try(Statement s=c.createStatement();ResultSet rs=s.executeQuery(sql)) {
                while(rs.next()) {
                    String[] r=new String[7];for(int i=0;i<7;i++)r[i]=rs.getString(i+1);
                    keys.computeIfAbsent(r[0]+"."+r[1]+"."+r[2],k->new ArrayList<>()).add(r);
                }
            }
            for(var entry:keys.entrySet()) {
                List<String[]> columns=entry.getValue();String[] r=columns.get(0);
                List<String> present=new ArrayList<>(),join=new ArrayList<>();
                for(String[] col:columns){present.add("c."+quote(col[3])+" IS NOT NULL");join.add("p."+quote(col[6])+"=c."+quote(col[3]));}
                String fkSql="SELECT COUNT(*) FROM "+quote(r[0])+"."+quote(r[1])+" c WHERE "+String.join(" AND ",present)+" AND NOT EXISTS (SELECT 1 FROM "+quote(r[4])+"."+quote(r[5])+" p WHERE "+String.join(" AND ",join)+")";
                try(Statement s=c.createStatement();ResultSet rs=s.executeQuery(fkSql)) {
                    rs.next();long count=rs.getLong(1);snapshot.put("ORPHANS:"+entry.getKey(),String.valueOf(count));
                    if(count!=0){checks.add(entry.getKey()+"\torphans\t"+count);failures++;}
                }
                foreignKeys++;
            }
            // DDL以外のオブジェクトも、定義・所有者・実行条件を含めて比較する。
            snapshot.put("ROUTINES",queryHash(c,"SELECT ROUTINE_SCHEMA,ROUTINE_NAME,ROUTINE_TYPE,DTD_IDENTIFIER,ROUTINE_DEFINITION,IS_DETERMINISTIC,SQL_DATA_ACCESS,SECURITY_TYPE,SQL_MODE,DEFINER,CHARACTER_SET_CLIENT,COLLATION_CONNECTION,DATABASE_COLLATION FROM information_schema.ROUTINES WHERE ROUTINE_SCHEMA"+EXCLUDE));
            snapshot.put("TRIGGERS",queryHash(c,"SELECT TRIGGER_SCHEMA,TRIGGER_NAME,EVENT_MANIPULATION,EVENT_OBJECT_SCHEMA,EVENT_OBJECT_TABLE,ACTION_ORDER,ACTION_STATEMENT,ACTION_ORIENTATION,ACTION_TIMING,SQL_MODE,DEFINER,CHARACTER_SET_CLIENT,COLLATION_CONNECTION,DATABASE_COLLATION FROM information_schema.TRIGGERS WHERE TRIGGER_SCHEMA"+EXCLUDE));
            snapshot.put("EVENTS",queryHash(c,"SELECT EVENT_SCHEMA,EVENT_NAME,DEFINER,TIME_ZONE,EVENT_DEFINITION,EVENT_TYPE,EXECUTE_AT,INTERVAL_VALUE,INTERVAL_FIELD,SQL_MODE,STARTS,ENDS,STATUS,ON_COMPLETION,EVENT_COMMENT FROM information_schema.EVENTS WHERE EVENT_SCHEMA"+EXCLUDE));
        }
        List<String> lines=new ArrayList<>();snapshot.forEach((key,value)->lines.add(key+"\t"+value));
        Files.write(lab.resolve(role+"-snapshot.tsv"),lines,StandardCharsets.UTF_8);
        Files.write(lab.resolve(role+"-checks.tsv"),checks,StandardCharsets.UTF_8);
        System.out.println(role+" TABLES="+tables+" VIEWS="+views+" ROWS_READ="+totalRows+" FOREIGN_KEYS="+foreignKeys+" CHECK_FAILURES="+failures);
        if(port==13378) {
            Map<String,String> before=new TreeMap<>();
            for(String line:Files.readAllLines(lab.resolve("source-snapshot.tsv"),StandardCharsets.UTF_8)){int sep=line.indexOf('\t');before.put(line.substring(0,sep),line.substring(sep+1));}
            Set<String> all=new TreeSet<>(before.keySet());all.addAll(snapshot.keySet());
            int differences=0,derived=0;
            List<String> comparison=new ArrayList<>();
            for(String key:all)if(!Objects.equals(before.get(key),snapshot.get(key))) {
                comparison.add(key);
                if(key.startsWith("DERIVED:"))derived++;else{differences++;System.out.println("DIFFERENCE "+key);}
            }
            Files.write(lab.resolve("comparison.txt"),comparison,StandardCharsets.UTF_8);
            System.out.println("COMPARISON_DIFFERENCES="+differences+" DERIVED_STATISTICS_DIFFERENCES="+derived);
            if(differences!=0)failures++;
        }
        if(failures!=0)throw new IllegalStateException("要確認項目があります。検証ログを確認してください。");
    }
}
