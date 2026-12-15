# Changelog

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
- Aplicados no GeckoView: modo anônimo, bloqueio de rastreadores, cookies, JavaScript, bloqueio de pop-ups, about:config, remote debugging, logs do console, User-Agent desktop/mobile, bloqueio de permissões de conteúdo e FLAG_SECURE.
- Biometria para abrir o app (`BiometricPrompt`).
- Licenças em `assets/licenses.html` exibidas em WebView.

### Observações
- Preferências de leitura/zoom/HTTPS somente, DNT, limpeza automática de cookies/cache ao sair e abertura de links externos ainda ficam apenas salvas, sem efeito no motor nesta versão.
- Biometria usa `androidx.biometric:biometric:1.1.0`, pois a versão 1.2.0 não existe no repositório Google Maven.
