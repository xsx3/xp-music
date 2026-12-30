package online.xpsky.music;
import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=0xff10121a, CARD=0xff1c202c, TEXT=0xfff5f6fa, SUB=0xffa1a8b9, ACC=0xffb6f981, BORDER=0xff313848;
    private LinearLayout root, results, profile, favorites;
    private EditText input;
    private TextView status, resultsHeading;
    private ScrollView pageScroll;
    private LinearLayout searchPanel, settingsPanel;
    private final Map<String,Integer> votes=new LinkedHashMap<>();
    private final LinkedHashSet<String> saved=new LinkedHashSet<>();
    private final Set<String> rated=new HashSet<>();
    private android.content.SharedPreferences prefs;
    private String prompt="";
    private AccountSession session;
    private SecureToken pendingTicket;
    private String accountName="";
    private volatile int authGeneration=0;
    private boolean authLoading=false;
    private boolean waitingForBrowser=false;
    private volatile boolean authForeground=false;
    private boolean signedIn=false;
    private TextView loginStatus,loginButton;
    private java.util.List<BackendClient.Suggestion> onlineResults=null;
    private int requestGeneration=0;
    private boolean loading=false;
    private android.webkit.WebView previewWeb;
    private AlertDialog previewDialog;
    private final Handler previewHandler=new Handler(Looper.getMainLooper());
    private boolean previewCountdownStarted;
    private int previewGeneration;
    private String apiMessage="Pronto para pesquisar";
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs=getSharedPreferences("profile",MODE_PRIVATE);session=new AccountSession(new SecureToken(this));pendingTicket=new SecureToken(this,true);
        for(String g:MusicEngine.genres())votes.put(g,prefs.getInt("genre:"+g,0));
        saved.addAll(prefs.getStringSet("saved",Collections.emptySet()));
        showLogin("Entre para descobrir seu próximo som.");
        if(BackendClient.validToken(session.stored())){clearPending();verifySavedSession();}
        else waitingForBrowser=true;
    }
    @Override protected void onResume(){
        super.onResume();authForeground=true;
        if(waitingForBrowser&&!signedIn){waitingForBrowser=false;authLoading=false;resumePendingLogin();}
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);setIntent(intent);
        if(intent!=null&&Intent.ACTION_VIEW.equals(intent.getAction())&&GoogleLogin.isReturn(intent.getDataString())&&!signedIn){
            if(waitingForBrowser){waitingForBrowser=false;authLoading=false;resumePendingLogin();}
            else if(authLoading)loginStatus.setText("Validando retorno do Google…");
            else if(BackendClient.validToken(session.stored()))verifySavedSession();
            else resumePendingLogin();
        }
    }
    private void clearPending(){pendingTicket.clear();prefs.edit().remove("google_pending_until").commit();}
    private boolean resumePendingLogin(){
        if(authLoading||signedIn)return false;
        String ticket=pendingTicket.load();long until=prefs.getLong("google_pending_until",0);
        if(!BackendClient.validToken(ticket)||ticket.length()<20||until<=System.currentTimeMillis()){clearPending();loginButton.setEnabled(true);return false;}
        final int gen=++authGeneration;loginBusy("Validando retorno do Google…");
        new Thread(()->pollGoogle(gen,ticket,until),"xp-google-resume").start();return true;
    }
    private void showLogin(String message){
        signedIn=false;authLoading=false;requestGeneration++;previewGeneration++;loading=false;onlineResults=null;prompt="";
        if(previewDialog!=null)previewDialog.dismiss();stopPreview();
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        LinearLayout screen=column();screen.setGravity(Gravity.CENTER_VERTICAL);screen.setPadding(dp(26),dp(24),dp(26),dp(24));scroll.addView(screen);
        scroll.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);}return insets;});
        add(screen,text("▂ ▅ █ ▆ ▂   XP MUSIC",21,ACC,true),0);
        add(screen,text("Seu próximo som começa aqui.",34,TEXT,true),22);
        add(screen,text("Descubra músicas e playlists com inteligência artificial.",16,SUB,false),12);
        LinearLayout login=card(CARD);add(login,text("Entre na sua conta",20,TEXT,true),0);
        loginStatus=text(message,14,SUB,false);add(login,loginStatus,10);
        loginButton=button("Continuar com Google",0xfff5f6fa,0xff202124,()->beginGoogleLogin());add(login,loginButton,16);
        add(login,button("Cancelar login",BG,SUB,()->{authGeneration++;waitingForBrowser=false;clearPending();authLoading=false;loginButton.setEnabled(true);loginStatus.setText("Login cancelado. Você pode tentar novamente.");}),8);
        add(screen,login,28);add(screen,text("O login acontece no navegador oficial do Google.",12,SUB,false),16);setContentView(scroll);
    }
    private void loginBusy(String message){authLoading=true;loginButton.setEnabled(false);loginStatus.setText(message);}
    private void loginFailed(int gen,String message){if(gen!=authGeneration||isDestroyed()||isFinishing())return;authLoading=false;loginButton.setEnabled(true);loginStatus.setText(message);}
    private void signedIn(String name){
        if(isDestroyed()||isFinishing())return;signedIn=true;authLoading=false;accountName=name;build();renderProfile();renderResults();renderSaved();
    }
    private void verifySavedSession(){
        String old=session.stored();if(!BackendClient.validToken(old))return;
        final int gen=++authGeneration;loginBusy("Verificando sua conta…");
        new Thread(()->{try{String name=GoogleLogin.me(old);runOnUiThread(()->{if(gen!=authGeneration||isDestroyed())return;session.verified(old);signedIn(name);});}
            catch(Exception e){runOnUiThread(()->{if(gen!=authGeneration||isDestroyed())return;if(e instanceof BackendClient.HttpFailure&&((BackendClient.HttpFailure)e).code==401)session.clear();loginFailed(gen,GoogleLogin.diagnostic("Validar sessão",e));});}},"xp-login-check").start();
    }
    private void beginGoogleLogin(){
        if(authLoading)return;
        if(BackendClient.validToken(session.stored())){verifySavedSession();return;}
        waitingForBrowser=false;clearPending();final int gen=++authGeneration;loginBusy("Preparando o login…");
        new Thread(()->{
            try{
                GoogleLogin.Start start=GoogleLogin.start();
                runOnUiThread(()->{
                    if(gen!=authGeneration||isDestroyed()||isFinishing())return;
                    long until=System.currentTimeMillis()+540000;
                    if(!pendingTicket.save(start.ticket)||!prefs.edit().putLong("google_pending_until",until).commit()){clearPending();loginFailed(gen,"Não foi possível preparar o login seguro.");return;}
                    try{waitingForBrowser=true;startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(start.url)));loginStatus.setText("Autorize no navegador. O XP Music será aberto novamente.");}
                    catch(ActivityNotFoundException e){waitingForBrowser=false;clearPending();loginFailed(gen,"Não há navegador disponível.");return;}
                });
            }catch(Exception e){runOnUiThread(()->loginFailed(gen,GoogleLogin.diagnostic("Iniciar login",e)));}
        },"xp-google-login").start();
    }
    private void pollGoogle(int gen,String ticket,long until){
        long delay=0;int attempt=0;
        try{
            while(gen==authGeneration&&!isDestroyed()&&System.currentTimeMillis()<until){
                if(delay>0)Thread.sleep(delay);
                if(gen!=authGeneration||isDestroyed())return;
                if(!authForeground){delay=1000;continue;}
                GoogleLogin.Account result;
                try{result=GoogleLogin.poll(ticket);}
                catch(Exception e){
                    if(GoogleLogin.retryable(e)){
                        delay=Math.min(15000,5000L*(++attempt));
                        String message=GoogleLogin.diagnostic("Receber sessão",e)+" Tentando novamente…";
                        runOnUiThread(()->{if(gen==authGeneration&&!isDestroyed())loginStatus.setText(message);});continue;
                    }
                    throw e;
                }
                if(result==null){attempt=0;delay=5000;runOnUiThread(()->{if(gen==authGeneration&&!isDestroyed())loginStatus.setText("Aguardando confirmação do Google…");});continue;}
                runOnUiThread(()->{
                    if(gen!=authGeneration||isDestroyed()||isFinishing())return;
                    session.stage(result.token);clearPending();verifySavedSession();
                });return;
            }
            runOnUiThread(()->{if(gen==authGeneration&&!isDestroyed()){clearPending();loginFailed(gen,"O login expirou. Tente novamente.");}});
        }catch(Exception e){runOnUiThread(()->{if(gen==authGeneration&&!isDestroyed()){clearPending();loginFailed(gen,GoogleLogin.diagnostic("Receber sessão",e));}});}
    }
    private boolean handleAuthFailure(Exception e){
        if(e instanceof BackendClient.HttpFailure&&((BackendClient.HttpFailure)e).code==401){authGeneration++;session.clear();showLogin("Sua sessão expirou. Entre novamente.");return true;}return false;
    }
    private void logout(){
        final String token=session.stored();authGeneration++;clearPending();session.clear();accountName="";showLogin("Você saiu da conta.");
        if(BackendClient.validToken(token))new Thread(()->{try{GoogleLogin.logout(token);}catch(Exception e){runOnUiThread(()->{if(!isDestroyed()&&!signedIn)loginStatus.setText("Você saiu do aplicativo. Revogação no servidor não confirmada.");});}},"xp-logout").start();
    }
    private int dp(float n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    private GradientDrawable rounded(int color,int stroke,float radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;
    }
    private LinearLayout column(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);return c;}
    private LinearLayout row(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);return c;}
    private void add(LinearLayout p,View v,int top){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.topMargin=dp(top);p.addView(v,l);}
    private void weight(LinearLayout p,View v,int margin){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);l.rightMargin=dp(margin);p.addView(v,l);}
    private TextView button(String title,int color,int fg,Runnable action){
        TextView t=text(title,14,fg,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));t.setPadding(dp(10),dp(10),dp(10),dp(10));
        t.setBackground(rounded(color,color==CARD?BORDER:0,14));t.setOnClickListener(v->action.run());return t;
    }
    private LinearLayout card(int color){LinearLayout c=column();c.setPadding(dp(16),dp(16),dp(16),dp(16));c.setBackground(rounded(color,BORDER,20));return c;}
    private void build(){
        ScrollView scroll=new ScrollView(this);pageScroll=scroll;scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=column();root.setPadding(dp(20),dp(18),dp(20),dp(24));scroll.addView(root);
        // Target 35: honor system bar and display cutout insets.
        scroll.setOnApplyWindowInsetsListener((v,insets)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);}return insets;});
        setContentView(scroll);
        LinearLayout head=row();TextView logo=text("▂ ▅ █ ▆ ▂",24,ACC,true);head.addView(logo);TextView name=text("  XP MUSIC",17,TEXT,true);head.addView(name,new LinearLayout.LayoutParams(0,-2,1));TextView badge=button("Ajustes",CARD,ACC,()->{if(settingsPanel!=null)pageScroll.smoothScrollTo(0,settingsPanel.getTop());});head.addView(badge);add(root,head,0);
        add(root,text("Encontre seu\npróximo som.",32,TEXT,true),28);
        add(root,text("Descubra músicas pelo que você sente, não só pelo nome.",15,SUB,false),10);
        LinearLayout search=card(CARD);searchPanel=search;
        add(search,text("O que você quer ouvir agora?",16,TEXT,true),0);
        input=new EditText(this);input.setTextColor(TEXT);input.setHintTextColor(SUB);input.setHint("Ex.: eletrônica animada, batida forte");input.setTextSize(16);input.setPadding(dp(14),dp(12),dp(14),dp(12));input.setBackground(rounded(BG,BORDER,12));input.setSingleLine(false);input.setMaxLines(3);input.setMinHeight(dp(64));add(search,input,12);
        add(search,button("Explorar músicas  →",ACC,BG,()->doSearch(input.getText().toString())),12);
        LinearLayout chips=row();weight(chips,button("Energia",BG,TEXT,()->setPrompt("eletrônica animada")),8);weight(chips,button("Foco",BG,TEXT,()->setPrompt("música instrumental para foco")),8);weight(chips,button("Relaxar",BG,TEXT,()->setPrompt("música calma para relaxar")),0);add(search,chips,12);
        add(root,search,20);
        status=text(apiMessage,12,SUB,true);add(root,status,10);
        resultsHeading=text("Sugestões musicais",23,TEXT,true);add(root,resultsHeading,14);
        results=column();add(root,results,6);
        settingsPanel=column();add(root,settingsPanel,26);
        add(settingsPanel,text("Configurações",23,TEXT,true),0);
        add(settingsPanel,text(accountName.isEmpty()?"Conta Google conectada":accountName,15,TEXT,true),12);
        add(settingsPanel,button("Sair da conta",CARD,SUB,()->logout()),8);
        add(settingsPanel,text("Para você",23,TEXT,true),26);profile=column();add(settingsPanel,profile,10);
        TextView reset=button("Redefinir preferências",BG,SUB,()->new AlertDialog.Builder(this).setTitle("Redefinir perfil?").setMessage("Isso apaga as preferências aprendidas. As buscas favoritas serão mantidas.").setNegativeButton("Cancelar",null).setPositiveButton("Redefinir",(d,w)->{votes.clear();rated.clear();saveProfile();renderProfile();renderResults();}).show());add(settingsPanel,reset,4);
        add(settingsPanel,text("Buscas favoritas",23,TEXT,true),24);favorites=column();add(settingsPanel,favorites,12);
        add(root,text("XP Music 0.3.2 · Busca inteligente",12,SUB,false),24);
    }
    private void setPrompt(String v){input.setText(v);doSearch(v);}
    private void doSearch(String value){if(value.trim().isEmpty()){status.setText("Digite o que quer ouvir.");return;}if(loading)return;requestGeneration++;loading=false;prompt=value.trim();if(prompt.length()>300)prompt=prompt.substring(0,300);rated.clear();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);input.clearFocus();onlineResults=null;
        resultsHeading.setText(prompt.isEmpty()?"Sugestões musicais":"Resultados da busca");
        renderResults();requestAi();
        pageScroll.postDelayed(()->pageScroll.smoothScrollTo(0,searchPanel.getTop()),220);
    }
    private void saveProfile(){
        android.content.SharedPreferences.Editor e=prefs.edit();for(String g:MusicEngine.genres())e.putInt("genre:"+g,votes.getOrDefault(g,0));e.putStringSet("saved",new HashSet<>(saved));e.apply();
    }
    private void renderProfile(){
        profile.removeAllViews();String g=MusicEngine.preferred(votes);
        add(profile,text(g.isEmpty()?"Escolha um gênero ou avalie uma busca para personalizar suas sugestões.":"Seu perfil está apontando para "+g+".",14,SUB,false),0);
        for(int idx=0;idx<MusicEngine.genres().size();idx+=2){
            LinearLayout r=row();for(int i=idx;i<Math.min(idx+2,MusicEngine.genres().size());i++){
                String item=MusicEngine.genres().get(i);int n=votes.getOrDefault(item,0);weight(r,button((n>0?"✓ ":"")+item,n>0?ACC:CARD,n>0?BG:TEXT,()->{votes.put(item,n>0?0:3);saveProfile();renderProfile();renderResults();}),i%2==0?8:0);
            }add(profile,r,8);
        }
    }
    private void renderResults(){
        results.removeAllViews();
        if(loading){LinearLayout loadingCard=card(CARD);ProgressBar bar=new ProgressBar(this);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(28),dp(28));lp.gravity=Gravity.CENTER_HORIZONTAL;loadingCard.addView(bar,lp);TextView info=text("Preparando suas sugestões…",15,TEXT,true);info.setGravity(Gravity.CENTER);add(loadingCard,info,10);add(results,loadingCard,8);return;}
        if(onlineResults==null||onlineResults.isEmpty()){LinearLayout c=card(CARD);add(c,text(prompt.isEmpty()?"Faça sua primeira busca.":"Nenhuma sugestão disponível. Confira o status.",15,TEXT,true),0);add(results,c,8);return;}
        for(BackendClient.Suggestion v:onlineResults){
            LinearLayout c=card(CARD);add(c,text("playlist".equals(v.type)?"PLAYLIST":"MÚSICA",11,ACC,true),0);add(c,text(v.title,19,TEXT,true),6);add(c,text(v.detail,13,SUB,false),6);add(c,text(v.query,14,ACC,true),10);
            if("track".equals(v.type))add(c,button("▶ Prévia Spotify",BG,ACC,()->catalogSearch(v,true)),10);
            add(c,button("▶ Prévia YouTube",0xff512d35,TEXT,()->youtubeSearch(v)),8);
            LinearLayout services=row();weight(services,button("YouTube",0xff35313e,TEXT,()->open("YouTube",v.query)),8);weight(services,button("Spotify",0xff294233,TEXT,()->catalogSearch(v,false)),0);add(c,services,12);
            LinearLayout actions=row();
            String key=v.query+"|"+v.genre; boolean done=rated.contains(key);
            weight(actions,button(done?"Avaliado":"Mais assim",BG,done?SUB:ACC,()->rate(v,key,2)),8);
            weight(actions,button("Menos assim",BG,SUB,()->rate(v,key,-1)),8);
            weight(actions,button(saved.contains(v.query)?"★ Salvo":"☆ Salvar",BG,TEXT,()->{if(!saved.add(v.query))saved.remove(v.query);saveProfile();renderSaved();renderResults();}),0);
            add(c,actions,8);add(results,c,10);
        }
    }
    private void rate(BackendClient.Suggestion v,String key,int delta){
        if(v.genre.isEmpty()){Toast.makeText(this,"Indique um gênero no perfil para personalizar.",Toast.LENGTH_SHORT).show();return;}
        if(!rated.add(key))return;MusicEngine.feedback(votes,MusicEngine.genres().contains(v.genre)?v.genre:MusicEngine.genreOf(v.genre+" "+v.query),delta);saveProfile();renderProfile();renderResults();
    }
    private void renderSaved(){
        favorites.removeAllViews();if(saved.isEmpty()){add(favorites,text("Ainda não há buscas salvas.",14,SUB,false),0);return;}
        for(String s:saved){LinearLayout r=row();weight(r,button(s,CARD,TEXT,()->setPrompt(s)),8);r.addView(button("Remover",BG,SUB,()->{saved.remove(s);saveProfile();renderSaved();renderResults();}));add(favorites,r,8);}
    }
    @Override protected void onPause(){authForeground=false;super.onPause();if(previewDialog!=null)previewDialog.dismiss();}
    @Override protected void onDestroy(){authGeneration++;stopPreview();super.onDestroy();}
    private void catalogSearch(BackendClient.Suggestion suggestion,boolean preview){
        
        String q=suggestion.query;final int gen=++previewGeneration;
        final ProgressDialog progress=ProgressDialog.show(this,"Spotify","Localizando no catálogo oficial…",true,true);
        progress.setOnCancelListener(d->{previewGeneration++;});
        new Thread(()->{
            try{java.util.List<BackendClient.Result> matches=session.call(access->BackendClient.search(access,q,suggestion.type));runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||gen!=previewGeneration){if(progress.isShowing())progress.dismiss();return;}
                progress.dismiss();
                if(matches.isEmpty()){new AlertDialog.Builder(this).setTitle("Nenhum resultado").setMessage("Tente outra pesquisa no Spotify.").setPositiveButton("Abrir Spotify",(d,w)->open("Spotify",q)).setNegativeButton("Fechar",null).show();return;}
                if(preview&&matches.size()==1){showPreview(matches.get(0),q);return;}
                String[] titles=new String[matches.size()],artists=new String[matches.size()];for(int i=0;i<matches.size();i++){titles[i]=matches.get(i).name;artists[i]=matches.get(i).artist;}
                showCatalogChooser("Spotify",preview?"Escolha uma faixa":"Resultados do Spotify",titles,artists,preview,index->{BackendClient.Result m=matches.get(index);if(preview)showPreview(m,q);else startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(m.url)));},()->open("Spotify",q));
            });}catch(Exception e){runOnUiThread(()->{if(isDestroyed()||isFinishing()||gen!=previewGeneration)return;progress.dismiss();if(handleAuthFailure(e))return;new AlertDialog.Builder(this).setTitle("Busca indisponível").setMessage(error(e)).setPositiveButton("Abrir Spotify",(d,w)->open("Spotify",q)).setNegativeButton("Fechar",null).show();});}
        },"xp-music-catalog").start();
    }
    private String cleanCatalogText(String value){
        if(value==null)return "";
        // Decode catalog entities as plain text; preserve literal angle brackets.
        return android.text.Html.fromHtml(value.replace("<","&lt;").replace(">","&gt;"),android.text.Html.FROM_HTML_MODE_LEGACY).toString().replaceAll("[\\r\\n\\t]+"," ").trim();
    }
    private void showCatalogChooser(String provider,String heading,String[] titles,String[] artists,boolean preview,java.util.function.IntConsumer choice,Runnable more){
        final Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel=column();panel.setPadding(dp(18),dp(16),dp(18),dp(14));panel.setBackground(rounded(BG,BORDER,22));
        int accent="YouTube".equals(provider)?0xffff8b8b:ACC;
        LinearLayout header=row();TextView brand=text(provider.toUpperCase(Locale.ROOT),13,accent,true);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView close=button("✕",CARD,SUB,dialog::dismiss);close.setContentDescription("Fechar lista");header.addView(close,new LinearLayout.LayoutParams(dp(48),dp(48)));add(panel,header,0);
        add(panel,text(heading,23,TEXT,true),8);
        add(panel,text(titles.length+(titles.length==1?" resultado":" resultados")+(preview?" • Toque para ouvir a prévia":" • Toque para abrir"),13,SUB,false),6);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(true);
        LinearLayout items=column();scroll.addView(items,new ScrollView.LayoutParams(-1,-2));
        for(int i=0;i<titles.length;i++){
            final int index=i;String title=cleanCatalogText(titles[i]),artist=cleanCatalogText(artists[i]);
            LinearLayout card=row();card.setPadding(dp(12),dp(12),dp(12),dp(12));card.setMinimumHeight(dp(78));card.setBackground(rounded(CARD,BORDER,14));
            TextView icon=text(preview?"▶":"↗",18,accent,true);icon.setGravity(Gravity.CENTER);icon.setBackground(rounded(BG,0,12));card.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
            LinearLayout labels=column();LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);card.addView(labels,lp);
            TextView titleView=text(title,15,TEXT,true);titleView.setMaxLines(3);titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);add(labels,titleView,0);
            TextView artistView=text(artist.isEmpty()?provider:artist,13,SUB,false);artistView.setMaxLines(2);artistView.setEllipsize(android.text.TextUtils.TruncateAt.END);add(labels,artistView,5);
            card.setClickable(true);card.setFocusable(true);card.setContentDescription((preview?"Ouvir prévia de ":"Abrir ")+title+", "+artist);card.setOnClickListener(v->{dialog.dismiss();choice.accept(index);});add(items,card,8);
        }
        int max=(int)(getResources().getDisplayMetrics().heightPixels*.50f);
        int width=(int)(getResources().getDisplayMetrics().widthPixels*.90f);
        items.measure(View.MeasureSpec.makeMeasureSpec(width-dp(38),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        LinearLayout.LayoutParams scrollParams=new LinearLayout.LayoutParams(-1,Math.min(max,items.getMeasuredHeight()));scrollParams.topMargin=dp(8);panel.addView(scroll,scrollParams);
        add(panel,button("Ver mais no "+provider,CARD,accent,()->{dialog.dismiss();more.run();}),12);
        dialog.setContentView(panel);dialog.show();
        Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));window.setLayout(width,-2);window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams attrs=window.getAttributes();attrs.dimAmount=.60f;window.setAttributes(attrs);}
    }
    private void youtubeSearch(BackendClient.Suggestion suggestion){
        String q=suggestion.query;final int gen=++previewGeneration;
        final ProgressDialog progress=ProgressDialog.show(this,"YouTube","Localizando vídeos…",true,true);
        progress.setOnCancelListener(d->{previewGeneration++;});
        new Thread(()->{
            try{List<BackendClient.YouTubeResult> matches=session.call(access->BackendClient.youtube(access,q));runOnUiThread(()->{
                if(isDestroyed()||isFinishing()||gen!=previewGeneration){if(progress.isShowing())progress.dismiss();return;}
                progress.dismiss();
                if(matches.isEmpty()){new AlertDialog.Builder(this).setTitle("Nenhum vídeo disponível").setMessage("O YouTube pode restringir alguns vídeos incorporados.").setPositiveButton("Abrir YouTube",(d,w)->open("YouTube",q)).setNegativeButton("Fechar",null).show();return;}
                if(matches.size()==1){showYouTubePreview(matches.get(0));return;}
                String[] titles=new String[matches.size()],artists=new String[matches.size()];for(int i=0;i<matches.size();i++){titles[i]=matches.get(i).title;artists[i]=matches.get(i).artist;}
                showCatalogChooser("YouTube","Escolha um vídeo",titles,artists,true,index->showYouTubePreview(matches.get(index)),()->open("YouTube",q));
            });}catch(Exception e){runOnUiThread(()->{if(isDestroyed()||isFinishing()||gen!=previewGeneration)return;progress.dismiss();if(handleAuthFailure(e))return;new AlertDialog.Builder(this).setTitle("YouTube indisponível").setMessage(error(e)).setPositiveButton("Abrir YouTube",(d,w)->open("YouTube",q)).setNegativeButton("Fechar",null).show();});}
        },"xp-music-youtube").start();
    }
    private void showYouTubePreview(BackendClient.YouTubeResult video){
        if(previewDialog!=null)previewDialog.dismiss();stopPreview();
        LinearLayout content=column();content.setPadding(dp(12),dp(6),dp(12),dp(12));
        add(content,text(cleanCatalogText(video.title),18,TEXT,true),0);add(content,text(cleanCatalogText(video.artist),14,SUB,false),4);
        TextView info=text("YouTube • Prévia de até 30 segundos",13,ACC,true);add(content,info,8);
        android.webkit.WebView web=new android.webkit.WebView(this);previewWeb=web;web.setBackgroundColor(Color.BLACK);
        android.webkit.WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setMediaPlaybackRequiresUserGesture(true);w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        w.setJavaScriptCanOpenWindowsAutomatically(false);w.setSupportMultipleWindows(false);
        web.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest request){
                if(!request.isForMainFrame())return false;
                Uri u=request.getUrl();if("https".equals(u.getScheme())&&("www.youtube.com".equals(u.getHost())||"youtube.com".equals(u.getHost())||"youtu.be".equals(u.getHost()))&&request.hasGesture()){openVideo(u.toString());}
                return true;
            }
            @Override public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest req,android.webkit.WebResourceError e){if(req.isForMainFrame())info.setText("Prévia indisponível. Abra o vídeo no YouTube.");}
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(220));lp.topMargin=dp(8);content.addView(web,lp);
        add(content,text("Toque no play. Se o vídeo não permitir incorporação, abra no YouTube.",12,SUB,false),8);
        previewDialog=new AlertDialog.Builder(this).setTitle("Prévia YouTube").setView(content).setNegativeButton("Fechar",null).setPositiveButton("Abrir YouTube",(d,i)->openVideo(video.url)).create();
        previewDialog.setOnDismissListener(d->{stopPreview();previewDialog=null;});
        previewDialog.show();
        web.loadDataWithBaseURL(YouTubePreview.ORIGIN,YouTubePreview.html(video.id),"text/html","UTF-8",null);
    }
    private void openVideo(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"YouTube indisponível.",Toast.LENGTH_SHORT).show();}}
    private void stopPreview(){
        previewHandler.removeCallbacksAndMessages(null);previewCountdownStarted=false;
        android.webkit.WebView web=previewWeb;previewWeb=null;
        if(web!=null){web.stopLoading();web.onPause();web.loadUrl("about:blank");android.view.ViewParent parent=web.getParent();if(parent instanceof android.view.ViewGroup)((android.view.ViewGroup)parent).removeView(web);web.destroy();}
    }
    private void showPreview(BackendClient.Result track,String originalQuery){
        if(previewDialog!=null)previewDialog.dismiss();stopPreview();
        LinearLayout content=column();content.setPadding(dp(12),dp(6),dp(12),dp(12));
        add(content,text(track.name,18,TEXT,true),0);add(content,text(track.artist,14,SUB,false),4);
        TextView info=text("Prévia de até 30 segundos • Player oficial do Spotify",13,ACC,true);add(content,info,8);
        android.webkit.WebView web=new android.webkit.WebView(this);previewWeb=web;web.setBackgroundColor(CARD);
        android.webkit.WebSettings w=web.getSettings();w.setJavaScriptEnabled(true);w.setDomStorageEnabled(true);w.setMediaPlaybackRequiresUserGesture(true);w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        w.setJavaScriptCanOpenWindowsAutomatically(false);w.setSupportMultipleWindows(false);
        web.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest request){
                if(!request.isForMainFrame())return false;
                Uri u=request.getUrl();if("https".equals(u.getScheme())&&"open.spotify.com".equals(u.getHost())&&request.hasGesture()){startActivity(new Intent(Intent.ACTION_VIEW,u));return true;}
                return true;
            }
            @Override public void onReceivedError(android.webkit.WebView v,android.webkit.WebResourceRequest req,android.webkit.WebResourceError e){if(req.isForMainFrame())info.setText("Prévia indisponível. Abra a faixa no Spotify.");}
        });
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(205));lp.topMargin=dp(8);content.addView(web,lp);
        web.setOnTouchListener((v,event)->{if(event.getAction()==MotionEvent.ACTION_DOWN&&!previewCountdownStarted){previewCountdownStarted=true;previewHandler.postDelayed(()->{if(previewWeb==web){stopPreview();info.setText("Prévia encerrada. Escolha onde continuar ouvindo.");}},PreviewPlayer.LIMIT_MS);}return false;});
        add(content,text("Se a faixa não tiver prévia, abra em um dos serviços.",12,SUB,false),8);
        previewDialog=new AlertDialog.Builder(this).setTitle("Ouvir prévia").setView(content)
          .setNegativeButton("Fechar",null)
          .setPositiveButton("Spotify",(d,i)->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(track.url))))
          .setNeutralButton("YouTube",(d,i)->open("YouTube",track.name+" "+track.artist)).create();
        previewDialog.setOnDismissListener(d->{stopPreview();previewDialog=null;});
        previewDialog.show();
        web.loadDataWithBaseURL("https://appassets.androidplatform.net/preview/",PreviewPlayer.html(track.url),"text/html","UTF-8",null);
    }
    private String error(Exception e){return e instanceof BackendClient.HttpFailure?e.getMessage():e instanceof java.net.SocketTimeoutException?"O servidor demorou a responder.":"API indisponível ou resposta fora de formato.";}
    private void requestAi(){
        if(prompt.isEmpty())return;
        final int gen=++requestGeneration;final String query=prompt;final Map<String,Integer> snapshot=new HashMap<>(votes);
        loading=true;status.setText("Buscando sugestões…");renderResults();
        new Thread(()->{try{final List<BackendClient.Suggestion> found=session.call(access->BackendClient.discover(access,query,snapshot));runOnUiThread(()->{
             if(gen!=requestGeneration||isFinishing()||isDestroyed())return;loading=false;onlineResults=found;status.setText(""+found.size()+" sugestões");renderResults();
        });}catch(Exception e){runOnUiThread(()->{if(gen!=requestGeneration||isFinishing()||isDestroyed())return;loading=false;onlineResults=null;if(handleAuthFailure(e))return;status.setText(error(e));renderResults();});}},"xp-music-discover").start();
    }
    private void open(String service,String q){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(MusicEngine.url(service,q))));}catch(ActivityNotFoundException e){Toast.makeText(this,"Nenhum navegador disponível.",Toast.LENGTH_LONG).show();}
    }
}
