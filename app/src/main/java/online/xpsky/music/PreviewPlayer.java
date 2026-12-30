package online.xpsky.music;
public final class PreviewPlayer {
    public static final long LIMIT_MS=30000L;
    public static String trackId(String url){
        if(url==null||!url.matches("https://open\\.spotify\\.com/track/[A-Za-z0-9]+"))throw new IllegalArgumentException("Link de faixa inválido.");
        return url.substring(url.lastIndexOf('/')+1);
    }
    public static String html(String url){
        String id=trackId(url);
        return "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'><meta charset='utf-8'>"
        +"<style>body{background:#1c202c;color:#f5f6fa;margin:0;font-family:system-ui,sans-serif}#help{font-size:12px;margin:10px 3px}iframe{border:0;max-width:100%}</style></head><body>"
        +"<div id='embed'></div><p id='help'>Carregando o player oficial do Spotify…</p>"
        +"<script>let controller=null,deadline=0,ended=false,timer=null;const limit=30000;"
        +"function finish(){if(ended)return;ended=true;if(timer)clearTimeout(timer);if(controller){controller.pause();}document.getElementById('help').textContent='Prévia encerrada. Abra a faixa no Spotify para continuar.';}"
        +"function started(){if(ended){if(controller)controller.pause();return;}if(!deadline){deadline=Date.now()+limit;timer=setTimeout(finish,limit);}}"
        +"window.onSpotifyIframeApiReady=function(api){api.createController(document.getElementById('embed'),{uri:'spotify:track:"+id+"',width:'100%',height:152},function(c){controller=c;"
        +"c.addListener('ready',function(){document.getElementById('help').textContent='Toque no botão do player para ouvir. A disponibilidade depende do Spotify.';});"
        +"c.addListener('playback_started',started);c.addListener('playback_update',function(ev){if(ev.data&&!ev.data.isPaused&&!ev.data.isBuffering)started();if(deadline&&Date.now()>=deadline)finish();});"
        +"});};</script><script src='https://open.spotify.com/embed/iframe-api/v1' async></script></body></html>";
    }
}
