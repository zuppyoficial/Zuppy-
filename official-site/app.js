/* ==========================================================================
   ZUPPY — SITE OFICIAL INSTITUCIONAL (SPA independente sem dependências)
   Sem exposição de dados administrativos, sem duplicação de banco de dados.
   ========================================================================== */

const ZUPPY_CONFIG = {
  appName: "Zuppy",
  version: "1.0",
  // URL real da aplicação Web existente (Entrar / Criar Conta)
  webAppUrl: "https://ais-pre-7drw5h27avwwgjkepyi6zd-809602228219.us-west2.run.app",
  // Quando o download oficial (APK / Google Play) estiver publicado, insira a URL abaixo:
  officialDownloadUrl: "",
  // Canal real de contato identificado no aplicativo (campos formais marcados como pendentes)
  contactEmail: "eumariaemanuelly221@gmail.com",
  launchDate: "[PENDENTE: Data oficial de lançamento]",
  controllerName: "[PENDENTE: Razão social ou nome completo do responsável legal]",
  controllerDocument: "[PENDENTE: CNPJ ou CPF do responsável]",
  controllerAddress: "[PENDENTE: Endereço completo no Brasil]",
  dpoEmail: "[PENDENTE: E-mail dedicado do Encarregado (DPO)]",
  copyrightText: "© Zuppy — [PENDENTE: Confirmar titular definitivo dos direitos autorais]."
};

const FEATURES = [
  { icon: "📰", title: "Feed de publicações", desc: "Compartilhe fotos, carrosséis e textos com a sua comunidade em um feed organizado em tempo real." },
  { icon: "✨", title: "Stories e Destaques", desc: "Publique momentos de 24 horas e fixe seus Stories favoritos como destaques permanentes no perfil." },
  { icon: "🎬", title: "Zuppy Reels", desc: "Crie e descubra vídeos curtos com trilha sonora, curtidas, comentários e compartilhamento rápido." },
  { icon: "💬", title: "Mensagens privadas", desc: "Converse com amigos com privacidade total: as conversas ficam restritas exclusivamente aos participantes." },
  { icon: "❤️", title: "Curtidas e comentários", desc: "Interaja em tempo real com publicações e Reels, mencione amigos e acompanhe tudo pelas notificações." },
  { icon: "👥", title: "Seguidores e perfis", desc: "Personalize capa, foto, biografia, conta pública ou privada e gerencie listas de seguidores e seguindo." },
  { icon: "🔍", title: "Explorar conteúdos", desc: "Encontre criadores, tendências e hashtags para descobrir novas pessoas e publicações todos os dias." },
  { icon: "🛡️", title: "Selos de Autenticidade", desc: "Verificação 100% gratuita e manual: selo azul para Verificados e Criadores e amarelo para Empresas/Oficiais." }
];

const NEWS_ITEMS = [
  {
    date: "Atualização recente",
    tag: "Visual & Autenticidade",
    title: "Novo padrão de Selos de Autenticidade do Zuppy",
    body: "Os selos de autenticidade agora compartilham o mesmo ícone oficial em todo o aplicativo, diferenciando-se apenas pela cor: azul para contas Verificadas e Criadores de conteúdo digital, e amarelo para Empresas, marcas e perfis Oficiais. A solicitação continua totalmente gratuita e sujeita à análise manual."
  },
  {
    date: "Atualização recente",
    tag: "Experiência",
    title: "Perfis conectados e conversas diretas mais estáveis",
    body: "Agora é possível tocar diretamente em qualquer pessoa nas listas de seguidores, seguindo ou notificações para abrir a página de perfil correspondente, além de iniciar conversas privadas com mais rapidez."
  },
  {
    date: "Atualização recente",
    tag: "Transparência & LGPD",
    title: "Central oficial de Termos de Uso e Política de Privacidade",
    body: "Publicação da versão 1.0 dos Termos de Uso e da Política de Privacidade adequada à LGPD brasileira, com registro de versões aceitas no cadastro e opções de acesso, correção e exclusão de dados dentro das configurações."
  },
  {
    date: "Atualização recente",
    tag: "Institucional",
    title: "Lançamento do site oficial independente do Zuppy",
    body: "Novo portal institucional separado da rede social, com identidade visual em azul, branco e preto, central de ajuda, novidades, documentação jurídica e página dedicada de download."
  }
];

