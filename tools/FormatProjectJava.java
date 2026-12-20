import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.ToolFactory;
import org.eclipse.jdt.core.dom.*;
import org.eclipse.jdt.core.formatter.CodeFormatter;
import org.eclipse.jface.text.Document;
import org.eclipse.text.edits.TextEdit;

/** Eclipse同梱の構文解析・整形機能で、他プロジェクトと同じ読みやすいJava記述へ整理する。 */
public final class FormatProjectJava {
    record Replacement(int offset, int length, String text) {}

    public static void main(String[] args) throws Exception {
        Path project=Path.of("").toAbsolutePath();
        Path sourceRoot=project.resolve("src/main/java");
        Path backup=project.resolve("build/style-before");
        if(Files.exists(backup))throw new IllegalStateException("変更前バックアップが既にあります。");
        List<String> classpath=new ArrayList<>();
        classpath.add(".");
        try(var jars=Files.list(project.resolve("src/main/webapp/WEB-INF/lib"))){jars.filter(p->p.toString().endsWith(".jar")).forEach(p->classpath.add(p.toString()));}
        Map<String,String> options=new HashMap<>(JavaCore.getOptions());
        JavaCore.setComplianceOptions(JavaCore.VERSION_17,options);
        Properties settings=new Properties();
        try(var input=Files.newInputStream(project.resolve(".settings/org.eclipse.jdt.core.prefs"))){settings.load(input);}
        for(String key:settings.stringPropertyNames())options.put(key,settings.getProperty(key));
        CodeFormatter formatter=ToolFactory.createCodeFormatter(options);
        List<Path> files;
        try(var stream=Files.walk(sourceRoot)){files=stream.filter(p->p.toString().endsWith(".java")).sorted().toList();}
        int renamed=0;
        for(Path path:files){
            String source=Files.readString(path);
            Path saved=backup.resolve(sourceRoot.relativize(path));
            Files.createDirectories(saved.getParent());Files.writeString(saved,source);
            ASTParser parser=ASTParser.newParser(AST.JLS17);
            parser.setSource(source.toCharArray());parser.setKind(ASTParser.K_COMPILATION_UNIT);
            parser.setUnitName(sourceRoot.relativize(path).toString());parser.setCompilerOptions(options);
            parser.setEnvironment(classpath.toArray(String[]::new),new String[]{sourceRoot.toString()},new String[]{"UTF-8"},true);
            parser.setResolveBindings(true);
            CompilationUnit unit=(CompilationUnit)parser.createAST(null);
            List<Replacement> replacements=new ArrayList<>();
            Map<String,Set<String>> wildcardTypes=new HashMap<>();
            for(Object object:unit.imports()){
                ImportDeclaration declaration=(ImportDeclaration)object;
                if(declaration.isOnDemand()&&!declaration.isStatic())wildcardTypes.put(declaration.getName().toString(),new TreeSet<>());
            }
            unit.accept(new ASTVisitor(){
                @Override public boolean visit(SimpleName name){
                    IBinding binding=name.resolveBinding();
                    if(binding instanceof ITypeBinding type){
                        while(type.isArray())type=type.getElementType();
                        type=type.getTypeDeclaration();
                        if(type.getPackage()!=null&&type.getDeclaringClass()==null){
                            Set<String> used=wildcardTypes.get(type.getPackage().getName());
                            if(used!=null)used.add(type.getQualifiedName());
                        }
                    }
                    // Servletのrequest/response引数とその参照だけを変更し、文字列やSQL、コメントは触らない。
                    if(binding instanceof IVariableBinding variable && variable.isParameter()){
                        String type=variable.getType().getQualifiedName();
                        if(name.getIdentifier().equals("r")&&type.equals("javax.servlet.http.HttpServletRequest"))replacements.add(new Replacement(name.getStartPosition(),name.getLength(),"request"));
                        if(name.getIdentifier().equals("s")&&type.equals("javax.servlet.http.HttpServletResponse"))replacements.add(new Replacement(name.getStartPosition(),name.getLength(),"response"));
                    }
                    return true;
                }
            });
            renamed+=replacements.size();
            for(Object object:unit.imports()){
                ImportDeclaration declaration=(ImportDeclaration)object;
                if(declaration.isOnDemand()&&!declaration.isStatic()){
                    StringBuilder imports=new StringBuilder();
                    for(String type:wildcardTypes.get(declaration.getName().toString()))imports.append("import ").append(type).append(";\n");
                    replacements.add(new Replacement(declaration.getStartPosition(),declaration.getLength(),imports.toString().stripTrailing()));
                }
            }
            replacements.sort(Comparator.comparingInt(Replacement::offset).reversed());
            StringBuilder changed=new StringBuilder(source);
            for(Replacement r:replacements)changed.replace(r.offset(),r.offset()+r.length(),r.text());
            Document document=new Document(changed.toString());
            TextEdit edit=formatter.format(CodeFormatter.K_COMPILATION_UNIT|CodeFormatter.F_INCLUDE_COMMENTS,document.get(),0,document.getLength(),0,"\n");
            if(edit==null)throw new IllegalStateException("整形できないJavaファイル: "+path);
            edit.apply(document);
            Files.writeString(path,document.get(),StandardCharsets.UTF_8);
        }
        System.out.println("FORMATTED="+files.size()+" RENAMED_PARAMETER_REFERENCES="+renamed);
    }
}
