package online.xpsky.music;
final class AccountSession {
 private final SessionManager.Store store;private String token;private boolean verified;
 AccountSession(SessionManager.Store store){this.store=store;token=store.load();}
 synchronized String stored(){return token;}
 synchronized void verified(String value){if(!BackendClient.validToken(value)||!value.equals(token))throw new IllegalStateException("Sessão inválida");verified=true;}
 synchronized void stage(String value){if(!BackendClient.validToken(value))throw new IllegalArgumentException("Sessão inválida");token=value;verified=false;store.save(value);}
 synchronized void enter(String value){if(!BackendClient.validToken(value))throw new IllegalArgumentException("Sessão inválida");token=value;store.save(value);verified=true;}
 synchronized void clear(){verified=false;token="";store.clear();}
 synchronized <T> T call(SessionManager.Call<T> action)throws Exception{
  if(!verified||!BackendClient.validToken(token))throw new BackendClient.HttpFailure(401);
  try{return action.run(token);}catch(BackendClient.HttpFailure e){if(e.code==401)clear();throw e;}
 }
}
