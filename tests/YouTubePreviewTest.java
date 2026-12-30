package online.xpsky.music;
import org.json.*;
public class YouTubePreviewTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);System.out.println("PASS "+m);}
 public static void main(String[] args)throws Exception{
  String id="Abc_123-deF",url="https://www.youtube.com/watch?v="+id;
  ok(YouTubePreview.validId(id)&&!YouTubePreview.validId("x")&&!YouTubePreview.validId("../z malicious"),"ID YouTube validado");
  ok(YouTubePreview.watchUrl(id).equals(url),"URL oficial");
  String html=YouTubePreview.html(id);
  ok(html.contains("www.youtube.com/embed/"+id)&&html.contains("end=30")&&html.contains("autoplay=0"),"prévia oficial de 30s");
  ok(YouTubePreview.ORIGIN.equals("https://online.xpsky.music.backend/")&&html.contains("strict-origin-when-cross-origin"),"Referer identifica aplicativo");
  ok(!html.contains("controls=0")&&!html.contains("audio")&&!html.contains("googlevideo"),"player visível sem mídia extraída");
  JSONObject r=new JSONObject().put("id",id).put("title","Teste").put("artist","Canal").put("url",url);
  JSONObject bad=new JSONObject(r.toString()).put("url","https://example.com");
  ok(BackendClient.parseYouTube(new JSONObject().put("results",new JSONArray().put(r).put(bad).put(r))).size()==1,"catálogo filtra URL e duplicados");
  ok(BackendClient.youtubeRequest("teste").getString("query").equals("teste"),"contrato busca YouTube");
 }
}
