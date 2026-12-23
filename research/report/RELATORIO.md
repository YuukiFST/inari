# GBWhatsApp Pro v27.21: análise estática de segurança

Data: 2026-12-22. Auditoria da v3 e versão v4: 2026-12-23.

## Resumo

Esta amostra não contém os indicadores conhecidos do CanesSpy nem do Triada, e não encontramos envio de mensagens ou contatos em segundo plano, nem no código Java do modder nem nas 741 funções nativas recuperadas.
Isso não a torna segura.
Ela abre páginas web ocultas a partir de um botão da conversa, tem botões que enviam propaganda do mod em nome do usuário, copia diariamente a área privada do app para uma pasta compartilhada, mantém canais remotos do modder e usa uma assinatura que qualquer pessoa pode reproduzir.

O APK original não foi executado.
A v3 foi usada em um celular por cerca de 2 minutos; a v4, a v5 e a v6 foram instaladas por cima e abriram na tela principal sem falhas.
O que depende de comportamento em execução está em "Limites".

## Amostra

| Campo | Valor |
|---|---|
| Arquivo | `GBWhatsApp_Pro_v27.21.apk` (166.539.805 bytes) |
| Pacote | `com.gbwhatsapp` |
| Base declarada | WhatsApp 2.26.49.81 |
| MD5 | `e8bc27b0b5371c2fe6d3c92ee4634921` |
| SHA-1 | `49f04dabf6849233f9140cbaaf91940b776570a7` |
| SHA-256 | `f63177f92164c94c8c08bfce8124c89ea4dab0b4c29a2b20d031cf076e0d65f8` |
| Certificado (SHA-256) | `a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc` |

Origem: link do MediaFire, segundo o usuário; a URL não foi registrada.
Os resultados valem para este hash, não para todo APK chamado "GBWhatsApp".

Comparação: APK oficial baixado de whatsapp.com, versão 2.27.1.71, assinado pela WhatsApp LLC, SHA-256 `66967b0d9bf6a065c1f095d29fac5da1010feda81740db9578f0ea7e3c260892`.
As versões são diferentes, então parte das diferenças pode vir da própria Meta.

## Achados

### 1. Crítico: assinado com a chave de teste pública do Android

O certificado é idêntico ao `testkey` publicado no código-fonte do Android (mesma impressão digital e mesmo número de série).
A chave privada correspondente também é pública.
Qualquer pessoa pode produzir um APK que o Android aceita como atualização deste app, herdando os dados dele, desde que a vítima o instale.
O `versionCode` é 2147483647, o valor máximo, portanto a versão não ajuda a distinguir uma atualização legítima.

### 2. Alto: páginas invisíveis disparadas por um botão da conversa

O recurso de "texto grande" do menu flutuante aciona tráfego web oculto:

1. O layout `abu_saleh_fab_menu.xml` chama `Conversation.gotoToggleBigText`.
2. Este chama `TTR.BigText`, que na primeira utilização chama `FreeMem`.
3. Apesar do nome ("liberar memória"), `FreeMem` cria duas WebViews com JavaScript ligado que nunca são exibidas.
4. Elas abrem endereços em `http://portalmod.xyz/`, um deles cifrado no código.
5. O servidor pode mandar o app se identificar como Safari em Windows.

O padrão é compatível com fraude de tráfego ou de anúncios; a finalidade é inferência nossa.
A conexão é HTTP sem criptografia, então quem controla a rede ou o domínio decide qual página é executada.
Em 2026-12-22 o domínio respondia com um redirecionamento para `/lander`, típico de domínio estacionado: pode ter mudado ou vir a mudar de dono.

### 3. Alto: backup diário automático e sem criptografia

Na primeira execução, o mod agenda `FMBackupReceiver` para rodar todo dia, sem perguntar.
Ele compacta a pasta privada inteira do app, exceto `lib` e `emojipacks`, em um ZIP sem senha dentro de `GBWhatsApp/GBBackups`, no armazenamento compartilhado.
Isso inclui bancos de mensagens, preferências e credenciais guardadas nessa área.
Outros apps com acesso amplo a arquivos podem ler a cópia.
Não encontramos envio desse arquivo pela rede.

### 4. Alto: canal remoto de conteúdo e atualização

A abertura da tela inicial chama a verificação de atualização:

