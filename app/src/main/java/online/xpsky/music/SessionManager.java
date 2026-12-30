package online.xpsky.music;
final class SessionManager {
 interface Store {String load();boolean save(String token);void clear();}
 interface Issuer {String create() throws Exception;}
 interface Call<T>{T run(String token)throws Exception;}
 private final Store store;private final Issuer issuer;private String token;
 SessionManager(Store store,Issuer issuer){this.store=store;this.issuer=issuer;token=store.load();}
 private String access() throws Exception {
  if(!BackendClient.validToken(token)){String next=issuer.create();if(!BackendClient.validToken(next))throw new java.io.IOException("Sessão indisponível.");token=next;store.save(next);}
  return token;
 }
 synchronized <T> T call(Call<T> action)throws Exception{
  String access=access();
  try{return action.run(access);}catch(BackendClient.HttpFailure e){
   if(e.code==401){token="";store.clear();return action.run(access());}throw e;
  }
 }
}
