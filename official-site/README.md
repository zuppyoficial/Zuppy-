# Site Oficial do Zuppy (Institucional Independente)

Esta pasta (`official-site/`) contém o **site institucional oficial do Zuppy**, totalmente separado do código do aplicativo Android (`app/`), preservando a mesma identidade visual **azul, branca e preta**, sem duplicar banco de dados e sem expor qualquer informação ou rota administrativa.

## Páginas incluídas
1. Página inicial (`#/`)
2. Sobre Nós (`#/sobre`)
3. Funcionalidades (`#/funcionalidades`)
4. Novidades (`#/novidades`)
5. Central de Ajuda e Suporte (`#/ajuda`)
6. Termos de Uso (`#/termos`)
7. Política de Privacidade / LGPD (`#/privacidade`)
8. Página de Download (`#/download`)

Botões **Entrar na Rede Social** e **Criar Conta** apontam para a aplicação Web configurada em `ZUPPY_CONFIG.webAppUrl` no arquivo `app.js`.

## Como configurar os links oficiais
Edite o bloco `ZUPPY_CONFIG` no início de `official-site/app.js`:
- `webAppUrl`: URL oficial da aplicação Web existente.
- `officialDownloadUrl`: URL oficial de download (Google Play ou APK assinado). Enquanto estiver vazio, o site exibe claramente o status pendente e mantém o acesso Web.
- Preencha os campos `[PENDENTE: ...]` (responsável legal, CNPJ/CPF, endereço, DPO e data de lançamento) assim que estiverem definidos.

## Como publicar
A pasta `official-site/` é 100% estática (HTML/CSS/JS + `assets/`). Ela pode ser publicada de forma independente em **Firebase Hosting**, **Netlify**, **Cloudflare Pages** ou qualquer servidor estático, sem afetar o aplicativo Zuppy.