- Lê `ChangeLogGB.txt` no GitHub `Abu3Saleh/plus`, cujo endereço está em Base64 triplo. O link de download vem do servidor e abre no navegador.
- O servidor pode enviar um valor de validade que força o reinício do app.
- Consulta um blog do modder enviando o nome do pacote e a versão. Se a resposta for um JSON, o app baixa uma mídia e a exibe como novidade entre os status.

Hoje o blog devolve HTML comum, então o canal de mídia está inativo, mas pode ser ligado sem atualizar o app.
A cada consulta, os servidores recebem no mínimo o IP e o horário de uso.

### 5. Alto: falsificação de identidade

A classe `Masverification` substitui assinatura, nome do pacote e loja de origem em dezenas de pontos, inclusive na função que solicita o token de integridade do Google.
Isso serve para o app se passar pelo original e é um risco para a conta: o WhatsApp declara que apps não oficiais violam os termos de serviço.

### 6. Médio: permissões ampliadas

Presentes aqui e ausentes no APK oficial comparado:

| Permissão | Efeito |
|---|---|
| `MANAGE_EXTERNAL_STORAGE` | acesso amplo aos arquivos do aparelho |
| `SYSTEM_ALERT_WINDOW` | desenhar sobre outros apps |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | pedir para continuar ativo em segundo plano |
| `KILL_BACKGROUND_PROCESSES` | encerrar processos de outros apps |
| `USE_EXACT_ALARM` | alarmes exatos |

`RECEIVE_SMS` existe no oficial e não aparece nesta amostra.

### 7. Médio: componentes expostos a outros apps

As configurações do mod (`AllSettings`), o receptor de mensagens automáticas e o de backup são exportados sem exigir permissão no manifest.
Não testamos se isso é explorável.

### 8. Médio: tradução envia a mensagem a terceiros

Ao usar a tradução, o texto selecionado vai para Yandex ou Google.
É uma ação do usuário, mas tira o conteúdo da proteção de ponta a ponta.

### 9. Alto: propaganda enviada em nome do usuário

O menu flutuante da conversa (`abu_saleh_fab_menu.xml`) tem dois botões que enviam propaganda ao contato aberto, sem pedir confirmação:

- `Conversation.Abo_Saleh_Impress_Icon` preenche o campo de texto com `Abo_Saleh_Sends` e aciona o botão de enviar.
- A "bomba" (`com.mod.bomfab.bomb.AutoText`) faz o mesmo com `Abo_Saleh_Send`, 3 vezes por padrão, até o usuário trocar o texto.

As duas mensagens trazem um link para o blog do modder e outro para o canal dele no Telegram, e `Abo_Saleh_Send` é escrita em primeira pessoa ("Eu uso GBWhatsApp...").
Há um terceiro texto, `mesaj_sifreleme_bilgi`, que se apresenta como mensagem automática; não achamos código que o envie.
Um usuário relatou um convite do GB que, ao ser aceito, enviava vários links no chat.
Não encontramos nesta versão um diálogo de "sim" com esse efeito; os botões acima são o comportamento mais próximo.

O mod também abre sozinho uma janela de novidades com links promocionais na primeira execução e a cada atualização.

### 10. Alto: link "Atualizar o WhatsApp" desviado para o blog do modder

O mod alterou dois métodos da própria Meta, `LX/Nw4;->A02` e `->A03` (`classes12.dex`), que fornecem o endereço de atualização do WhatsApp.
No aplicativo oficial eles apontam para a Play Store e `whatsapp.com`.
No mod, devolvem uma página de `almobrmg-almohtref2019.blogspot.com`, escondida por uma cifra XOR.
O endereço é usado em mais de 30 pontos: versão expirada, chamadas, leitura de QR, migração, grupos e outros avisos de "atualize o WhatsApp".
Depende de toque e não envia dados, mas leva a vítima a instalar outro APK do mod, com assinatura que qualquer um reproduz.

### 11. Alto no original, inativo na v3: armadilha que apaga os dados do app

`TTR.ClearAppData` executa `pm clear` no próprio pacote.
`TTR.DoFireBlank` a agenda para 5 minutos depois, quando a checagem de um texto cifrado das páginas ocultas falha.
É uma proteção contra adulteração: quem editasse esses textos perderia as conversas.
Não testamos se o Android deixa o app executar esse comando.

