package online.xpsky.music;
import java.text.Normalizer;
import java.util.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public final class MusicEngine {
    public static final class Vibe {
        public final String title, detail, query, genre;
        public Vibe(String title,String detail,String query,String genre) {
            this.title=title;this.detail=detail;this.query=query;this.genre=genre;
        }
    }
    private static final Map<String,String[]> GENRES=new LinkedHashMap<>();
    static {
        GENRES.put("Eletrônica",new String[]{"eletronica","electronic","edm","techno","house","tech house","trance","dubstep","hardstyle","drum and bass","dnb","psytrance","synthwave","phonk"});
        GENRES.put("Rock",new String[]{"rock","metal","punk","indie rock"});
        GENRES.put("Pop",new String[]{"pop","dance pop","kpop"});
        GENRES.put("Hip-hop",new String[]{"hip hop","hip-hop","rap","trap"});
        GENRES.put("Jazz",new String[]{"jazz","blues","soul"});
        GENRES.put("Clássica",new String[]{"classica","orquestra","piano","classical"});
        GENRES.put("Lo-fi",new String[]{"lofi","lo-fi","chillhop","ambient"});
    }
    public static String normalize(String s) {
        return Normalizer.normalize(s==null?"":s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}+","").trim();
    }
    private static boolean has(String value,String term) {
        return (" "+value.replaceAll("[^a-z0-9 -]"," ")+" ").contains(" "+term+" ");
    }
    public static List<String> genres(){return new ArrayList<>(GENRES.keySet());}
    public static String genreOf(String prompt) {
        String p=normalize(prompt);
        for(Map.Entry<String,String[]> item:GENRES.entrySet())
            for(String keyword:item.getValue()) if(has(p,keyword)) return item.getKey();
        return "";
    }
    public static String preferred(Map<String,Integer> votes) {
        return GENRES.keySet().stream().filter(k->votes.getOrDefault(k,0)>0)
            .max(Comparator.comparingInt(k->votes.getOrDefault(k,0))).orElse("");
    }
    public static List<Vibe> discover(String prompt, Map<String,Integer> votes) {
        String raw=prompt==null?"":prompt.trim();
        String p=normalize(raw);
        String explicit=genreOf(raw);
        String genre=explicit.isEmpty()?preferred(votes):explicit;
        boolean calm=has(p,"calma")||has(p,"relaxar")||has(p,"tranquila")||has(p,"dormir")||has(p,"foco")||has(p,"estudar");
        boolean upbeat=has(p,"animada")||has(p,"academia")||has(p,"treinar")||has(p,"energetica")||has(p,"festa")||has(p,"batida forte");
        String mood=calm?"relaxante":upbeat?"energética":"";
        String base=raw.isEmpty()?(genre.isEmpty()?"músicas novas":genre):raw;
        if (explicit.isEmpty()&&!genre.isEmpty()&&!raw.isEmpty()) base=genre+" "+raw;
        if (raw.isEmpty()&&!mood.isEmpty()) base+=" "+mood;
        List<Vibe> out=new ArrayList<>();
        out.add(new Vibe("Sua busca","Encontre músicas que correspondam ao seu pedido.",base,genre));
        if (genre.equals("Eletrônica")) {
            String[] choices=calm?new String[]{"melodic house","ambient electronic","chill electronic"}:new String[]{"peak time techno","drum and bass","electro house"};
            for(String c:choices)out.add(new Vibe(c.substring(0,1).toUpperCase(Locale.ROOT)+c.substring(1),"Explore uma vertente da música eletrônica.",c+(upbeat?" energetic":""),genre));
        } else {
            out.add(new Vibe("Descobertas", "Explore lançamentos e novas opções.",base+" lançamentos",genre));
            out.add(new Vibe("Seleção de playlists", "Procure seleções prontas para ouvir.",base+" playlist",genre));
            out.add(new Vibe("Fora da rotina", "Descubra outra interpretação do seu pedido.",base+" indie mix",genre));
        }
        return out;
    }
    public static void feedback(Map<String,Integer> votes,String genre,int delta) {
        if(!GENRES.containsKey(genre))return;
        votes.put(genre,Math.max(-8,Math.min(20,votes.getOrDefault(genre,0)+delta)));
    }
    public static String url(String service,String query) {
        String q; try { q=URLEncoder.encode(query,"UTF-8"); } catch(java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); }
        return "Spotify".equals(service) ? "https://open.spotify.com/search/"+q.replace("+","%20") : "https://www.youtube.com/results?search_query="+q;
    }
}
