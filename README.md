# O que existe dentro do GBWhatsApp Pro v27.21

## Como usar o WhatsApp oficial e o GB limpo ao mesmo tempo

Os dois ficam no mesmo celular, com o mesmo número: o **oficial é o principal** e o **GB entra como aparelho conectado**, como o WhatsApp Web.

1. Deixe o WhatsApp oficial instalado e funcionando com o seu número.
2. Baixe o APK da v6 na aba [**Releases**](https://github.com/YuukiFST/gbwhatsapp-exposed/releases/latest) e instale. Se já usa a v3, a v4 ou a v5, instale por cima, sem desinstalar.
3. Abra o GB e aceite os termos. **Não digite seu número**: isso registraria o GB como principal e tiraria a conta do oficial.
4. No GB, toque nos três pontos e em **Conectar como dispositivo adicional** (o nome pode variar, como "dispositivo complementar"). Aparece um código QR.
5. No oficial, toque nos três pontos > **Dispositivos conectados** > **Conectar dispositivo** e escaneie o código. Como os dois apps estão no mesmo celular, fotografe a tela do GB com outro aparelho e escaneie a foto logo, porque o código expira.
6. Mantenha os dois apps abertos até as conversas terminarem de carregar.

**Para não precisar conectar de novo:**

- Abra o WhatsApp **oficial** pelo menos uma vez a cada 14 dias; sem isso, o WhatsApp desconecta o GB.
- Não desinstale o GB nem limpe os dados dele. Para atualizar, instale a versão nova por cima.
- No oficial, não remova o GB da lista de **Dispositivos conectados**. O limite é de quatro aparelhos.

O WhatsApp ainda pode desconectar o GB ou banir a conta, porque ele é um app não oficial.
Passos e prazo conforme a [ajuda oficial do WhatsApp](https://faq.whatsapp.com/1046791737425017/?cms_platform=android&locale=pt_BR).

## Sobre esta análise

Análise estática de um APK do GBWhatsApp, com tudo de ruim que encontramos nele e uma versão modificada sem essas partes.

**Resumo:** não achamos o spyware CanesSpy, o trojan Triada nem envio de mensagens ou contatos em segundo plano.
Isso não torna o app seguro: ele abre páginas web escondidas, envia propaganda em seu nome, copia a área privada do app para uma pasta compartilhada todo dia e usa uma assinatura que qualquer pessoa pode reproduzir.

> Os resultados vêm da leitura do código, sem executar o APK original, e valem só para o arquivo com SHA-256 `f63177f92164c94c8c08bfce8124c89ea4dab0b4c29a2b20d031cf076e0d65f8`, não para todo "GBWhatsApp".

## Tudo de ruim que encontramos

| # | Problema | Gravidade | Na versão limpa |
|---|---|---|---|
| 1 | Assinado com a chave de teste pública do Android | Crítica | Corrigido |
| 2 | Páginas web invisíveis | Alta | Removido |
| 3 | Backup diário automático e sem senha | Alta | Removido |
| 4 | Canal remoto do autor do mod e link de atualização desviado | Alta | Removido |
| 5 | Propaganda enviada em seu nome | Alta | Removido |
| 6 | Falsificação de identidade | Alta | **Continua** |
| 7 | Permissões ampliadas | Média | **Continua** |
| 8 | Telas e receptores abertos a outros apps | Média | Corrigido nos 12 identificados |
| 9 | Tradução envia o texto a terceiros | Média | **Continua**, só quando você usa |
| 10 | Telemetria | Média | Removidos os envios localizados |
| 11 | Defeitos que deixam o app lento | Desempenho | Corrigidos os principais |
| 12 | Rotina que apaga os dados do app | Alta | Removida |

### 1. Qualquer pessoa pode assinar uma "atualização" falsa

O app usa o `testkey` do Android, cuja chave privada é pública.
Se você instalar um APK malicioso assinado com ela, o Android o aceita como atualização e ele herda seus dados.

### 2. Páginas web invisíveis

Na primeira vez que você usa o botão de "texto grande", a função `FreeMem` ("liberar memória") cria duas páginas com JavaScript que nunca aparecem na tela.
Elas abrem endereços em `portalmod.xyz`, sem criptografia, e um deles está cifrado no código.
O servidor pode mandar o app se identificar como Safari em Windows.
O padrão é compatível com fraude de tráfego ou de anúncios; essa finalidade é inferência nossa.

### 3. Cópia diária da sua conta em uma pasta compartilhada

Sem perguntar, o mod compacta quase toda a área privada do app em um ZIP sem senha em `GBWhatsApp/GBBackups`.
Vão junto bancos de mensagens, configurações e credenciais.
Outros apps com acesso amplo a arquivos podem ler essa cópia.
Não encontramos envio desse arquivo pela internet.

### 4. Canal remoto do autor

Ao abrir a tela inicial, o app consulta servidores do autor, que veem no mínimo seu IP e o horário.
Um deles define o link de download da "atualização" e pode forçar o reinício do app.
Outro pode exibir imagens ou vídeos entre os status, embora estivesse sem conteúdo na data da análise.
O endereço da consulta de versão está escondido em Base64 triplo.

O mod também trocou o link "Atualizar o WhatsApp" do próprio WhatsApp pelo blog do autor, com o endereço cifrado.
Quem toca em atualizar é levado a baixar outro APK do mod.

### 5. Propaganda enviada em seu nome

Dois botões do menu flutuante da conversa preenchem uma mensagem pronta ("Eu uso GBWhatsApp...") e a enviam ao contato, sem confirmação.
Ela traz links para o blog e o Telegram do autor.
O botão "Bomb" faz isso 3 vezes por padrão.
O mod também abre sozinho uma janela de novidades com links promocionais.

### 6. Falsificação de identidade

O app finge ter a assinatura, o pacote e a loja de origem do WhatsApp oficial, inclusive no pedido de verificação de integridade do Google.
O WhatsApp declara que apps não oficiais violam seus termos, então **sua conta pode ser banida**.

### 7. Permissões ampliadas

Ausentes no WhatsApp oficial comparado:

| Permissão | O que permite |
|---|---|
| `MANAGE_EXTERNAL_STORAGE` | Acesso amplo aos arquivos do aparelho |
| `SYSTEM_ALERT_WINDOW` | Desenhar sobre outros apps |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Pedir para continuar ativo em segundo plano |
| `KILL_BACKGROUND_PROCESSES` | Encerrar processos de outros apps |
| `USE_EXACT_ALARM` | Criar alarmes exatos |

### 8. Componentes abertos a outros apps

As configurações do mod e os receptores de mensagens automáticas e de backup podem ser acionados por outros apps, sem exigir permissão.
Seis componentes do WhatsApp ficaram protegidos por permissões com o nome antigo, que este app não define.
Não testamos se isso é explorável.

### 9. Tradução

O texto que você manda traduzir vai para o Yandex ou o Google.

### 10. Telemetria

O mod tem envio de relatórios de falha.
O app também envia estatísticas de uso, eventos de análise e métricas de desempenho à Meta, código que vem do próprio WhatsApp.

### 11. Lentidão

| Causa | GB original | Versão limpa |
|---|---|---|
| Arquivos de código cobertos por um perfil de compilação válido | 0 de 17 | 17 de 17 |
| Funções que repetem a busca do mesmo ícone ou texto | 4 | 0 |
| Pontos do código que gravam em disco e travam a tela ao abrir uma conversa | 3 | 0 |
| Alarmes por dia, depois de ligar o celular, sem nenhuma mensagem agendada | 1.440 | 0 |
| Animações sem fim em cada mídia recebida e não baixada | 1 | 0 |

São contagens feitas no APK; o ganho em tempo, fluidez e bateria não foi medido.

### 12. Rotina que apaga os dados do app

Se o código do mod for adulterado de certas formas, uma armadilha apaga todos os dados do app 5 minutos depois, inclusive as conversas.
Ela não era acionada na v3, e na v4 foi desativada.

## O que parece espionagem, mas não é

- Ler mensagens apagadas e nomes de contatos: é o aviso de mensagem apagada, sem envio encontrado.
- Interceptar mídia de visualização única: é a função de rever e baixar.
- Acessar a área de transferência: é copiar legendas e textos de status.
- Trocar o identificador do Android: gera um valor aleatório no lugar do real.

## Versão limpa

| Versão | SHA-256 | Edições | Testada em aparelho |
|---|---|---|---|
| **v7** (em teste) | `ed5f27c6cfaf9cfcea9a89fa6cb3b8a01015915b01a27f117b621e88801be238` | 341 em 20 dos 20.004 arquivos ([lista](build/changes-v7.json)) | Sim, em um moto g54 com Android 15: instalada por cima da v6, abriu na tela principal dezenas de vezes sem falhas e sem perder dados; conversas, configurações e uso prolongado não testados |
| **v6** (atual) | `917bc07239a1712fff300fee89404b416426a727bf66496c44dabdaf7d56d6af` | 312 em 19 dos 20.004 arquivos ([lista](build/changes-v6.json)) | Sim, em um moto g54 com Android 15: instalada por cima da v5, abriu na tela principal sem falhas e sem pedir nova conexão; abertura medida; conversas e uso prolongado não testados |
| v5 | `c598fb929f8dff1b40036d89fa3d02a36324a360312b4bc3dcd0bf241959e972` | 174 em 18 dos 20.004 arquivos ([lista](build/changes-v5.json)) | Sim, em um moto g54 com Android 15: instalada por cima da v4, abriu na tela principal sem falhas e sem pedir nova conexão; ganho de desempenho, botão de limpeza e uso prolongado não testados |
| v4 | `4624b8875812eba389c049d9535e0ff38e7da2922ae290b3dd004ba571f95dc7` | 167 em 17 dos 20.004 arquivos ([lista](build/changes-v4.json)) | Sim, em um moto g54 com Android 15: instalada por cima da v3, abriu na tela principal sem falhas e sem pedir nova conexão; uso prolongado não testado |
| v3 | `6e7b2eb8a49dcd3112113795aa9310c64799ea51c02d0152fbc92e7c74b7646e` | 116 em 13 arquivos ([lista](build/changes-v3.json)) | Sim: moto g54, Android 15, cerca de 2 minutos de uso sem travar |

A v6, a v5, a v4 e a v3 estão na aba **Releases**. A v7 ainda não foi publicada.

O que a v7 muda:

- **Retirado a pedido do dono:** o menu flutuante das conversas (bomba de mensagens, coração, "obrigado" e texto grande) e os efeitos de emoji caindo e ao tocar. As opções desses efeitos continuam nas configurações, mas não fazem nada.
- **Bateria:** mesmo desligados, os efeitos de emoji redesenhavam uma camada invisível a cada 50 ms. O ganho não foi medido.
- **Conversas e listas:** saiu trabalho repetido a cada tecla, a cada linha que sai da lista e a cada redesenho da barra inferior. O ganho não foi medido.
- **Abertura do app:** a conexão da loja de temas e um banco de dados sem uso não são mais criados na partida. O tempo de abertura não mudou além da margem de erro: mediana de 675 ms na v6 e 646 ms na v7.
- **Loja de temas:** passa a se identificar de outra forma e pode ser recusada pelo servidor.

O que a v6 muda:

- **Abertura do app:** com o app fechado, a tela inicial passou de 697 para 662 ms (mediana, moto g54), cerca de 5% mais rápida. Nenhuma função foi retirada.
- **Abertura das conversas:** saiu trabalho que era feito e jogado fora a cada conversa. Esse ganho não foi medido.

O que a v5 muda:

- **Rolagem das mensagens:** cada mensagem que entrava na tela iniciava uma animação vazia, que atrapalhava o reaproveitamento dos balões.
- **Memória:** uma tela inicial antiga podia ficar presa, e o limite dos caches de imagem era o dobro do usado no app oficial.
- **Botão "Limpar cache"** (configurações do GB > Limpeza de resíduos): apaga o cache e os logs, sem tocar em conversas, mídias, backups ou conexão. Antes se chamava "Limpar registros" e apagava só os logs.

- **A v3 tem um defeito, corrigido na v4:** opções do GB por contato, como papel de parede e privacidade por conversa, podiam não reconhecer a conversa aberta.
- A v3, a v4, a v5, a v6 e a v7 têm a mesma assinatura: uma instala por cima da outra, sem perder dados, e isso permite voltar.
- Não instala por cima do GB original, porque a assinatura mudou. Salve suas conversas antes de desinstalar.
- O risco de banimento continua.
- O backup manual continua sem senha.

## Se você usa o GBWhatsApp

1. Salve o que precisa e registre seu número no WhatsApp oficial. É a opção mais segura.
2. Apague a pasta `GBBackups` do celular.
3. Revise "Aparelhos conectados" e ative a confirmação em duas etapas.
4. Não instale "atualizações" recebidas por link.

## Conteúdo

| Caminho | O que é |
|---|---|
| [`research/report/RELATORIO.md`](research/report/RELATORIO.md) | Relatório técnico, com limites e indicadores |
| [`GBWhatsApp-apresentacao.html`](GBWhatsApp-apresentacao.html) | Apresentação em 14 slides; baixe e abra no navegador |
| [`research/scripts/`](research/scripts) | Scripts de análise e de geração da versão limpa |
| [`research/evidence/`](research/evidence) | Endereços escondidos, diferenças de manifesto e perfil de compilação |
| [`build/`](build) | Lista exata de cada alteração |
| [`.perf/`](.perf) | Métricas de desempenho e controle de regressão |

O APK original e o código extraído não estão aqui.
Projeto independente, sem ligação com o WhatsApp, a Meta ou os autores do mod.