### 12. Médio: componentes protegidos por permissões que o app não define

O mod renomeou as permissões `com.whatsapp.permission.*` para `com.gbwhatsapp.permission.*`, mas seis componentes de registro, migração e código de segurança ainda exigem o nome antigo.
Assim, outro app decide quem tem acesso: o WhatsApp oficial, se instalado, ou qualquer app que declare a permissão.

## Desempenho

Não achamos spyware nem minerador que explique a lentidão.
Parte dela vem de rotinas nocivas (páginas ocultas e backup diário), já removidas na v1.
O restante são defeitos de construção do mod:

| Causa | Original | v4 |
|---|---|---|
| Arquivos de código cobertos por um perfil de compilação válido | 0 de 17 | 17 de 17 |
| Métodos importantes que o Android pode compilar com antecedência pelo perfil do APK | 0 | 22.058 |
| O app instala esse perfil sem depender da Play Store | não | sim |
| Funções do mod que repetem a busca de ícones e textos pelo nome | 4 | 0 |
| Pontos do código que gravam em disco e travam a tela ao abrir uma conversa | 3 | 0 |
| Vezes por dia que o celular acorda, depois de ligado, por causa das mensagens agendadas, mesmo sem nenhuma | 1.440 | 0 |
| Animações sem fim em cada mídia recebida e não baixada visível | 1 | 0 |
| Campos estáticos que prendem a última conversa fechada na memória | 2 | 0 |
| Leituras de preferências na abertura cujo resultado era descartado | 1 | 0 |

O perfil diz ao Android quais partes do app compilar antes do uso.
O mod alterou o código e manteve o perfil antigo, que o Android descarta porque a soma de verificação não confere.
No WhatsApp oficial usado na comparação, 16 de 16 arquivos conferem.
Refizemos o perfil a partir do antigo: 21.651 métodos vieram dele e 422 são do mod.

O app só instalava o perfil a pedido da loja ou do ADB.
Na v3 ele faz isso na primeira abertura da tela inicial e após cada atualização.
A compilação ocorre depois, quando o Android faz a otimização em segundo plano, em geral com o celular parado e carregando.
Para forçar: `adb shell cmd package compile -m speed-profile -f com.gbwhatsapp`.

O alarme das mensagens agendadas era ligado a cada inicialização do celular.
Na v3 ele só passa a existir depois que a tela de mensagens agendadas é aberta, mas a partir daí voltava a cada inicialização, mesmo com a lista vazia.
Na v4 ele só volta se houver mensagem agendada.
Abrir a tela ainda liga o alarme até a próxima inicialização.

Os números são contagens feitas no APK.
Tempo de abertura, fluidez e bateria não foram medidos.
No celular, com a v3 em segundo plano, o app ocupava 159 MB de memória (PSS) e mais 32 MB em swap; não há medida da v4 nem do original para comparar.
Cerca de 1h30 depois de instalada, a v3 ainda estava em `status=verify`, ou seja, sem código compilado.
Isso é esperado antes da otimização em segundo plano; que o perfil foi instalado é a conclusão da leitura do código, ainda sem prova no aparelho.
O ganho tende a ser maior logo após instalar ou atualizar, pois com o uso o Android cria um perfil próprio.
As métricas e o controle de regressão estão em `.perf/`.

### v5: rolagem, memória e limpeza

Gerada em 2026-12-23, SHA-256 `c598fb929f8dff1b40036d89fa3d02a36324a360312b4bc3dcd0bf241959e972`, 174 edições em 18 arquivos (`build/changes-v5.json`).
Foi instalada por cima da v4 no moto g54 e abriu na tela principal sem falhas; o ganho abaixo é esperado pela leitura do código, não medido.

| Causa | v4 | v5 |
|---|---|---|
| Animação vazia de 300 ms em cada mensagem que entra na tela (`JazzyHelper`) | 1 | 0 |
| Item de menu estático que prende a tela inicial antiga (`yo.L`) | 1 | 0 |
| `largeHeap`, que dobra o limite de vários caches de imagem do WhatsApp (1/8 de `maxMemory()` cada) | sim | não, como no oficial |

Na animação vazia, o Android marca o balão como ocupado (`setHasTransientState`) e o `AbsListView` não o devolve à lista de reaproveitamento.
Quem escolhe uma animação de conversa continua com ela.

