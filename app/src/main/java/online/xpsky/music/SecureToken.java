package online.xpsky.music;
import android.content.*;import android.security.keystore.*;import android.util.Base64;import java.security.KeyStore;import java.nio.charset.StandardCharsets;import javax.crypto.*;import javax.crypto.spec.GCMParameterSpec;
final class SecureToken implements SessionManager.Store {
 private final String ALIAS;private final SharedPreferences p;
 SecureToken(Context c){this(c,false);}
 SecureToken(Context c,boolean pending){ALIAS=pending?"xp-music-google-pending":"xp-music-google-session";p=c.getSharedPreferences(pending?"private_google_pending":"private_google_session",Context.MODE_PRIVATE);}
 private SecretKey key(boolean create)throws Exception{
  KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);if(!s.containsAlias(ALIAS)){if(!create)throw new IllegalStateException();
   KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());g.generateKey();}
  return (SecretKey)s.getKey(ALIAS,null);
 }
 public boolean save(String t){try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));return p.edit().putString("enc",Base64.encodeToString(c.doFinal(t.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).commit();}catch(Exception e){clear();return false;}}
 public String load(){try{String enc=p.getString("enc",""),iv=p.getString("iv","");if(enc.isEmpty()||iv.isEmpty())return "";Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));return new String(c.doFinal(Base64.decode(enc,Base64.NO_WRAP)),StandardCharsets.UTF_8);}catch(Exception e){clear();return "";}}
 public void clear(){p.edit().clear().apply();try{KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);s.deleteEntry(ALIAS);}catch(Exception ignored){}}
}
