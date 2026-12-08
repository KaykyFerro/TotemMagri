<p align="center">
  <img src="docs/totem-magri-banner.svg" alt="Totem Magri — banner com a logo oficial do Clube de Tiro MAGRI" width="100%">
</p>
<p align="center"><sub><a href="docs/assets/magri-clube-logo.png">Logo oficial do Clube de Tiro MAGRI</a></sub></p>

<p align="center">
  <strong>Terminal Android para operação do Shooting House no Clube de Tiro MAGRI.</strong><br>
  Acesso ao sistema em uma interface dedicada, simplificada e preparada para uso em totem.
</p>

<p align="center">
  <a href="https://github.com/KaykyFerro/WebView-Totem-Magri/actions/workflows/android.yml">
    <img src="https://github.com/KaykyFerro/WebView-Totem-Magri/actions/workflows/android.yml/badge.svg?branch=main" alt="Android CI">
  </a>
  <img src="https://img.shields.io/badge/vers%C3%A3o-1.1.7-f5a623?style=flat&logo=android&logoColor=111827" alt="Versão 1.1.6">
  <img src="https://img.shields.io/badge/Android-6.0%2B-3DDC84?style=flat&logo=android&logoColor=white" alt="Android 6.0 ou superior">
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21">
  <img src="https://img.shields.io/badge/Gradle-8.9-02303A?style=flat&logo=gradle&logoColor=white" alt="Gradle 8.9">
</p>

<p align="center">
  <a href="https://github.com/KaykyFerro/WebView-Totem-Magri/actions/workflows/android.yml">⬇️ <strong>Baixar APK</strong></a>
  &nbsp; · &nbsp;
  <a href="https://github.com/KaykyFerro/WebView-Totem-Magri/tree/main">Código-fonte</a>
  &nbsp; · &nbsp;
  <a href="https://app.shootinghouse.com.br/login">Shooting House</a>
</p>

---

## O que é o Totem Magri?