const FAQ_ITEMS = [
  {
    q: "Como criar uma conta no Zuppy?",
    a: "Toque em \"Criar Conta\" para acessar o aplicativo Zuppy e entre com sua Conta Google. Antes de concluir, leia e marque o aceite dos Termos de Uso e a ciência da Política de Privacidade."
  },
  {
    q: "O Zuppy cobra para usar ou para pedir selo de verificação?",
    a: "Não. O uso da rede social e a solicitação do Selo de Autenticidade (Verificado, Criador ou Oficial) são 100% gratuitos. Nunca realize pagamentos a terceiros prometendo aprovação de selo."
  },
  {
    q: "Qual é a diferença entre o selo azul e o selo amarelo?",
    a: "Todos usam o mesmo formato oficial de selo. O selo azul identifica contas pessoais com identidade confirmada (Verificado) e criadores de conteúdo digital aprovados (Criador). O selo amarelo identifica empresas, marcas, organizações e instituições oficiais (Oficial)."
  },
  {
    q: "Quem pode ver minhas mensagens privadas?",
    a: "Apenas você e a outra pessoa participante da conversa. As regras de segurança do servidor impedem que terceiros ou outros usuários acessem suas conversas diretas."
  },
  {
    q: "Como denunciar um conteúdo, comentário ou perfil?",
    a: "Dentro do aplicativo, utilize a opção de denúncia disponível em publicações, comentários e perfis. Todas as denúncias são avaliadas pela equipe autorizada de moderação."
  },
  {
    q: "Como solicitar meus dados ou excluir minha conta (LGPD)?",
    a: "No aplicativo, acesse Configurações e privacidade e utilize as opções \"Solicitar meus dados\", \"Corrigir meus dados\" ou \"Solicitar exclusão da conta\"."
  },
  {
    q: "O Zuppy vende dados pessoais ou exibe anúncios de rastreamento?",
    a: "Não. O Zuppy não integra redes de anúncios, não vende dados pessoais e não utiliza cookies de rastreamento publicitário."
  }
];