O botão "Limpar registros" virou "Limpar cache": apaga `getCacheDir()` e os logs, e mostra o tamanho somado.
A versão anterior ignorava o cache e contava só arquivos de log com 1 MB ou mais.

Medido no moto g54 com a v4: 7,7% dos quadros atrasados, contra 2,8% no oficial.
A comparação é indicativa: o uso foi diferente, e o processo do GB tinha começado antes da compilação do código.
Com o GB em segundo plano e nenhuma tela registrada no sistema, restavam 2 telas e 1.963 elementos na memória.
Não está provado que `yo.L` seja a única causa.

Não alterado: o mod desliga a limpeza diária do WhatsApp (`DAILY_CRON`), e o outro agendador do app não a substitui.
Religá-la traria de volta 68 tarefas da Meta, algumas de estatísticas.

### v6: abertura

Gerada em 2026-12-23, SHA-256 `917bc07239a1712fff300fee89404b416426a727bf66496c44dabdaf7d56d6af`, 312 edições em 19 arquivos (`build/changes-v6.json`).
Foi instalada por cima da v5 no moto g54, com os dados mantidos, e abriu na tela principal sem falhas.

| Abertura com o processo encerrado, até a tela inicial | v5 | v6 |
|---|---|---|
| Mediana | 697 ms (8 aberturas) | 662 ms (12 aberturas) |
| Menor e maior | 670 e 722 ms | 641 e 692 ms |

A primeira abertura da v5 (975 ms) ficou fora da mediana; com ela, a mediana é 705 ms.
As duas versões foram medidas em sequência, no mesmo aparelho, com `.perf/measure/launch_phone.sh` e o código compilado do mesmo modo (`speed-profile`).
A ordem não foi invertida, então parte da diferença pode vir do estado do aparelho.

| Onde | O que mudou |
|---|---|
| Perfil de compilação | 610 métodos e 206 classes da abertura que faltavam, porque os métodos inseridos pelo mod deslocaram as marcas |
| Layout da tela inicial | Saem a barra de outro estilo e 7 elementos de tamanho zero, que eram montados sem aparecer |
| Partida | Sai um arquivo de preferências gravado e nunca lido; fontes carregadas só quando usadas; 5 chamadas de canais de notificação viram 1 |
| Recursos | 120 buscas por nome, entre 93.546 nomes, viram códigos fixos (`fixed_ids.json`, conferido por `verify_ids.py`) |
| Tela inicial | O widget só é avisado quando existe um; o identificador de cada conversa é calculado uma vez |
| Conversa | O cliente de rede da tradução é criado só ao traduzir; a visualização rápida é montada só quando ligada; o botão de emoji é pintado uma vez |

O ganho ao abrir conversas não foi medido.

## Verificado e não encontrado

- Domínios, caminhos e comandos do CanesSpy e do Triada publicados pela Kaspersky.
- SDKs comuns de anúncios ou analytics (AppLovin, Unity Ads, AppsFlyer e outros), pelo nome das classes.
- Upload por POST no código Java do modder, exceto a tradução.
- Carregamento de DEX externo no código Java do modder.

Um coletor de falhas (ACRA) capaz de ler o IMEI está incluído, mas não achamos onde seja iniciado.
Há métodos para enviar SMS e instalar APK com root na biblioteca `TTR`; não achamos quem os chame.
Sobre a telemetria original da Meta: o mod já desvia o envio de logs de falha para `https://localhost`, mas mantém as estatísticas de uso (`w:stats`) e as métricas de desempenho (`wa_qpl_data`).
Essas duas também existem no aplicativo oficial.

## Falsos positivos descartados

O critério foi exigir coleta e envio no mesmo fluxo.