O **Totem Magri** é um aplicativo Android desenvolvido para abrir o portal [Shooting House](https://app.shootinghouse.com.br/login) em uma WebView dedicada ao uso do clube.

A proposta é iniciar direto no sistema, ocupar a tela do dispositivo e simplificar a interface para a operação diária, sem alterar o site original utilizado em navegadores comuns.

## Recursos

| Recurso | Descrição |
|---|---|
| **Acesso direto** | Abre automaticamente a tela de login do Shooting House |
| **Login assistido** | Preenche o usuário e usa a senha configurada no primeiro acesso |
| **Credenciais protegidas** | Armazena a credencial criptografada com AES/GCM e chave do Android Keystore |
| **Modo totem** | Tela cheia, navegação imersiva e tela mantida ligada |
| **Interface simplificada** | Oculta a navegação superior e o botão “Imprimir Comprovante” dentro do app |
| **Operação da sessão** | Mantém os controles operacionais, incluindo o botão “Encerrar” |
| **Câmera e microfone** | Integra as solicitações de mídia da página com as permissões nativas do Android |
| **Arquivos e fotos** | Permite selecionar arquivos e capturar imagens quando o portal solicita anexos |
| **Localização** | Dá suporte às solicitações de geolocalização do portal |
| **Rotação de tela** | Aceita retrato e paisagem, acompanhando os sensores do dispositivo |
| **Identidade MAGRI** | Ícone e tela de abertura com a marca do clube |

## Interface do totem

O aplicativo aplica alguns ajustes visuais somente dentro da própria WebView:

- Oculta a barra superior de navegação do portal.
- Oculta o menu suspenso da conta quando aberto.
- Remove o botão **Imprimir Comprovante** das telas autenticadas.
- Preserva o botão **Encerrar**, os temporizadores, as abas e o conteúdo de operação.
- Reaplica os ajustes quando a página atualiza componentes ou quando a orientação muda.

Esses ajustes não modificam o portal para quem acessa pelo navegador normal.

## Instalação

1. Abra a página [GitHub Actions](https://github.com/KaykyFerro/WebView-Totem-Magri/actions/workflows/android.yml).
2. Entre na execução mais recente do workflow **Build Totem Magri APK**.
3. Na seção **Artifacts**, baixe **Totem-Magri-APK**.
4. Extraia o arquivo ZIP e instale `Totem-Magri.apk` no dispositivo Android.
5. Na primeira abertura, informe a senha da conta do totem e conclua as permissões solicitadas pelo Android.

> **Atenção:** o Android exige confirmação do usuário para permissões sensíveis. O aplicativo não consegue conceder câmera, microfone ou localização silenciosamente durante a instalação.

## Permissões do dispositivo

Na primeira utilização, o Totem Magri solicita as permissões necessárias para os recursos do portal:

| Permissão | Finalidade |
|---|---|
| **Câmera** | Captura de imagem solicitada pelo Shooting House |
| **Microfone** | Recursos de áudio solicitados pela página |
| **Localização** | Recursos de geolocalização do portal |

A WebView só concede câmera, microfone e localização a solicitações vindas do domínio HTTPS `shootinghouse.com.br` ou de seus subdomínios.

Para anexar documentos e imagens, o app utiliza o seletor de arquivos do Android e acesso temporário por FileProvider. Não solicita acesso irrestrito a todos os arquivos do aparelho.

Caso uma permissão seja negada, ela pode ser habilitada em:

**Configurações → Aplicativos → Totem Magri → Permissões**

## Login e segurança

- O usuário da conta do totem é sugerido na configuração inicial.
- A senha é informada uma vez no primeiro uso.
- As credenciais são criptografadas com AES/GCM.
- A chave de criptografia é mantida pelo Android Keystore.
- A senha não fica embutida no APK nem publicada no repositório.
- Recomenda-se utilizar uma conta exclusiva do totem, com permissões mínimas necessárias.

CAPTCHA, autenticação multifator ou alterações no formulário do Shooting House podem exigir autenticação manual ou ajustes no preenchimento automático.

## Rotação e modo de exibição

O aplicativo aceita orientação **retrato e paisagem**, incluindo rotação de 180 graus quando suportada pelo dispositivo.

A WebView permanece aberta durante a mudança de orientação, sem recarregar a página. A escala do portal permanece fixa em 100%, com zoom por gesto desativado e tamanho de texto travado em 100%. O viewport é reaplicado após a rotação para evitar que o conteúdo acumule ampliação ou redução.

## Compilação local

### Requisitos

- Android Studio
- JDK 17
- Android SDK Platform 35
- Gradle 8.9

### Gerar o APK

Clone o repositório:

```bash
git clone https://github.com/KaykyFerro/WebView-Totem-Magri.git
cd WebView-Totem-Magri
```

Gere o APK de depuração:

```bash
gradle --no-daemon assembleDebug
```

O arquivo será gerado em:

```
app/build/outputs/apk/debug/app-debug.apk
```

## Tecnologias

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Android_SDK-35-3DDC84?logo=android&logoColor=white" alt="Android SDK">
  <img src="https://img.shields.io/badge/Android_WebView-Native-4285F4?logo=googlechrome&logoColor=white" alt="Android WebView">
  <img src="https://img.shields.io/badge/Gradle-8.9-02303A?logo=gradle&logoColor=white" alt="Gradle">
  <img src="https://img.shields.io/badge/GitHub_Actions-CI-2088FF?logo=githubactions&logoColor=white" alt="GitHub Actions">
</p>

| Configuração | Valor |
|---|---|
| **Nome** | Totem Magri |
| **Application ID** | `br.com.magri.totem` |
| **Versão** | 1.1.6 |
| **Version Code** | 8 |
| **Min SDK** | 23 — Android 6.0 |
| **Target SDK** | 35 |
| **Compile SDK** | 35 |
| **Kotlin** | 2.0.21 |
| **Android Gradle Plugin** | 8.7.3 |
| **Gradle** | 8.9 |
| **JDK** | 17 |

## Avisos

- O comportamento de câmera, microfone e arquivos depende das permissões concedidas no dispositivo e dos recursos oferecidos pelo portal.
- Os seletores usados para simplificar a interface dependem da estrutura HTML do Shooting House e podem precisar de manutenção se o portal mudar.
- A compilação do APK não substitui o teste funcional no dispositivo que será utilizado como totem.

---

<p align="center">
  <strong>Totem Magri</strong><br>
  Clube de Tiro MAGRI · Araraquara — SP
</p>
