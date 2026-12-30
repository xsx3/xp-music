package online.xpsky.music;
public class SessionManagerTest {
 static void ok(boolean b,String m){if(!b)throw new AssertionError(m);System.out.println("PASS "+m);}
 static class Store implements SessionManager.Store {
  String t=""; public String load(){return t;} public boolean save(String t){this.t=t;return true;}public void clear(){t="";}
 }
 public static void main(String[] args)throws Exception {
  Store store=new Store();int[] issued={0};SessionManager.Issuer issuer=()->"session-"+(++issued[0]);
  SessionManager s=new SessionManager(store,issuer);
  ok(issued[0]==0,"sessão só quando necessário");
  ok(s.call(t->t).equals("session-1")&&store.t.equals("session-1"),"emissão automática e persistência");
  ok(s.call(t->t).equals("session-1")&&issued[0]==1,"reutilização da sessão");
  SessionManager fresh=new SessionManager(store,issuer);
  ok(fresh.call(t->t).equals("session-1")&&issued[0]==1,"sessão restaurada");
  ok(fresh.call(t->{if(t.equals("session-1"))throw new BackendClient.HttpFailure(401);return t;}).equals("session-2"),"renovação automática uma vez");
  try{fresh.call(t->{throw new BackendClient.HttpFailure(429);});throw new AssertionError();}catch(BackendClient.HttpFailure e){ok(e.code==429&&issued[0]==2,"quota preservada sem renovar");}
  try{fresh.call(t->{throw new BackendClient.HttpFailure(401);});throw new AssertionError();}catch(BackendClient.HttpFailure e){ok(e.code==401&&issued[0]==3,"não repete indefinidamente");}
  ok(BackendClient.parseSession(new org.json.JSONObject("{\"token\":\"opaque-token\"}")).equals("opaque-token"),"contrato de sessão");
 }
}
