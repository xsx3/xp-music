package online.xpsky.music;
import org.json.*;import java.util.*;
public class BackendClientTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);System.out.println("PASS "+m);}
 public static void main(String[] a)throws Exception{
  Map<String,Integer> p=new HashMap<>();p.put("Jazz",3);p.put("Rock",-2);
  JSONObject d=BackendClient.discoverRequest("jazz",p);ok(d.length()==2&&d.getJSONArray("preferences").length()==1&&d.getString("request").equals("jazz"),"contrato discover");
  JSONObject q=BackendClient.searchRequest("jazz","playlist");ok(q.length()==2&&q.getString("type").equals("playlist"),"contrato Spotify");
  JSONObject s=new JSONObject().put("title","Teste").put("query","jazz").put("detail","calmo").put("type","playlist").put("genre","Jazz");
  ok(BackendClient.parseSuggestions(new JSONObject().put("suggestions",new JSONArray().put(s))).get(0).type.equals("playlist"),"tipo preservado");
  JSONObject m=new JSONObject().put("title","Faixa").put("artist","Artista").put("id","abc").put("url","https://open.spotify.com/track/abc");
  JSONObject bad=new JSONObject(m.toString()).put("url","https://evil.example/track/abc");
  ok(BackendClient.parseResults(new JSONObject().put("results",new JSONArray().put(m).put(bad)),"track").size()==1,"link Spotify verificado");
  ok(BackendClient.validToken("test")&&!BackendClient.validToken("")&&!BackendClient.validToken("x\ny"),"token validado");
  ok(BackendClient.BASE.equals("https://api.xpsky.online"),"HTTPS exclusivo XPSky");
  ok(new BackendClient.HttpFailure(429).getMessage().contains("Limite"),"tratamento de quota");
 }
}
