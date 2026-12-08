# Totem Magri

Aplicativo Android nativo em Kotlin para abrir o portal Shooting House em modo totem.

## Funcionalidades
- Nome exibido no Android: **Totem Magri**
- WebView em tela cheia e modo imersivo
- Mantém a tela ligada
- JavaScript, cookies e armazenamento local habilitados
- Preenche e tenta enviar automaticamente o formulário de login da conta dedicada ao totem
- Ícone do aplicativo com a identidade visual do Clube de Tiro MAGRI

## Conta e segurança
A conta do totem está configurada no código para preencher o formulário. **Qualquer credencial embutida em um APK pode ser extraída.** Use apenas uma conta dedicada, com privilégios mínimos e sem acesso administrativo. Para produção, a opção recomendada é autenticação intermediada por backend/SSO, sem senha fixa no aplicativo.

O script reconhece campos usuais de usuário/e-mail/login e senha. CAPTCHA, MFA, passkeys, bloqueio de navegadores incorporados ou alterações do HTML do portal podem impedir o login automático. Nesses casos, o próprio portal continuará visível para autenticação manual.

## Compilar
1. Abra o projeto no Android Studio.
2. Use JDK 17.
3. Aguarde a sincronização do Gradle.
4. Selecione **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

## Dados do projeto
- Application ID: `br.com.magri.totem`
- Min SDK: 23 (Android 6.0)
- Target SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
- URL inicial: https://app.shootinghouse.com.br/login