const TERMS_SECTIONS = [
  { title: "1. Apresentação do Zuppy", body: "O Zuppy é uma rede social criada para conectar pessoas, compartilhar momentos, publicar fotos e vídeos, descobrir novos conteúdos e conversar com amigos por meio de aplicativo autenticado com Conta Google e infraestrutura Firebase (Authentication + Cloud Firestore)." },
  { title: "2. Regras de utilização", body: "Ao acessar ou utilizar o Zuppy, você concorda em cumprir estes Termos de Uso, as diretrizes da comunidade e a legislação brasileira vigente, incluindo o Marco Civil da Internet (Lei nº 12.965/2014) e a LGPD (Lei nº 13.709/2018)." },
  { title: "3. Cadastro e responsabilidade da conta", body: "O login é realizado exclusivamente com Conta Google. O Zuppy não recebe nem armazena a senha da sua Conta Google. Você é responsável pela segurança do seu dispositivo e pela veracidade das informações exibidas no perfil." },
  { title: "4. Direitos e deveres dos usuários", list: ["Personalizar o perfil, definir conta pública ou privada e gerenciar bloqueios e restrições.", "Solicitar acesso, correção ou exclusão dos seus dados pessoais pelas configurações do aplicativo.", "Respeitar os demais usuários, não criar perfis falsos e não tentar acessar áreas restritas do sistema."] },
  { title: "5. Publicações, fotos e vídeos", body: "Você continua titular dos conteúdos que publica, concedendo ao Zuppy licença não exclusiva limitada apenas ao necessário para exibir, armazenar e distribuir o conteúdo na plataforma conforme suas configurações de privacidade." },
  { title: "6. Comentários e mensagens", body: "Comentários e mensagens privadas devem manter respeito mútuo. As mensagens diretas ficam restritas exclusivamente aos participantes da conversa pelas regras de segurança do servidor." },
  { title: "7. Conteúdos proibidos", list: ["Conteúdo ilegal, exploração infantil, violência extrema, discurso de ódio ou apologia a crimes.", "Assédio, ameaças, exposição não consensual de dados pessoais ou conteúdo íntimo sem consentimento.", "Spam, golpes financeiros, links maliciosos, phishing ou tentativa de fraude em solicitações de selo."] },
  { title: "8. Denúncias, moderação e encerramento", body: "Denúncias são analisadas pela equipe autorizada do Zuppy, podendo resultar em ocultação, remoção de conteúdo, suspensão ou banimento com justificativa registrada em histórico de auditoria imutável. O usuário pode solicitar a exclusão da conta nas configurações." },
  { title: "9. Propriedade intelectual", body: "A marca Zuppy, sua identidade visual, logotipo e mascote oficial pertencem ao respectivo titular [PENDENTE: confirmar titularidade jurídica definitiva]. Não é permitida a cópia ou uso comercial não autorizado." },
  { title: "10. Alterações dos termos", body: "Estes Termos podem ser atualizados com nova numeração de versão e preservação do histórico anterior. Quando exigido, o aplicativo solicitará leitura e novo aceite expresso antes da continuidade do uso." },
  { title: "11. Contato e suporte", body: `Canal administrativo principal identificado no projeto: ${ZUPPY_CONFIG.contactEmail}. Canal jurídico/suporte institucional dedicado: [PENDENTE: informar se diferente].` }
];

const PRIVACY_SECTIONS = [
  { title: "1. Transparência e base real", body: "Esta Política descreve exclusivamente os dados e serviços realmente utilizados pelo Zuppy na sua infraestrutura atual (Firebase Authentication com Conta Google e Google Cloud Firestore). Não há coleta oculta nem redes de anúncios." },
  { title: "2. Quais dados são coletados", list: ["Autenticação Google: identificador único (UID), e-mail verificado e nome de exibição (sem senha Google).", "Perfil público: nome, @usuário, biografia, avatar, capa, privacidade, status de verificação, online, suspensão/banimento e contadores.", "Dados privados da conta: e-mail, listas de bloqueados, restritos e itens salvos.", "Conteúdos e interações: publicações, Stories, Reels, curtidas, comentários, seguidores, mensagens diretas e notificações.", "Registros de segurança e LGPD: aceites de versão de termos, solicitações de dados e logs de auditoria administrativa."] },
  { title: "3. Como os dados são utilizados", body: "Os dados são usados unicamente para operar a rede social, aplicar suas preferências de privacidade e tema, processar denúncias e solicitações de selo gratuitas, cumprir obrigações legais e comprovar a aceitação dos termos." },
  { title: "4. Compartilhamento com prestadores de serviço", body: "O Zuppy utiliza exclusivamente a infraestrutura Google / Firebase para autenticação e armazenamento. O Zuppy não vende dados pessoais e não compartilha dados com redes publicitárias." },
  { title: "5. Cookies e armazenamento local", body: "O aplicativo nativo Android não utiliza cookies de rastreamento publicitário. Neste site institucional, apenas a preferência de tema claro/escuro é salva localmente no navegador (localStorage)." },
  { title: "6. Segurança e proteção", body: "O acesso aos dados é protegido por regras de segurança do lado do servidor (default-deny global), separando dados privados, conversas, solicitações LGPD e controles administrativos. O painel administrativo não é exposto publicamente." },
  { title: "7. Seus direitos (LGPD — art. 18)", list: ["Confirmar a existência de tratamento e acessar seus dados.", "Corrigir dados incompletos, inexatos ou desatualizados.", "Solicitar eliminação de dados pessoais elegíveis e encerramento da conta.", "Revogar consentimentos opcionais a qualquer momento."] },
  { title: "8. Como exercer seus direitos e contato", body: `No aplicativo Zuppy, acesse Configurações e privacidade e escolha \"Solicitar meus dados\", \"Corrigir meus dados\" ou \"Solicitar exclusão da conta\". Contato principal: ${ZUPPY_CONFIG.contactEmail}. Encarregado (DPO): ${ZUPPY_CONFIG.dpoEmail}.` }
];

