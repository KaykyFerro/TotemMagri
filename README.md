# Totem Magri

Aplicativo Android nativo em Kotlin que abre o sistema Shooting House em modo totem.

## Funcionalidades
- Nome de exibição: **Totem Magri**
- WebView em tela cheia e modo imersivo
- Mantém a tela ligada enquanto o aplicativo está aberto
- JavaScript, cookies e armazenamento local para compatibilidade com o portal
- Preenchimento automático da conta de totem na tela de login
- Identidade visual do Clube de Tiro MAGRI

## Segurança da conta
O projeto inclui credenciais de uma conta dedicada ao totem para preencher o formulário. Credenciais embutidas em APKs podem ser extraídas por quem tiver o arquivo. Use somente uma conta restrita, sem permissões administrativas e sem reutilizar senha pessoal. Para produção, prefira SSO ou token temporário emitido por um backend do clube.

O preenchimento automático procura campos de usuário/e-mail/login e senha no formulário. CAPTCHA, autenticação multifator, passkeys, bloqueio de navegadores incorporados ou mudanças no portal podem impedir a conclusão automática do login.

## Compilar
1. Abra o projeto no Android Studio.
2. Configure JDK 17.
3. Aguarde a sincronização do Gradle.
4. Selecione **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

APK debug: `app/build/outputs/apk/debug/app-debug.apk`.

## Configuração
- Application ID: `br.com.magri.totem`
- Min SDK: 23 (Android 6.0)
- Target SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
