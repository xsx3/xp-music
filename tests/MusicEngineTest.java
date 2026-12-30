package online.xpsky.music;
import java.util.*;
public class MusicEngineTest {
   private static void check(boolean ok,String label){ if(!ok)throw new AssertionError(label);System.out.println("PASS "+label);}
   public static void main(String[] args){
     Map<String,Integer> votes=new HashMap<>();
     check(MusicEngine.genreOf("Eletrônica animada").equals("Eletrônica"),"acentos");
     check(MusicEngine.genreOf("quero jazz").equals("Jazz"),"gênero");
     check(MusicEngine.discover("eletrônica animada",votes).get(1).query.contains("techno"),"busca eletrônica");
     check(MusicEngine.discover("eletrônica para relaxar",votes).get(1).query.contains("melodic"),"humor");
     MusicEngine.feedback(votes,"Rock",2);check(MusicEngine.preferred(votes).equals("Rock"),"aprender preferência");
     check(MusicEngine.discover("música animada",votes).get(0).query.startsWith("Rock"),"personalização");
     check(MusicEngine.discover("quero jazz",votes).get(0).genre.equals("Jazz"),"pedido explícito supera perfil");
     MusicEngine.feedback(votes,"Rock",-3);check(MusicEngine.preferred(votes).isEmpty(),"feedback negativo");
     check(MusicEngine.url("Spotify","tech house").endsWith("tech%20house"),"URL Spotify");
     check(MusicEngine.url("YouTube","a&b").endsWith("a%26b"),"URL YouTube");
   }
}
