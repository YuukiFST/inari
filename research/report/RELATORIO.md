# GBWhatsApp Pro v27.21: análise estática de segurança

Data: 2026-12-22.
Status: rascunho para revisão, ainda não publicado.

## Resumo

Esta amostra não contém os indicadores conhecidos do CanesSpy nem do Triada, e não encontramos envio de mensagens ou contatos em segundo plano, nem no código Java do modder nem nas 741 funções nativas recuperadas.
Isso não a torna segura.
Ela abre páginas web ocultas a partir de um botão da conversa, tem botões que enviam propaganda do mod em nome do usuário, copia diariamente a área privada do app para uma pasta compartilhada, mantém canais remotos do modder e usa uma assinatura que qualquer pessoa pode reproduzir.

O APK não foi executado.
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

## Desempenho

Não achamos spyware nem minerador que explique a lentidão.
Parte dela vem de rotinas nocivas (páginas ocultas e backup diário), já removidas na v1.
O restante são defeitos de construção do mod:

| Causa | Original | v3 |
|---|---|---|
| Arquivos de código cobertos por um perfil de compilação válido | 0 de 17 | 17 de 17 |
| Métodos importantes que o Android pode compilar com antecedência pelo perfil do APK | 0 | 22.058 |
| O app instala esse perfil sem depender da Play Store | não | sim |
| Funções do mod que repetem a busca de ícones e textos pelo nome | 4 | 0 |
| Gravações em disco que travam a tela, por chamada, ao abrir uma conversa | 2 | 0 |
| Vezes por dia que o celular acorda por causa das mensagens agendadas, mesmo sem nenhuma | 1.440 | 0 |

O perfil diz ao Android quais partes do app compilar antes do uso.
O mod alterou o código e manteve o perfil antigo, que o Android descarta porque a soma de verificação não confere.
No WhatsApp oficial usado na comparação, 16 de 16 arquivos conferem.
Refizemos o perfil a partir do antigo: 21.651 métodos vieram dele e 422 são do mod.

O app só instalava o perfil a pedido da loja ou do ADB.
Na v3 ele faz isso na primeira abertura da tela inicial e após cada atualização.
A compilação ocorre depois, quando o Android faz a otimização em segundo plano, em geral com o celular parado e carregando.
Para forçar: `adb shell cmd package compile -m speed-profile -f com.gbwhatsapp`.

O alarme das mensagens agendadas era ligado a cada inicialização do celular.
Na v3 ele só passa a existir depois que a tela de mensagens agendadas é aberta.

Os números são contagens feitas no APK.
Tempo de abertura, fluidez, memória e bateria não foram medidos, porque o app não foi executado.
O ganho tende a ser maior logo após instalar ou atualizar, pois com o uso o Android cria um perfil próprio.
As métricas e o controle de regressão estão em `.perf/`.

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
| `getYoAndroidID` | Substitui o identificador real por um aleatório. |
| `libSecureComponent.so` com `ptrace` | Existe no APK oficial com o mesmo tamanho. |
| Detecção de adulteração | Confere datas do ZIP, nomes de assinatura e pacote; sem chamador encontrado. |

## Versão limpa

Arquivo atual: `build/GBWhatsApp_v27.21_limpo-v3.apk`, SHA-256 `6e7b2eb8a49dcd3112113795aa9310c64799ea51c02d0152fbc92e7c74b7646e`.
São 116 edições em 13 dos 20.004 arquivos, além da nova assinatura.
Mais da metade são os textos de propaganda, apagados em todos os idiomas.
A lista exata, com o conteúdo antes e depois, está em `build/changes-v3.json`.
A v1 e a v2 ficam só como histórico.

Neutralizado: páginas ocultas, backup automático, atualização e avisos remotos, envio de falhas do mod, funções sem uso de SMS e instalação com root, e cinco componentes abertos a outros apps.
Neutralizado na v2: botão que envia propaganda no chat, texto padrão da "bomba", janela automática de novidades, convites para o Telegram, menu de download e as linhas de compartilhar, baixar e atualizar nas configurações do mod.
Também na v2: envio das estatísticas de uso e das métricas de desempenho da Meta.
Corrigido na v3: os problemas da seção "Desempenho".
Mantido: funções do GB, backup manual (ainda sem senha), temas e tradução.
Não alterado: permissões, falsificação de identidade, links manuais na tela "Sobre" e o "Convidar um amigo" do próprio WhatsApp.
O servidor da Meta ainda vê o que é inerente ao serviço, como IP e horário de conexão, e pode notar a falta das estatísticas.

## Limites

- Sem execução: nenhum tráfego real foi observado, e a versão limpa ainda não foi testada em um aparelho.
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
```

## Referências

- Kaspersky, CanesSpy: https://securelist.com/spyware-whatsapp-mod/110984/
- Kaspersky, Triada: https://securelist.com/triada-trojan-in-whatsapp-mod/103679/
- WhatsApp, apps não oficiais: https://faq.whatsapp.com/1217634902127718
