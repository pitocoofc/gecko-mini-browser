# Changelog

## 1.2.1 — Correções da v1.2

- Configurações: tocar numa categoria agora abre a tela da categoria (faltava o callback de navegação do `PreferenceFragmentCompat`).
- Configurações: botão voltar no topo, título da categoria e retorno pela pilha do Android.
- Configurações: tema, cor de destaque, cor de fundo, barra de status e tamanho da fonte agora salvam antes de recriar a tela e aplicam na hora.
- Tema claro de verdade: cores de fundo, cartões, textos e barras passam a usar recursos de dia/noite (`values` / `values-night`).
- Home: barra de notícias com pull-to-refresh de página inteira (antes o `SwipeRefreshLayout` ficava dentro do `NestedScrollView` e não funcionava).
- Home: botões Abrir, Compartilhar e Abas deixam de mostrar "indisponível"; Voltar fecha a Home e Abas abre a página inicial do motor de busca.
- Home: cor de destaque aplicada ao item ativo da barra inferior (antes usava sempre o roxo fixo) e às categorias.
- Notícias: troca de categoria rápida não deixa mais o carregamento travado; se o Google News falhar na primeira carga, usa o feed do G1 como reserva.
- Notícias: extrai imagem da descrição RSS quando existe e usa User-Agent de navegador no download do feed.
- Navegador: HTTPS somente, zoom por pinça, DNT, limpar cookies/cache/histórico ao sair, botão voltar, links externos (perguntar/sempre fora), página inicial e histórico agora têm efeito real.
- Navegador: preferências do runtime (JavaScript, cookies, rastreadores, HTTPS, zoom) aplicam sem reiniciar o app.
- Histórico: gravado em SharedPreferences com limite de 200 itens e retenção por dias; "Limpar histórico agora" apaga de verdade.
- Versão: versionCode 4 / versionName 1.2.1.

## 1.2 — Home refinada, feed RSS real e Configurações

### Home
- Layout edge-to-edge (WindowCompat + WindowInsets) com barra de status na cor do tema.
- Pill de busca do topo com gradiente sutil, borda de 1dp e botão de configurações (engrenagem).
- Badge de abas estilizado.
- Headline com letterSpacing 0.02 e busca central com elevação 6dp e botão de limpar (X).
- Acesso Rápido com ícones vetoriais coloridos, ripple no toque, persistência em SharedPreferences.
- Botão "+ Adicionar" abre diálogo com nome e URL.
- Toque longo em um atalho abre "Editar" / "Remover".
- Barra inferior com 5 itens, rótulos de 12sp e cor de destaque no item ativo.
- Transição em fade entre Home e o navegador.

### Notícias (RSS)
- `NewsRepository` lê RSS com `HttpURLConnection` e `XmlPullParser` nativo, em thread separada.
- Google News RSS como padrão e categorias Para Você, Tech, Esportes, Mundo, Economia, Entretenimento (e mais nas Configurações).
- Cache local por categoria (JSON em SharedPreferences) com exibição offline-first.
- Cards com miniatura 96x96dp carregada por `ImageLoader` (thread + LruCache), título em 2 linhas e tempo relativo ("há Xh").
- Pull-to-refresh, progresso na primeira carga, estado vazio com "Tentar novamente" e paginação com "Carregar mais" (15 itens).
- Sugestões de pesquisa por dropdown (opcional nas Configurações).

### Configurações
- `SettingsActivity` + `SettingsFragment` (`PreferenceFragmentCompat`) com `res/xml/preferences.xml`.
- 9 categorias: Aparência, Pesquisa, Navegação, Privacidade e segurança, Notícias, Abas e histórico, Downloads, Avançado, Sobre.
- Tema (escuro/claro/sistema), cor de destaque, cor de fundo, tamanho da fonte, barra de status, barra inferior e feed aplicados na hora.
- Motor de busca com 10 opções (inclui URL personalizada), região e idioma.
- Limpar cache de notícias, limpar histórico, importar/exportar favoritos (JSON), escolher pasta de downloads e resetar tudo.
- Aplicados no GeckoView: modo anônimo, bloqueio de rastreadores, cookies, JavaScript, bloqueio de pop-ups, about:config, remote debugging, logs do console, User-Agent desktop/mobile, bloqueio de permissões de conteúdo, FLAG_SECURE, HTTPS somente, zoom e limpeza ao sair.
- Biometria para abrir o app (`BiometricPrompt`).
- Licenças em `assets/licenses.html` exibidas em WebView.

### Observações
- Preferências de modo leitura, controles de zoom, DNT, abas (máximo/restaurar), downloads (pasta, Wi-Fi, notificação) e aceleração de hardware continuam apenas salvas.
- Biometria usa `androidx.biometric:biometric:1.1.0`, pois a versão 1.2.0 não existe no repositório Google Maven.