| Suspeita | Conclusão |
|---|---|
| `libstub.so` esconde servidores | As 741 funções foram recuperadas. Quatro usam rede, só com GET para consultar versão, e nenhuma tem chamador encontrado. Código adormecido. |
| `Smup1.start` na inicialização | Só guarda referências do contexto. A versão anterior deste relatório tratava isso como risco. |
| Funções que leem mensagens e contatos | Aviso de mensagem ou status apagado e formatação de balões. Sem envio. |
| Acesso à área de transferência | Copiar legenda e texto de status. |
| Páginas, perfis e contatos carregados pelo mod | Imagens locais ou mídia aberta por toque. Nenhuma saída de rede automática do mod resta na v3 nem na v4. |
| `libopustool.so` importa funções de rede | Vêm da ferramenta `opusrtp` do código aberto; o app só converte notas de voz locais. |
| "Convidar um amigo" | Textos e endereços iguais aos do WhatsApp oficial. |
| `getYoAndroidID` | Substitui o identificador real por um aleatório. |
| `libSecureComponent.so` com `ptrace` | Existe no APK oficial com o mesmo tamanho. |
| Detecção de adulteração | Confere datas do ZIP, nomes de assinatura e pacote; sem chamador encontrado. |

## Versão limpa

Arquivo atual: `build/GBWhatsApp_v27.21_limpo-v6.apk`, SHA-256 `917bc07239a1712fff300fee89404b416426a727bf66496c44dabdaf7d56d6af`.
São 312 edições em 19 dos 20.004 arquivos, além da nova assinatura, que é a mesma da v3.
Cerca de um quarto são textos de propaganda, apagados em todos os idiomas.
A lista exata, com o conteúdo antes e depois, está em `build/changes-v6.json`.
A v3 (SHA-256 `6e7b2eb8a49dcd3112113795aa9310c64799ea51c02d0152fbc92e7c74b7646e`) fica guardada para permitir retorno; a v1 e a v2, só como histórico.

Neutralizado: páginas ocultas, backup automático, atualização e avisos remotos, envio de falhas do mod, funções sem uso de SMS e instalação com root, e cinco componentes abertos a outros apps.
Neutralizado na v2: botão que envia propaganda no chat, texto padrão da "bomba", janela automática de novidades, convites para o Telegram, menu de download e as linhas de compartilhar, baixar e atualizar nas configurações do mod.
Também na v2: envio das estatísticas de uso e das métricas de desempenho da Meta.
Corrigido na v3: perfil de compilação, buscas repetidas e alarme na inicialização.
Neutralizado na v4: link de atualização desviado, links do autor no "Sobre" e nas demais telas, convite "compartilhar", páginas de novidades e créditos (só os links), armadilha que apaga os dados, leitores sem uso de localização, IMEI e log do sistema, e identificadores de conversa gravados no log.
Também na v4: envio de eventos de análise da Meta (Falco), coleta das métricas de desempenho, permissões dos seis componentes, widget fechado a outros apps e a permissão sem uso `KILL_BACKGROUND_PROCESSES`.
Mantido: funções do GB, backup manual (ainda sem senha), temas e tradução.
Não alterado: as demais permissões, a falsificação de identidade e o "Convidar um amigo" do próprio WhatsApp.
O servidor da Meta ainda vê o que é inerente ao serviço, como IP e horário de conexão, e pode notar a falta das estatísticas.

## Auditoria da v3

Nove frentes de análise e sete revisores independentes examinaram a v3; cada alteração da v4 passou por revisão e foi conferida de novo no bytecode.

### Regressões da v3, corrigidas na v4

- **Conversa aberta gravada no arquivo errado.** Para não travar a tela, a v3 passou a gravar o identificador da conversa com `abu9aleh/mas/utils/Prefs`, que usa `GBWhatsAppriv`; quem lê usa `WhatsAppriv`.
  Funções por contato, como papel de parede e privacidade, recebiam um valor vazio ou antigo.
  A v4 usa a classe equivalente que grava no arquivo certo, também sem travar.
- **Erro sem tratamento.** A v3 passou a usar uma função cujo tratador de erro chama um método que não existe; na v4 ele devolve "não encontrado".
- **Sobra do corte de métricas.** O envio foi cortado na v3, mas a coleta continuava gravando arquivos e reagendando uma tarefa inútil.

### Refutado ou descartado

| Proposta ou suspeita | Por que não entrou |
|---|---|
| Tarefas vazias ao abrir a tela inicial | Removê-las tiraria a resposta do botão "Verificar atualizações". |
| Banco aberto a cada mensagem recebida, por causa das respostas automáticas | É verdade, mas ocorre fora da thread da tela. As correções possíveis desligariam a função ou a fariam parar ao aplicar um tema. |
| Pular a segunda leitura de textos em cada `TextView` | Partes do app perderiam a tradução. |
| Trocar o alarme das agendadas por um que não acorda o celular | As mensagens atrasariam com a tela apagada. |
| Nenhum banco de dados é consultado na thread da tela | Falso: há uma consulta curta, uma vez por execução, ao montar o primeiro balão de texto. Mantida por ser pequena. |

