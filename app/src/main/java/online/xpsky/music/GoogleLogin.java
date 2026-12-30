package online.xpsky.music;
import java.net.URI;import org.json.*;
final class GoogleLogin {
 static class Start {final String url,ticket;Start(String u,String t){url=u;ticket=t;}}
 static class Account {final String token,name;Account(String t,String n){token=t;name=n;}}
 static Start parseStart(JSONObject r)throws Exception{
  String url=r.getString("authorization_url"),ticket=r.getString("ticket");URI u=new URI(url);
  if(!"https".equals(u.getScheme())||!"accounts.google.com".equals(u.getHost())||u.getUserInfo()!=null||u.getPort()!=-1||u.getFragment()!=null||
    !("/o/oauth2/v2/auth".equals(u.getPath())||"/o/oauth2/auth".equals(u.getPath()))||!BackendClient.validToken(ticket)||ticket.length()<20)
    throw new java.io.IOException("Resposta de login inválida.");
  return new Start(url,ticket);
 }
 static boolean isReturn(String url){
  if(url==null)return false;
  try{URI u=new URI(url);return "online.xpsky.music.backend".equals(u.getScheme())&&"auth".equals(u.getHost())&&"/complete".equals(u.getRawPath())&&u.getPort()==-1&&u.getUserInfo()==null&&u.getRawQuery()==null&&u.getRawFragment()==null;}catch(Exception e){return false;}
 }
 static boolean retryable(Exception e){
  if(e instanceof BackendClient.HttpFailure){int c=((BackendClient.HttpFailure)e).code;return c==429||c==502||c==503||c==504;}
  return e instanceof java.io.IOException&&!(e instanceof javax.net.ssl.SSLException);
 }
 static String diagnostic(String step,Exception e){
  if(e instanceof BackendClient.HttpFailure)return step+": HTTP "+((BackendClient.HttpFailure)e).code+". "+e.getMessage();
  if(e instanceof org.json.JSONException)return step+": JSON inesperado.";
  if(e instanceof java.net.SocketTimeoutException)return step+": tempo de conexão esgotado.";
  return step+": "+e.getClass().getSimpleName()+".";
 }
 static Start start()throws Exception{return parseStart(BackendClient.authPost("/v1/auth/google/start",null,new JSONObject()));}
 static Account parsePoll(JSONObject r)throws Exception{
  if("pending".equals(r.optString("status")))return null;
  return new Account(BackendClient.parseSession(r),BackendClient.limit(r.optString("name",""),100));
 }
 static Account poll(String ticket)throws Exception{return parsePoll(BackendClient.authPost("/v1/auth/google/poll",null,new JSONObject().put("ticket",ticket)));}
 static String me(String token)throws Exception{return BackendClient.limit(BackendClient.authPost("/v1/auth/me",token,new JSONObject()).getString("name"),100);}
 static void logout(String token)throws Exception{BackendClient.authPost("/v1/auth/logout",token,new JSONObject());}
}
