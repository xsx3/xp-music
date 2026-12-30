package online.xpsky.music;
public final class YouTubePreview {
 public static final int LIMIT_SECONDS=30;
 public static final String ORIGIN="https://online.xpsky.music.backend/";
 public static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_-]{11}");}
 public static String watchUrl(String id){if(!validId(id))throw new IllegalArgumentException("Vídeo inválido");return "https://www.youtube.com/watch?v="+id;}
 public static String html(String id){
  if(!validId(id))throw new IllegalArgumentException("Vídeo inválido");
  return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><meta name='referrer' content='strict-origin-when-cross-origin'>"
   +"<style>html,body{margin:0;background:#000;height:100%;width:100%}iframe{display:block;width:100%;height:100%;border:0;min-width:200px;min-height:200px}</style></head><body>"
   +"<iframe title='Player oficial YouTube' src='https://www.youtube.com/embed/"+id+"?start=0&amp;end="+LIMIT_SECONDS+"&amp;autoplay=0&amp;playsinline=1' referrerpolicy='strict-origin-when-cross-origin' allow='encrypted-media; picture-in-picture; fullscreen' allowfullscreen></iframe></body></html>";
 }
}
