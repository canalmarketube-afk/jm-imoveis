# App Leads Imóveis (Android)

App de celular do sistema **Leads Imóveis** (Base44). Usa a mesma conta do sistema do computador.

## O que tem na versão 1
- Entrar com a conta do sistema (abre o site no navegador; depois de entrar, toque em "Voltar para o app").
- O sistema inteiro dentro do app: funil, leads, notificações, fila de envios, campanhas, regiões e propostas, configurações.
- **Notificações no celular** (de 15 em 15 minutos e sempre que o app é aberto): "Fulano ainda não respondeu", "Fulano precisa de uma oportunidade", "Fulano compareceu à visita?".
- **Botões na própria notificação**: Cutucar agora, Enviar oportunidade, Compareceu, Não compareceu e Ignorar. A ordem vai para o sistema e o robô do Windows envia pelo WhatsApp.
- Aviso resolvido no computador some do celular sozinho.
- Links do WhatsApp abrem o WhatsApp; anexar imagem/PDF da proposta funciona pelo celular.

## Como baixar
1. No GitHub, abra **Releases** (lado direito da página do repositório).
2. Baixe o arquivo **LeadsImoveis-vNN.apk** da versão mais nova e instale no celular.

O APK é montado quando o código do app muda ou quando for pedido: **Actions → Montar APK → Run workflow**.
A versão nova instala por cima da antiga, sem precisar entrar de novo.

## Como instalar
1. Toque no arquivo **.apk**. Se pedir, permita "instalar apps desta fonte" e toque em **Instalar**.
2. Se o Play Protect avisar, toque em **Mais detalhes → Instalar mesmo assim**.
3. Ao abrir, permita as **notificações**.

## Como funciona por dentro
- `MainActivity.kt`: abre o sistema (`https://leads-imoveis-8590c6c8.base44.app`) dentro do app e recebe o login (`leadsimoveis://login`).
- `NotificacoesWorker.kt`: busca os avisos abertos em `/api/app-celular/notificacoes` e mostra no Android.
- `AcaoReceiver.kt`: botões da notificação, enviados para `/api/app-celular/acao`.
- No sistema (Base44) existe a página `/app-login`, que devolve a sessão para o app depois do login.
