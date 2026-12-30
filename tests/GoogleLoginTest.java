package online.xpsky.music;
import org.json.*;import java.util.*;
public class GoogleLoginTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);System.out.println("PASS "+m);}
 static class Store implements SessionManager.Store {String t="";public String load(){return t;}public boolean save(String s){t=s;return true;}public void clear(){t="";}}
 public static void main(String[] args)throws Exception{
  JSONObject start=new JSONObject().put("authorization_url","https://accounts.google.com/o/oauth2/v2/auth?state=xyz").put("ticket","abcdefghijklmnopqrstuvwxyz");
  ok(GoogleLogin.parseStart(start).url.startsWith("https://accounts.google.com/"),"Google URL oficial");
  try{GoogleLogin.parseStart(start.put("authorization_url","https://accounts.google.com.evil.example/o/oauth2/v2/auth"));throw new AssertionError();}catch(java.io.IOException e){ok(true,"URL de phishing recusada");}
  ok(GoogleLogin.parsePoll(new JSONObject().put("status","pending"))==null,"poll pendente");
  ok(GoogleLogin.parsePoll(new JSONObject().put("token","authenticated").put("name","Pedro")).name.equals("Pedro"),"sessão autenticada");
  Store store=new Store();store.t="old";AccountSession session=new AccountSession(store);
  try{session.call(t->t);throw new AssertionError();}catch(BackendClient.HttpFailure e){ok(e.code==401,"sessão salva precisa validar");}
  session.enter("google-session");ok(session.call(t->t).equals("google-session"),"somente sessão Google verificada");
  try{session.call(t->{throw new BackendClient.HttpFailure(401);});throw new AssertionError();}catch(BackendClient.HttpFailure e){ok(store.t.isEmpty(),"401 revoga acesso local sem criar anônimo");}
  ok(GoogleLogin.isReturn("online.xpsky.music.backend://auth/complete"),"retorno Android exato");
  ok(!GoogleLogin.isReturn("online.xpsky.music.backend://auth/complete?token=bad"),"retorno não aceita credenciais");
  ok(!GoogleLogin.isReturn("online.xpsky.music.backend://auth/complete#bad"),"retorno sem fragmentos");
  ok(!GoogleLogin.isReturn("online.xpsky.music.backend://auth.evil/complete"),"host inválido recusado");
  ok(!GoogleLogin.isReturn("https://auth/complete"),"scheme inválido recusado");
  ok(GoogleLogin.retryable(new java.net.SocketTimeoutException()),"timeout transiente");
  ok(GoogleLogin.retryable(new BackendClient.HttpFailure(429)),"quota de polling aguarda");
  ok(!GoogleLogin.retryable(new BackendClient.HttpFailure(410)),"ticket consumido não repete");
  ok(!GoogleLogin.retryable(new javax.net.ssl.SSLException("secret")),"falha TLS não repete");
  ok(!GoogleLogin.diagnostic("Receber sessão",new java.io.IOException("secret")).contains("secret"),"diagnóstico não revela dados");
  session.stage("received");try{session.call(t->t);throw new AssertionError();}catch(BackendClient.HttpFailure e){ok(e.code==401&&store.t.equals("received"),"sessão recebida salva mas bloqueada até validação");}
  session.verified("received");ok(session.call(t->t).equals("received"),"sessão liberada após validação");
  JSONArray ar=new JSONArray();for(int i=0;i<22;i++)ar.put(new JSONObject().put("title","Título "+i).put("query","q"+i).put("type",i%2==0?"track":"playlist"));
  ok(BackendClient.parseSuggestions(new JSONObject().put("suggestions",ar)).size()==20,"até 20 sugestões");
 }
}