### Inconclusivo

| Questão | O que falta |
|---|---|
| Cópia de 18 MB das bibliotecas no aparelho (`extractNativeLibs`) | A leitura do código indica que é seguro mudar, mas um erro impediria o app de abrir. Exige teste em aparelho. |
| Reação da biblioteca nativa aos cortes de estatística | O código está comprimido em `libs.so`. Falta desmontá-lo ou observar o tamanho dos arquivos em uso. |
| "Bomba" com texto vazio | Provavelmente não envia nada. Um backup de configurações do GB original pode trazer o texto antigo de volta. |
| Tarefas diárias de manutenção do WhatsApp | O mod desliga um alarme delas; há outro caminho, mas não confirmamos se cobre todas. |

Mudanças que dependem do usuário: retirar o acesso amplo a arquivos (quebra restauração de backup, temas e divisor de status) e a janela flutuante (o aviso vira um comum).

## Limites

- Nenhum tráfego real foi observado.
- A v3 foi testada em um moto g54 com Android 15, como aparelho conectado: abriu e navegou por cerca de 2 minutos sem travar. A v4 foi instalada por cima da v3 no mesmo aparelho: os dados foram mantidos e o app abriu na tela principal sem falhas e sem pedir nova conexão. As telas e funções alteradas na v4 e o uso prolongado ainda não foram testados.
- A v5 foi instalada por cima da v4 no mesmo aparelho: os dados foram mantidos e o app abriu na tela principal sem falhas e sem pedir nova conexão. O ganho de desempenho, o botão de limpeza e o uso prolongado ainda não foram testados.
- A v6 foi instalada por cima da v5 no mesmo aparelho, com os dados mantidos e sem falhas na abertura. A abertura de conversas e o uso prolongado ainda não foram testados.
- O perfil e o verificador de registradores não substituem o verificador do Android, que só roda no aparelho.
- A ausência de chamadores foi verificada de forma estática; reflexão poderia escapar.
- O código misturado às classes da Meta foi verificado só nos pontos de chamada ao mod.
- Outra cópia com o mesmo nome pode ser diferente.

## Indicadores

```
portalmod.xyz
upfileapp.9aleh.com
app.9aleh.com
9aleh.com
masmods.com
watsbplus.com
almobrmg-almohtref2019.blogspot.com
tranggaken.wordpress.com
raw.githubusercontent.com/Abu3Saleh/plus/
```

São domínios ligados ao mod, não necessariamente maliciosos.

## Recomendações

1. Não instale. Se já usa, exporte o que precisar, desinstale e registre o número no WhatsApp oficial.
2. Depois da troca, revise "Aparelhos conectados" e ative a confirmação em duas etapas.
3. Nunca instale uma "atualização" deste app: a assinatura não prova quem a fez.

## Como reproduzir

Ferramentas: REA 7.0.0, jadx 1.5.7 e Apktool 3.0.3.

```
rea inspect-apk-signature <apk>
python -I scripts/dexscan2.py <apk> evidence/dex
python -I scripts/decode_hidden.py evidence/mod-src/sources
python -I scripts/xref.py <apk> Lcom/mod/
python -I scripts/manifest_diff.py evidence/official/AndroidManifest.xml evidence/decoded/AndroidManifest.xml
python -I scripts/profile_check.py <apk>
python -I scripts/verify_registers.py <original.apk> <limpo.apk>
```

Toda mudança em DEX invalida o perfil. Para gerar uma versão: rode `clean_apk.py` sem perfil, crie o perfil desse APK com `profgen bin evidence/perf/rules.txt` e rode `clean_apk.py` de novo com a pasta do perfil.

## Referências

- Kaspersky, CanesSpy: https://securelist.com/spyware-whatsapp-mod/110984/
- Kaspersky, Triada: https://securelist.com/triada-trojan-in-whatsapp-mod/103679/
- WhatsApp, apps não oficiais: https://faq.whatsapp.com/1217634902127718
