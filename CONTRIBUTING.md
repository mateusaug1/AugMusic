# Como contribuir com o WMusic

Obrigado pelo interesse em contribuir com o WMusic! Sugestões, correções
e melhorias são bem-vindas.

## Antes de começar

-   Confira as [Issues
    abertas](https://github.com/mateusaug1/AugMusic/issues).
-   Para mudanças maiores, abra uma Issue antes de começar para alinhar
    a proposta.
-   Mantenha cada Pull Request focado em uma alteração.

## Enviando uma contribuição

1.  Faça um fork do repositório.

2.  Clone seu fork:

    ``` bash
    git clone https://github.com/SEU-USUARIO/AugMusic.git
    cd AugMusic
    ```

3.  Crie uma branch:

    ``` bash
    git switch -c tipo/descricao-curta
    ```

4.  Faça suas alterações e teste o que foi modificado.

5.  Envie a branch para seu fork:

    ``` bash
    git push -u origin tipo/descricao-curta
    ```

6.  Abra um Pull Request para a branch `main` do repositório original.

## Nome das branches

Use nomes curtos e claros. Exemplos:

-   `feature/english-localization`
-   `fix/player-controls`
-   `docs/update-readme`
-   `refactor/library-screen`

## Mensagens de commit

Prefira mensagens objetivas:

-   `feat:` nova funcionalidade.
-   `fix:` correção.
-   `docs:` documentação.
-   `refactor:` reorganização interna.
-   `style:` formatação.
-   `test:` testes.

Exemplos:

``` text
feat: adiciona suporte ao idioma inglês
fix: corrige controles do player
docs: atualiza instruções de compilação
```

## Testes

Antes de abrir um Pull Request:

-   Verifique se o projeto compila.
-   Teste a funcionalidade alterada sempre que possível.
-   Confira se não houve regressões em outras áreas.
-   Informe o que foi testado e o que não foi possível testar.

Para compilar a versão Debug, com o ambiente Android configurado:

``` bash
./gradlew assembleDebug
```

## Pull Requests

Descreva no Pull Request:

-   O que mudou.
-   Por que a mudança é necessária.
-   Como foi testada.
-   Limitações ou pontos que precisam de atenção.

Inclua capturas de tela quando a alteração afetar a interface.

## Segurança e credenciais

Nunca envie ao repositório:

-   Chaves de API privadas.
-   Senhas ou tokens.
-   Arquivos de keystore (`.jks` ou `.keystore`).
-   Arquivos com credenciais codificadas em Base64.
-   Dados pessoais ou informações privadas.

Use os secrets do GitHub Actions para credenciais de compilação. Se
encontrar uma falha de segurança, não publique detalhes exploráveis em
uma Issue pública. Avise o mantenedor de forma privada.

## Compatibilidade e escopo

-   Preserve o funcionamento da reprodução local.
-   O modo Online da versão 130 utiliza o YouTube.
-   Não reintroduza integrações removidas sem discutir a proposta
    primeiro.
-   Evite dependências desnecessárias e confira as respectivas licenças.
-   Mantenha as alterações compatíveis com a estrutura e as versões
    utilizadas pelo projeto.

## Licença

Ao enviar uma contribuição, você concorda que ela será distribuída sob
os termos da licença do projeto, GNU General Public License v3.0
(GPL-3.0). Envie somente conteúdo que você criou ou tem autorização para
contribuir e licenciar nesses termos.

------------------------------------------------------------------------

Dúvidas e sugestões podem ser abertas em [GitHub
Issues](https://github.com/mateusaug1/AugMusic/issues).
