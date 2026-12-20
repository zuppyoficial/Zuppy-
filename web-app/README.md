# Zuppy Web

Versão Web completa e independente da rede social **Zuppy**, conectada diretamente ao **mesmo projeto Firebase e banco de dados Cloud Firestore** do aplicativo Android — sem duplicação de banco e sem alterar o aplicativo Android existente.

## O que está incluído
- **Login / Cadastro com Conta Google** (Firebase Authentication) com leitura e aceite dos Termos de Uso e Política de Privacidade (LGPD) — usando verificação prévia de aceites existentes para respeitar a imutabilidade em `legalAcceptances`.
- **Feed em tempo real** com Stories (24h e Destaques), carrossel de fotos, hashtags clicáveis, curtidas, comentários, compartilhamento de link, exclusão dos próprios posts e denúncias.
- **Explorar** com busca de perfis, legendas e filtro por hashtags em destaque.
- **Zuppy Reels** com trilha sonora, curtidas, comentários e publicação de novos Reels.
- **Mensagens privadas** em tempo real (restritas aos dois participantes pelas regras do servidor), criação de nova conversa e indicador de não lidas.
- **Notificações** interativas (clicar abre o perfil correspondente).
- **Perfil próprio e de outros usuários** com edição, conta pública/privada, seguir/deixar de seguir, listas clicáveis de seguidores/seguindo, botão de mensagem direta, selos de autenticidade unificados (azul para Verificado/Criador e amarelo para Empresa/Oficial) e solicitações **LGPD** (`dataRequests`).
- **Tema claro e escuro** e layout responsivo (computador, tablet e celular).
- **Segurança**: o painel administrativo **não** é exposto nesta interface pública e nenhuma credencial privada ou chave secreta é armazenada no navegador.

## Como executar localmente
Abra um servidor estático na pasta `web-app/`:

```bash
npx serve web-app
# ou
python3 -m http.server 8080 --directory web-app
```

Acesse `http://localhost:8080`.

## Configuração necessária no Firebase Console (para Login Google na Web)
1. Acesse o **Firebase Console** → projeto `gen-lang-client-0150421316`.
2. Vá em **Authentication → Settings → Authorized domains**.
3. Adicione o domínio onde a pasta `web-app/` será publicada (ex.: `localhost`, seu domínio Netlify/Vercel ou Firebase Hosting).
4. (Opcional) Caso registre um App Web no Firebase Console, preencha o `appId` em `web-app/firebase-config.js`.
5. Após publicar `web-app/`, atualize `webAppUrl` em `official-site/app.js` para apontar os botões **Entrar na Rede Social** e **Criar Conta** para o endereço oficial da versão Web.
