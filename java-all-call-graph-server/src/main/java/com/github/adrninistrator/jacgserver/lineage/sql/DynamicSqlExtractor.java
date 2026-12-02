package com.github.adrninistrator.jacgserver.lineage.sql;
import java.io.*;
import java.util.*;
import javax.xml.parsers.*;
import org.w3c.dom.*;
import org.xml.sax.InputSource;
/** Bounded static alternatives, not an OGNL evaluator. */
public final class DynamicSqlExtractor {
 private static final int LIMIT=64, MAX_TEXT=1024*1024;
 static Element root(byte[] bytes) throws Exception {
  DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING,true);f.setExpandEntityReferences(false);f.setXIncludeAware(false);
  DocumentBuilder b=f.newDocumentBuilder();b.setEntityResolver((p,s)->new InputSource(new StringReader("")));return b.parse(new ByteArrayInputStream(bytes)).getDocumentElement();
 }
 static List<Element> children(Element e){List<Element> a=new ArrayList<>();for(Node n=e.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element)a.add((Element)n);return a;}
 static boolean statement(Element e){return Arrays.asList("select","insert","update","delete").contains(e.getTagName());}
 private final Map<String,Element> fragments; private final Set<String> warnings=new LinkedHashSet<>();private final Set<String> active=new HashSet<>();
 DynamicSqlExtractor(Map<String,Element> fragments){this.fragments=fragments;}
 private List<String> single(String s){return Collections.singletonList(s);}
 private void add(Set<String> a,String s){if(s.length()>MAX_TEXT||a.size()>=LIMIT&&!a.contains(s)){warnings.add("DYNAMIC_VARIANT_LIMIT");return;}a.add(s);}
 private List<String> combine(List<String>a,List<String>b){Set<String> out=new LinkedHashSet<>();for(String x:a)for(String y:b)add(out,x+" "+y);return new ArrayList<>(out);}
 private List<String> append(List<String> a,String text){Set<String> out=new LinkedHashSet<>();for(String x:a)add(out,x+text);return new ArrayList<>(out);}
 private List<String> body(Element e,String ns,int depth){List<String> out=single("");for(Node n=e.getFirstChild();n!=null;n=n.getNextSibling()){if(n instanceof Element)out=combine(out,expand((Element)n,ns,depth+1));else if(n.getNodeType()==Node.TEXT_NODE||n.getNodeType()==Node.CDATA_SECTION_NODE)out=append(out,n.getNodeValue());else if(n.getNodeType()==Node.ENTITY_REFERENCE_NODE)warnings.add("ENTITY_UNRESOLVED");}return out;}
 private List<String> expand(Element e,String ns,int depth){if(depth>64){warnings.add("DYNAMIC_DEPTH_LIMIT");return single("");}String tag=e.getTagName();switch(tag){
 case "bind":case "selectKey":return single("");
 case "if":{Set<String>a=new LinkedHashSet<>();for(String s:body(e,ns,depth))add(a,s);add(a,"");return new ArrayList<>(a);}
 case "choose":{Set<String>a=new LinkedHashSet<>();boolean otherwise=false;for(Element c:children(e)){otherwise|="otherwise".equals(c.getTagName());for(String s:body(c,ns,depth))add(a,s);}if(!otherwise)add(a,"");return new ArrayList<>(a);}
 case "include":{String id=e.getAttribute("refid");if(!id.contains("."))id=ns+"."+id;Element f=fragments.get(id);if(f==null||!active.add(id)){warnings.add("INCLUDE_UNRESOLVED: "+id);return single("");}try{if(!children(e).isEmpty())warnings.add("INCLUDE_PROPERTIES_UNRESOLVED: "+id);return body(f,id.substring(0,id.lastIndexOf('.')),depth);}finally{active.remove(id);}}
 case "foreach":{List<String>a=new ArrayList<>();for(String s:body(e,ns,depth))if(!s.trim().isEmpty())a.add(e.getAttribute("open")+s+e.getAttribute("close"));return a;}
 case "where":case "set":case "trim":{List<String>a=new ArrayList<>();for(String s:body(e,ns,depth)){s=s.trim();String pre="where".equals(tag)?"WHERE":"set".equals(tag)?"SET":e.getAttribute("prefix");String post=e.getAttribute("suffix");String po="where".equals(tag)?"AND |OR ":e.getAttribute("prefixOverrides");String so="set".equals(tag)?",":e.getAttribute("suffixOverrides");for(String p:po.split("\\|"))if(!p.isEmpty()&&s.toUpperCase(Locale.ROOT).startsWith(p.toUpperCase(Locale.ROOT))){s=s.substring(p.length()).trim();break;}for(String p:so.split("\\|"))if(!p.isEmpty()&&s.toUpperCase(Locale.ROOT).endsWith(p.toUpperCase(Locale.ROOT))){s=s.substring(0,s.length()-p.length()).trim();break;}a.add(s.isEmpty()?"":pre+" "+s+" "+post);}return a;}
 default:warnings.add("UNSUPPORTED_DYNAMIC_TAG: "+tag);return single("");}}
 List<SqlLineageResult> parse(Element e,String ns,SqlDialect d){warnings.clear();List<String> variants=body(e,ns,0);List<SqlLineageResult> out=new ArrayList<>();Set<String> unique=new LinkedHashSet<>();for(String s:variants)if(!s.trim().isEmpty())unique.add(s.trim());for(String s:unique)out.add(new DruidSqlDialectParser().parse(s,d));if(out.isEmpty()){SqlLineageResult r=new SqlLineageResult("",d);r.partial("EMPTY_DYNAMIC_SQL");out.add(r);}for(SqlLineageResult r:out)for(String w:warnings)r.partial(w);for(Element c:children(e))if("selectKey".equals(c.getTagName()))out.addAll(new DynamicSqlExtractor(fragments).parse(c,ns,d));return out;}
 public static List<SqlLineageResult> script(String sql,SqlDialect d){try{return new DynamicSqlExtractor(Collections.emptyMap()).parse(root(sql.getBytes(java.nio.charset.StandardCharsets.UTF_8)),"",d);}catch(Exception e){SqlLineageResult r=new SqlLineageResult(sql,d);r.partial("SCRIPT_XML_ERROR: "+e.getMessage());return Collections.singletonList(r);}}
}
