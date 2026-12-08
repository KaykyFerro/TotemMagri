# Totem Magri

Aplicativo Android em Kotlin para abrir o Shooting House em modo totem.

## Recursos
- Nome e ícone **Totem Magri**, usando a identidade visual do Clube MAGRI.
- Abre https://app.shootinghouse.com.br/login.
- Na primeira abertura, pede a senha da conta do totem uma única vez; o usuário já vem preenchido.
- Armazena as credenciais criptografadas com AES/GCM usando chave mantida pelo Android Keystore.
- Nas próximas aberturas, preenche e envia o formulário automaticamente.
- Tela imersiva, tela sempre ligada, cookies, JavaScript e armazenamento local.

## APK
O GitHub Actions gera um APK debug instalável em cada push na branch `main`. Baixe o artefato **Totem-Magri-APK** na execução mais recente do workflow **Build Totem Magri APK**.

## Observações
CAPTCHA, MFA, bloqueio de WebView ou mudanças nos campos do portal podem exigir autenticação manual ou ajuste do script. A senha não fica gravada no código-fonte nem embutida no APK; é configurada uma vez no aparelho.

## Projeto
- Application ID: `br.com.magri.totem`
- Min SDK: 23
- Target SDK: 35
- Kotlin: 2.0.21
- Android Gradle Plugin: 8.7.3
- Gradle: 8.9
- JDK: 17
