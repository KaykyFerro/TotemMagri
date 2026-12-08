# Totem Magri

Aplicativo Android nativo em Kotlin para acessar o Shooting House em modo totem.

## Identidade visual
- Nome do aplicativo: **Totem Magri**.
- Ícone adaptativo com o emblema MAGRI reduzido dentro da área segura do Android.
- Ícone legado com margem em torno do emblema para evitar cortes nas bordas.
- Tela de abertura com máscara circular antisserrilhada, preservando a proporção original, removendo o fundo quadrado e deixando margem branca uniforme.
- A logo é exibida com a mesma largura e altura, sem esticar ou deformar.

## Orientação de tela
- O aplicativo aceita orientação retrato e paisagem.
- A orientação acompanha os sensores do aparelho, incluindo rotação de 180 graus (`fullSensor`).
- A WebView permanece aberta durante a mudança de orientação e reajusta o conteúdo sem recarregar a sessão.
- A tela inicial recalcula o tamanho da logo ao alternar entre retrato e paisagem.

## Interface simplificada do totem
- Oculta a barra de navegação superior do Shooting House dentro do aplicativo.
- Oculta o menu suspenso da conta, quando estiver aberto.
- Oculta o botão **Imprimir Comprovante** nas telas autenticadas.
- Mantém os controles operacionais da sessão, incluindo **Encerrar**, temporizadores e abas da página.
- Reaplica a ocultação quando a página atualiza partes do conteúdo e quando a tela gira.
- As alterações são locais à WebView do Totem Magri; o site acessado por navegadores normais não é modificado.

## Recursos do portal
- Abre automaticamente https://app.shootinghouse.com.br/login.
- Preenche o usuário da conta do totem; a senha é configurada uma única vez no primeiro uso.
- Guarda as credenciais criptografadas com AES/GCM e chave protegida pelo Android Keystore.
- Mantém a tela ligada e o portal dentro de uma WebView em tela cheia.
- Habilita JavaScript, cookies, armazenamento local, reprodução de mídia e geolocalização.
- Trata solicitações de câmera e microfone feitas pela página usando as permissões nativas do Android.
- Suporta seleção de arquivos e captura de imagem quando o formulário do site solicita anexos.

## Permissões Android
O aplicativo declara e solicita, no primeiro uso, câmera, microfone e localização. O Android apresenta as caixas de autorização do sistema; um APK comum não pode conceder silenciosamente permissões sensíveis. Se uma permissão for negada, habilite-a em **Configurações > Aplicativos > Totem Magri > Permissões**.

A WebView só aceita pedidos de câmera, microfone e localização originados do domínio HTTPS `shootinghouse.com.br` e seus subdomínios. Outros sites não recebem essas permissões.

Para anexos, o aplicativo usa o seletor de arquivos do Android e um compartilhamento temporário seguro via FileProvider. Não pede acesso irrestrito a todos os arquivos do aparelho, pois isso não é necessário para enviar documentos e imagens.

## Segurança e privacidade
- A senha não é embutida no APK nem publicada no repositório.
- A credencial é criptografada no aparelho pelo Android Keystore.
- As permissões são concedidas pelo Android e limitadas aos recursos solicitados pelo portal confiável.
- A conta utilizada deve ser exclusiva do totem e ter somente os acessos necessários.

## Gerar o APK
O GitHub Actions compila um APK debug instalável a cada push na branch `main`. Abra **Actions**, selecione a execução mais recente de **Build Totem Magri APK** e baixe o artefato **Totem-Magri-APK**.

## Dados técnicos
- Application ID: `br.com.magri.totem`
- Versão: 1.1.6 (versionCode 8)
- Min SDK: 23 (Android 6.0)
- Target SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- JDK: 17