function appLinkAttrs() {
  return `href="${ZUPPY_CONFIG.webAppUrl}" target="_blank" rel="noopener noreferrer"`;
}

function renderDownloadCta() {
  if (ZUPPY_CONFIG.officialDownloadUrl) {
    return `<a class="btn btn-primary btn-lg" href="${ZUPPY_CONFIG.officialDownloadUrl}" target="_blank" rel="noopener noreferrer">⬇ Baixar Aplicativo Oficial</a>`;
  }
  return `
    <div style="display:flex;flex-wrap:wrap;gap:0.8rem;align-items:center;">
      <a class="btn btn-primary btn-lg" ${appLinkAttrs()}>Acessar Zuppy na Web</a>
      <span class="tag">Download oficial para lojas em preparação</span>
    </div>
  `;
}

const PAGES = {
  "/": () => `
    <section class="hero">
      <div class="container hero-grid">
        <div>
          <span class="eyebrow">✦ Rede Social Oficial</span>
          <h1 class="hero-title">Conecte-se ao que importa com o <span>Zuppy</span>.</h1>
          <p class="hero-subtitle">
            O Zuppy é uma rede social moderna criada para conectar pessoas, compartilhar fotos e vídeos, publicar Stories e Reels, descobrir novos conteúdos e conversar com amigos em um ambiente seguro.
          </p>
          <div class="hero-ctas">
            <a class="btn btn-primary btn-lg" ${appLinkAttrs()}>Criar Conta</a>
            <a class="btn btn-ghost btn-lg" ${appLinkAttrs()}>Entrar na Rede Social</a>
            <a class="btn btn-ghost btn-lg" href="#/download">Baixar Aplicativo</a>
          </div>
          <div class="hero-trust">
            <span>✓ Login seguro com Google</span>
            <span>✓ Verificação 100% gratuita</span>
            <span>✓ Foco em privacidade (LGPD)</span>
          </div>
        </div>

        <div class="hero-visual">
          <div class="showcase-card">
            <img src="assets/zuppy-cover.jpg" alt="Identidade visual oficial do Zuppy" class="showcase-cover" />
            <div class="floating-pill">● Comunidade conectada em tempo real</div>
            <div class="showcase-overlay">
              <img src="assets/zuppy-mascot.jpg" alt="Mascote oficial do Zuppy" class="showcase-mascot" />
              <div>
                <div style="font-weight:700;display:flex;align-items:center;">
                  Zuppy Oficial <span class="badge-verified seal-amber" title="Selo Oficial / Empresa">✓</span>
                </div>
                <div style="font-size:0.86rem;color:var(--text-muted);">Feed · Stories · Reels · Mensagens</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-header reveal">
          <span class="eyebrow">Recursos principais</span>
          <h2>Tudo o que você espera de uma rede social moderna.</h2>
          <p>Interface leve, rápida e organizada para aproximar amigos, criadores e marcas oficiais.</p>
        </div>
        <div class="grid-4">
          ${FEATURES.slice(0, 4).map(f => `
            <article class="card reveal">
              <div class="card-icon">${f.icon}</div>
              <h3>${f.title}</h3>
              <p>${f.desc}</p>
            </article>
          `).join("")}
        </div>
        <div style="margin-top:1.75rem;">
          <a href="#/funcionalidades" class="btn btn-ghost">Ver todas as funcionalidades →</a>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="section-header reveal">
          <span class="eyebrow">Autenticidade gratuita</span>
          <h2>Selos claros para pessoas, criadores e empresas.</h2>
          <p>O mesmo formato oficial de selo, diferenciado pela cor — analisado manualmente pela equipe autorizada.</p>
        </div>
        <div class="seal-grid">
          <div class="card reveal">
            <div style="display:flex;align-items:center;gap:0.5rem;margin-bottom:0.65rem;">
              <span class="badge-verified" style="width:26px;height:26px;font-size:14px;margin:0;">✓</span>
              <h3>Selo Verificado (Azul)</h3>
            </div>
            <p>Confirma a identidade real do titular da conta pessoal após análise gratuita.</p>
          </div>
          <div class="card reveal">
            <div style="display:flex;align-items:center;gap:0.5rem;margin-bottom:0.65rem;">
              <span class="badge-verified" style="width:26px;height:26px;font-size:14px;margin:0;">✓</span>
              <h3>Selo Criador (Azul)</h3>
            </div>
            <p>Identifica criadores de conteúdo digital aprovados pela equipe do Zuppy.</p>
          </div>
          <div class="card reveal">
            <div style="display:flex;align-items:center;gap:0.5rem;margin-bottom:0.65rem;">
              <span class="badge-verified seal-amber" style="width:26px;height:26px;font-size:14px;margin:0;">✓</span>
              <h3>Selo Oficial (Amarelo)</h3>
            </div>
            <p>Identifica empresas, marcas, organizações e instituições oficiais confirmadas.</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <div class="cta-band reveal">
          <div>
            <h2 style="font-size:clamp(1.65rem,3vw,2.25rem);margin-bottom:0.5rem;">Pronto para fazer parte do Zuppy?</h2>
            <p>Entre agora com sua Conta Google ou conheça os detalhes do aplicativo oficial.</p>
          </div>
          <div style="display:flex;flex-wrap:wrap;gap:0.75rem;">
            <a class="btn btn-primary btn-lg" ${appLinkAttrs()}>Criar Conta</a>
            <a class="btn btn-ghost btn-lg" style="color:#fff;border-color:rgba(255,255,255,0.3);" href="#/ajuda">Central de Ajuda</a>
          </div>
        </div>
      </div>
    </section>
  `,

  "/sobre": () => `
    <section class="section">
      <div class="container">
        <div class="section-header">
          <span class="eyebrow">Sobre Nós</span>
          <h2>Conheça o projeto Zuppy.</h2>
          <p>O Zuppy é uma rede social criada para conectar pessoas, compartilhar momentos, publicar fotos e vídeos, descobrir novos conteúdos e conversar com amigos.</p>
        </div>

        <div class="grid-2">
          <div class="card reveal">
            <img src="assets/zuppy-logo.jpg" alt="Logotipo oficial do Zuppy" style="width:92px;height:92px;border-radius:22px;object-fit:cover;border:1px solid var(--blue-border);margin-bottom:1rem;" />
            <h3>Logotipo Oficial</h3>
            <p>Identidade visual construída em azul, branco e preto para transmitir confiança, clareza e conexão moderna.</p>
          </div>
          <div class="card reveal">
            <img src="assets/zuppy-mascot.jpg" alt="Mascote oficial do Zuppy" style="width:92px;height:92px;border-radius:50%;object-fit:cover;border:2px solid var(--blue-sky);margin-bottom:1rem;" />
            <h3>Mascote Oficial</h3>
            <p>O mascote acompanha a experiência social e representa a proposta acolhedora, leve e participativa da comunidade Zuppy.</p>
          </div>
        </div>

        <div class="card reveal" style="margin-top:1.25rem;">
          <h3>Informações Institucionais</h3>
          <div class="legal-meta">
            <span class="tag">Nome: ${ZUPPY_CONFIG.appName}</span>
            <span class="tag">Versão atual do app: ${ZUPPY_CONFIG.version}</span>
            <span class="tag">Contato: ${ZUPPY_CONFIG.contactEmail}</span>
          </div>
          <p>Data oficial de lançamento: ${ZUPPY_CONFIG.launchDate}</p>
          <p style="margin-top:0.4rem;">Responsável legal: ${ZUPPY_CONFIG.controllerName}</p>
          <p style="margin-top:0.4rem;">Documento (CNPJ/CPF): ${ZUPPY_CONFIG.controllerDocument}</p>
          <p style="margin-top:0.4rem;">Endereço: ${ZUPPY_CONFIG.controllerAddress}</p>
          <div class="pending-note">
            <strong>Transparência:</strong> Este site não inventa dados empresariais, endereços ou e-mails fictícios. Os campos ainda não definidos estão claramente sinalizados como <em>[PENDENTE]</em> até publicação oficial pelo responsável.
          </div>
        </div>
      </div>
    </section>
  `,

  "/funcionalidades": () => `
    <section class="section">
      <div class="container">
        <div class="section-header">
          <span class="eyebrow">Funcionalidades</span>
          <h2>Recursos projetados para conexão real.</h2>
          <p>Explore tudo o que já funciona dentro do aplicativo Zuppy.</p>
        </div>

        <div class="grid-2" style="margin-bottom:2rem;">
          <article class="card media-card reveal">
            <img src="assets/zuppy-rooftop.jpg" alt="Prévia do feed de fotos do Zuppy" />
            <div class="media-card-body">
              <h3>Feed, Stories e Comunidade</h3>
              <p>Publique fotos e carrosséis com legendas, hashtags e marcações, ou compartilhe Stories de 24 horas e destaques no perfil.</p>
            </div>
          </article>
          <article class="card media-card reveal">
            <img src="assets/zuppy-studio.jpg" alt="Prévia de vídeos e Reels do Zuppy" />
            <div class="media-card-body">
              <h3>Zuppy Reels e Exploração</h3>
              <p>Vídeos verticais dinâmicos com engajamento em tempo real, busca inteligente e descoberta de criadores e tendências.</p>
            </div>
          </article>
        </div>

        <div class="grid-4">
          ${FEATURES.map(f => `
            <article class="card reveal">
              <div class="card-icon">${f.icon}</div>
              <h3>${f.title}</h3>
              <p>${f.desc}</p>
            </article>
          `).join("")}
        </div>
      </div>
    </section>
  `,

  "/novidades": () => `
    <section class="section">
      <div class="container">
        <div class="section-header">
          <span class="eyebrow">Novidades</span>
          <h2>Acompanhe a evolução do Zuppy.</h2>
          <p>Melhorias reais já aplicadas na rede social e na segurança da plataforma.</p>
        </div>
        <div class="timeline">
          ${NEWS_ITEMS.map(item => `
            <article class="timeline-item reveal">
              <div class="timeline-meta">
                <span class="tag">${item.tag}</span>
                <span>${item.date}</span>
              </div>
              <h3>${item.title}</h3>
              <p style="color:var(--text-muted);">${item.body}</p>
            </article>
          `).join("")}
        </div>
      </div>
    </section>
  `,

  "/ajuda": () => `
    <section class="section">
      <div class="container">
        <div class="section-header">
          <span class="eyebrow">Central de Ajuda e Suporte</span>
          <h2>Como podemos ajudar você?</h2>
          <p>Respostas rápidas sobre conta, privacidade, segurança e selos de autenticidade.</p>
        </div>

        <div class="grid-3" style="margin-bottom:2rem;">
          <div class="card reveal">
            <div class="card-icon">📧</div>
            <h3>E-mail de suporte</h3>
            <p>Canal oficial identificado no projeto para dúvidas e suporte.</p>
            <a href="mailto:${ZUPPY_CONFIG.contactEmail}" class="btn btn-ghost" style="margin-top:1rem;">Enviar e-mail</a>
          </div>
          <div class="card reveal">
            <div class="card-icon">🛡️</div>
            <h3>Privacidade e LGPD</h3>
            <p>Solicite acesso, correção ou exclusão de dados diretamente nas configurações do app.</p>
            <a href="#/privacidade" class="btn btn-ghost" style="margin-top:1rem;">Ler Política</a>
          </div>
          <div class="card reveal">
            <div class="card-icon">📄</div>
            <h3>Regras e Termos</h3>
            <p>Consulte as diretrizes de uso, denúncias e moderação da comunidade.</p>
            <a href="#/termos" class="btn btn-ghost" style="margin-top:1rem;">Ler Termos</a>
          </div>
        </div>

        <h3 style="margin-bottom:1rem;font-size:1.35rem;">Perguntas frequentes</h3>
        <div class="faq-list">
          ${FAQ_ITEMS.map((item, i) => `
            <details class="faq-item reveal" ${i === 0 ? "open" : ""}>
              <summary>${item.q}</summary>
              <p>${item.a}</p>
            </details>
          `).join("")}
        </div>
      </div>
    </section>
  `,

  "/termos": () => `
    <section class="section">
      <div class="container">
        <article class="legal-article">
          <span class="eyebrow">Documento Jurídico</span>
          <h1 style="margin-top:0.85rem;font-size:clamp(1.85rem,3.5vw,2.6rem);">Termos de Uso do Zuppy</h1>
          <div class="legal-meta">
            <span class="tag">Versão 1.0</span>
            <span class="tag">Adequado ao Marco Civil e à LGPD</span>
          </div>
          ${TERMS_SECTIONS.map(sec => `
            <section class="legal-section">
              <h3>${sec.title}</h3>
              ${sec.body ? `<p>${sec.body}</p>` : ""}
              ${sec.list ? `<ul>${sec.list.map(li => `<li>${li}</li>`).join("")}</ul>` : ""}
            </section>
          `).join("")}
          <div class="pending-note">
            <strong>Aviso:</strong> Os dados empresariais definitivos ainda não informados permanecem marcados como <em>[PENDENTE]</em> até atualização pelo responsável principal dentro do aplicativo.
          </div>
        </article>
      </div>
    </section>
  `,

  "/privacidade": () => `
    <section class="section">
      <div class="container">
        <article class="legal-article">
          <span class="eyebrow">LGPD · Transparência</span>
          <h1 style="margin-top:0.85rem;font-size:clamp(1.85rem,3.5vw,2.6rem);">Política de Privacidade do Zuppy</h1>
          <div class="legal-meta">
            <span class="tag">Versão 1.0</span>
            <span class="tag">Sem redes de anúncios</span>
            <span class="tag">Firebase Auth + Firestore</span>
          </div>
          ${PRIVACY_SECTIONS.map(sec => `
            <section class="legal-section">
              <h3>${sec.title}</h3>
              ${sec.body ? `<p>${sec.body}</p>` : ""}
              ${sec.list ? `<ul>${sec.list.map(li => `<li>${li}</li>`).join("")}</ul>` : ""}
            </section>
          `).join("")}
          <div class="pending-note">
            <strong>Nota sobre infraestrutura:</strong> Esta política reflete fielmente o banco de dados e autenticação reais em uso no aplicativo Zuppy (Firebase Authentication e Google Cloud Firestore).
          </div>
        </article>
      </div>
    </section>
  `,

  "/download": () => `
    <section class="section">
      <div class="container hero-grid">
        <div>
          <span class="eyebrow">Download Oficial</span>
          <h1 class="hero-title" style="font-size:clamp(2.1rem,4.5vw,3.35rem);">Leve o <span>Zuppy</span> sempre com você.</h1>
          <p class="hero-subtitle">
            O Zuppy funciona como aplicativo Android moderno e também pode ser acessado diretamente pela aplicação Web oficial com a mesma conta Google.
          </p>
          <div style="margin-top:1.75rem;">
            ${renderDownloadCta()}
          </div>
          <div class="pending-note" style="margin-top:1.5rem;">
            <strong>Link de download oficial:</strong> ${ZUPPY_CONFIG.officialDownloadUrl ? `Disponível em ${ZUPPY_CONFIG.officialDownloadUrl}` : "[PENDENTE: A URL oficial de download (Google Play / APK assinado) ainda não foi publicada. Use o acesso Web oficial acima enquanto isso.]"}
          </div>
        </div>
        <div class="card reveal" style="text-align:center;padding:2rem;">
          <img src="assets/zuppy-logo.jpg" alt="Logotipo oficial do Zuppy" style="width:110px;height:110px;border-radius:28px;object-fit:cover;margin:0 auto 1.25rem;border:1px solid var(--blue-border);" />
          <h3>Zuppy para Android</h3>
          <p style="margin-top:0.4rem;">Versão atual: ${ZUPPY_CONFIG.version}</p>
          <p style="margin-top:0.6rem;font-size:0.88rem;">Login com Conta Google · Permissões mínimas · Sem rastreadores publicitários.</p>
          <div style="margin-top:1.35rem;display:flex;flex-direction:column;gap:0.65rem;">
            <a class="btn btn-primary full" ${appLinkAttrs()}>Entrar na Rede Social</a>
            <a class="btn btn-ghost full" href="#/funcionalidades">Conhecer funcionalidades</a>
          </div>
        </div>
      </div>
    </section>
  `
};

