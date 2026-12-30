package online.xpsky.music;
public class PreviewPlayerTest {
 static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);System.out.println("PASS "+msg);}
 public static void main(String[] args){
  String html=PreviewPlayer.html("https://open.spotify.com/track/Test123");
  ok(PreviewPlayer.trackId("https://open.spotify.com/track/Test123").equals("Test123"),"faixa Spotify validada");
  ok(html.contains("https://open.spotify.com/embed/iframe-api/v1")&&html.contains("spotify:track:Test123"),"player oficial");
  ok(html.contains("controller.pause()")&&html.contains("30000")&&PreviewPlayer.LIMIT_MS==30000,"limite de prévia");
  ok(!html.contains("<audio")&&!html.contains(".mp3"),"nenhum áudio extraído ou incorporado ao APK");
  boolean blocked=false;try{PreviewPlayer.html("https://evil.example/track/abc");}catch(Exception e){blocked=true;}ok(blocked,"URL externa recusada");
 }
}
