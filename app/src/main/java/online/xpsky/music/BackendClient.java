package online.xpsky.music;
import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import javax.net.ssl.HttpsURLConnection;import org.json.*;import java.util.*;
public final class BackendClient {
 public static final String BASE="https://api.xpsky.online";
 public static class Suggestion {
  public final String title,query,detail,genre,type;
  Suggestion(String t,String q,String d,String g,String y){title=t;query=q;detail=d;genre=g;type=y;}
 }
 public static class Result {
  public final String name,artist,id,url,type;
  Result(String n,String a,String i,String u,String t){name=n;artist=a;id=i;url=u;type=t;}
 }
 public static class YouTubeResult {
  public final String title,artist,id,url;
  YouTubeResult(String t,String a,String i,String u){title=t;artist=a;id=i;url=u;}
 }
 public static JSONObject youtubeRequest(String q)throws JSONException{return new JSONObject().put("query",limit(q,220));}
 public static List<YouTubeResult> parseYouTube(JSONObject r)throws JSONException{
  JSONArray a=r.getJSONArray("results");List<YouTubeResult> list=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(int i=0;i<Math.min(5,a.length());i++){JSONObject x=a.getJSONObject(i);String id=x.optString("id"),url=x.optString("url"),title=limit(x.optString("title"),180);
   if(!YouTubePreview.validId(id)||!YouTubePreview.watchUrl(id).equals(url)||title.isEmpty()||!seen.add(id))continue;
   list.add(new YouTubeResult(title,limit(x.optString("artist"),180),id,url));}return list;
 }
 public static List<YouTubeResult> youtube(String token,String query)throws Exception{return parseYouTube(post("/v1/youtube/search",token,youtubeRequest(query)));}
 static String limit(String s,int max){String x=s==null?"":s.trim();return x.length()>max?x.substring(0,max):x;}
 public static JSONObject discoverRequest(String q,Map<String,Integer> preferences)throws JSONException{
  JSONArray selected=new JSONArray();for(String g:MusicEngine.genres())if(preferences.getOrDefault(g,0)>0)selected.put(g);
  return new JSONObject().put("request",limit(q,300)).put("preferences",selected);
 }
 public static JSONObject searchRequest(String q,String type)throws JSONException{if(!"track".equals(type)&&!"playlist".equals(type))throw new IllegalArgumentException("Tipo inválido");return new JSONObject().put("query",limit(q,220)).put("type",type);}
 public static List<Suggestion> parseSuggestions(JSONObject r)throws JSONException{
  JSONArray a=r.getJSONArray("suggestions");List<Suggestion> list=new ArrayList<>();Set<String> seen=new HashSet<>();
  for(int i=0;i<Math.min(20,a.length());i++){JSONObject s=a.getJSONObject(i);String t=limit(s.optString("title"),180),q=limit(s.optString("query"),220),d=limit(s.optString("detail"),350),g=limit(s.optString("genre"),80),y=s.optString("type");
   if(t.isEmpty()||q.isEmpty()||(!"track".equals(y)&&!"playlist".equals(y))||!seen.add(q.toLowerCase(Locale.ROOT)))continue;list.add(new Suggestion(t,q,d,g,y));}
  return list;
 }
 public static List<Result> parseResults(JSONObject r,String type)throws JSONException{
  JSONArray a=r.getJSONArray("results");List<Result> list=new ArrayList<>();
  for(int i=0;i<Math.min(20,a.length());i++){JSONObject x=a.getJSONObject(i);String id=x.optString("id"),url=x.optString("url");if(!id.matches("[A-Za-z0-9]+")||!("https://open.spotify.com/"+type+"/"+id).equals(url))continue;
   list.add(new Result(limit(x.optString("title"),180),limit(x.optString("artist"),180),id,url,type));}return list;
 }
 public static List<Suggestion> discover(String token,String q,Map<String,Integer> prefs)throws Exception{return parseSuggestions(post("/v1/discover",token,discoverRequest(q,prefs)));}
 public static List<Result> search(String token,String q,String type)throws Exception{return parseResults(post("/v1/spotify/search",token,searchRequest(q,type)),type);}
 public static boolean validToken(String t){return t!=null&&!t.trim().isEmpty()&&t.length()<=512&&t.matches("[!-~]+");}
 public static String createSession()throws Exception{return parseSession(post("/v1/session",null,new JSONObject()));}
 static String parseSession(JSONObject r)throws JSONException {String t=r.getString("token");if(!validToken(t))throw new JSONException("Sessão inválida");return t;}
 static JSONObject authPost(String path,String token,JSONObject request)throws Exception{return post(path,token,request);}
 private static JSONObject post(String path,String token,JSONObject request)throws Exception {
  boolean session="/v1/session".equals(path)||"/v1/auth/google/start".equals(path)||"/v1/auth/google/poll".equals(path);
  if(!session&&!validToken(token))throw new IOException("Sessão indisponível.");
  if(!session&&!"/v1/discover".equals(path)&&!"/v1/spotify/search".equals(path)&&!"/v1/youtube/search".equals(path)&&!"/v1/auth/me".equals(path)&&!"/v1/auth/logout".equals(path))throw new IllegalArgumentException("Rota inválida");
  HttpsURLConnection c=(HttpsURLConnection)new URL(BASE+path).openConnection();
  try{c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(25000);c.setRequestMethod("POST");c.setDoOutput(true);if(!session)c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","application/json");byte[] b=request.toString().getBytes(StandardCharsets.UTF_8);
   if(b.length>4096)throw new IOException("Pedido extenso.");c.setFixedLengthStreamingMode(b.length);try(OutputStream o=c.getOutputStream()){o.write(b);}
   int code=c.getResponseCode();if(code==202&&"/v1/auth/google/poll".equals(path))return new JSONObject().put("status","pending");if(code==204&&"/v1/auth/logout".equals(path))return new JSONObject();if(code!=200)throw new HttpFailure(code);
   ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] data=new byte[4096];int n;while((n=in.read(data))!=-1){if(out.size()+n>524288)throw new IOException("Resposta extensa.");out.write(data,0,n);}}
   return new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
  }finally{c.disconnect();}
 }
 static class HttpFailure extends IOException{final int code;HttpFailure(int c){super(c==401?"Sessão indisponível. Tente novamente.":c==429?"Limite de buscas atingido.":c==410?"O login expirou. Tente novamente.":c==504?"A IA demorou a responder. Tente novamente.":c==502||c==503?"Servidor temporariamente indisponível.":"Servidor respondeu HTTP "+c+".");code=c;}}
}