function currentRoute() {
  const hash = window.location.hash || "#/";
  const path = hash.replace(/^#/, "") || "/";
  return PAGES[path] ? path : "/";
}

function updateActiveLinks(route) {
  document.querySelectorAll("[data-route]").forEach(link => {
    link.classList.toggle("active", link.getAttribute("data-route") === route);
  });
}

function observeReveals() {
  const els = document.querySelectorAll(".reveal");
  if (!("IntersectionObserver" in window)) {
    els.forEach(el => el.classList.add("visible"));
    return;
  }
  const io = new IntersectionObserver(entries => {
    entries.forEach(entry => {
      if (entry.isIntersecting) {
        entry.target.classList.add("visible");
        io.unobserve(entry.target);
      }
    });
  }, { threshold: 0.12 });
  els.forEach(el => io.observe(el));
}

function render() {
  const route = currentRoute();
  const app = document.getElementById("app");
  if (!app) return;
  app.style.animation = "none";
  app.innerHTML = PAGES[route]();
  // Trigger reflow for smooth route fade animation
  void app.offsetWidth;
  app.style.animation = "";
  updateActiveLinks(route);
  window.scrollTo({ top: 0, behavior: "auto" });
  observeReveals();

  // Close mobile menu on navigate
  const drawer = document.getElementById("mobileDrawer");
  const menuBtn = document.getElementById("menuToggle");
  if (drawer && !drawer.hidden) {
    drawer.hidden = true;
    menuBtn?.setAttribute("aria-expanded", "false");
  }
}

function initTheme() {
  const saved = localStorage.getItem("zuppy_site_theme") || "dark";
  document.documentElement.setAttribute("data-theme", saved);
  const icon = document.getElementById("themeIcon");
  if (icon) icon.textContent = saved === "dark" ? "☀" : "☾";

  document.getElementById("themeToggle")?.addEventListener("click", () => {
    const current = document.documentElement.getAttribute("data-theme") === "dark" ? "dark" : "light";
    const next = current === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", next);
    localStorage.setItem("zuppy_site_theme", next);
    if (icon) icon.textContent = next === "dark" ? "☀" : "☾";
  });
}

function wireAppLinks() {
  ["headerLoginBtn", "headerSignupBtn", "mobileLoginBtn", "mobileSignupBtn", "footerLoginBtn", "footerSignupBtn"].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.setAttribute("href", ZUPPY_CONFIG.webAppUrl);
  });
  const copyright = document.getElementById("footerCopyright");
  if (copyright) copyright.textContent = ZUPPY_CONFIG.copyrightText;
}

function initMobileMenu() {
  const btn = document.getElementById("menuToggle");
  const drawer = document.getElementById("mobileDrawer");
  if (!btn || !drawer) return;
  btn.addEventListener("click", () => {
    const willOpen = drawer.hidden;
    drawer.hidden = !willOpen;
    btn.setAttribute("aria-expanded", String(willOpen));
  });
}

window.addEventListener("hashchange", render);
window.addEventListener("DOMContentLoaded", () => {
  initTheme();
  wireAppLinks();
  initMobileMenu();
  render();
});
