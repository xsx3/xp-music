from pathlib import Path
src=Path('app/src/main/java/online/xpsky/music/MainActivity.java').read_text()
search=src.index('add(root,search,20)')
status=src.index('add(root,status,10)')
results=src.index('results=column();add(root,results,6)')
settings=src.index('settingsPanel=column();add(root,settingsPanel,26)')
assert search < status < results < settings, 'results must precede settings'
assert "configureApi" not in src and "Token individual" not in src and "AccountSession" in src
assert 'add(settingsPanel,profile' in src
assert 'if(loading){LinearLayout loadingCard' in src
assert 'pageScroll.smoothScrollTo(0,searchPanel.getTop())' in src
print('PASS ordem da busca e resultados')
print('PASS configurações e perfil depois dos resultados')
print('PASS indicador de carregamento e foco de busca')

assert "\n            add(c,button(\"▶ Prévia YouTube\"" in src
assert src.index('add(c,button("▶ Prévia YouTube"') < src.index('LinearLayout services=row()')
print("PASS botão YouTube incondicional em todas as sugestões")

assert 'showCatalogChooser("Spotify"' in src and 'showCatalogChooser("YouTube"' in src
assert "titleView.setMaxLines(3)" in src and "artistView.setMaxLines(2)" in src and "cleanCatalogText" in src
assert "scrollParams" in src and "card.setContentDescription" in src
print("PASS lista organizada por cartões para os dois serviços")

assert "verifySavedSession();" in src and "session.stage(result.token)" in src and "BackendClient::createSession" not in src
assert "GoogleLogin.me" in src and "Sair da conta" in src
print("PASS tela obrigatória Google e saída")

manifest=Path("app/src/main/AndroidManifest.xml").read_text()
assert 'android:launchMode="singleTask"' in manifest and 'android:scheme="online.xpsky.music.backend"' in manifest and 'android:host="auth"' in manifest and 'android:path="/complete"' in manifest
assert 'onNewIntent(Intent intent)' in src and 'GoogleLogin.isReturn' in src and 'resumePendingLogin()' in src
assert 'pendingTicket.save(start.ticket)' in src and 'new SecureToken(this,true)' in src and 'verifySavedSession();' in src
print("PASS retorno Android e ticket temporário protegido")

assert "onResume()" in src and "if(!authForeground)" in src and "waitingForBrowser=true;startActivity" in src
assert "GoogleLogin.retryable(e)" in src and "GoogleLogin.diagnostic" in src
print("PASS polling após retorno e diagnóstico sem credenciais")
