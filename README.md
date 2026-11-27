# HeFishing

Sistema para gerenciamento de produtos de uma loja de artigos de pesca. O projeto foi desenvolvido como atividade acadêmica durante o curso de Sistemas de Informação, utilizando Java e Spring Boot.

Durante o desenvolvimento foram aplicados os conteúdos das aulas do curso SuporteOS 2026, passando desde a configuração do ambiente até a criação de uma API REST com banco de dados.

---

## Sobre o projeto

O HeFishing permite cadastrar, consultar, alterar e excluir produtos e grupos de produtos, cadastrar fornecedores, movimentar o estoque e registrar vendas para clientes atendidos por colaboradores.

Nos produtos são controladas informações como:

* código de barras;
* descrição;
* quantidade em estoque;
* valor unitário;
* estoque mínimo;
* grupo do produto;
* fornecedor;
* status;
* valor total em estoque.

O projeto foi desenvolvido seguindo as etapas das Aulas 00 a 17.

## Andamento das aulas

| Aula | Conteúdo                              | Status    |
| ---- | ------------------------------------- | --------- |
| 00   | Git e GitHub                          | Concluída |
| 01   | Java e Maven                          | Concluída |
| 02   | Projeto Spring Boot                   | Concluída |
| 03   | Modelagem do domínio                  | Concluída |
| 04   | JPA, PostgreSQL e Liquibase           | Concluída |
| 05   | Repositories, Services e Transactions | Concluída |
| 06   | Evolução do modelo e Liquibase Diff   | Concluída |
| 07   | API REST, DTOs, Mappers e erros       | Concluída |
| 08   | CRUD completo, estoque e paginação    | Concluída |
| 09   | Documentação da API com OpenAPI       | Concluída |
| 10   | Pessoas, colaboradores e vendas       | Concluída |
| 11   | Concorrência de estoque e locking     | Concluída |
| 12   | Autenticação com Spring Security      | Concluída |
| 13   | JWT e Bearer Token                    | Concluída |
| 14   | Autorização por perfis                | Concluída |
| 15   | Testes e cobertura com JaCoCo         | Concluída |
| 16   | Refresh token e ciclo da sessão       | Concluída |
| 17   | Auditoria e proteção do login         | Concluída |

---

## Aula 08

A Aula 08 completou as operações de grupos e produtos:

* alteração com `PUT`, sem permitir mudar código de barras, saldo, data de cadastro e status;
* ativação e inativação pela rota de status;
* entrada e saída de estoque com `POST`, sem permitir saldo negativo;
* exclusão com `DELETE`, bloqueada para grupos que ainda possuem produtos;
* pesquisa com filtros combináveis usando `Specification`;
* paginação e ordenação com `Pageable`, com tamanho máximo de 100 itens;
* índice único no banco para o nome do grupo, sem diferenciar maiúsculas.

As listagens de grupos e produtos deixaram de retornar uma lista e passaram a retornar uma página.

---

## Aula 09

A Aula 09 documentou a API com OpenAPI, usando o `springdoc-openapi`:

* geração automática do contrato a partir dos controllers e DTOs;
* identificação da API com título, descrição e versão na classe `OpenApiConfig`;
* operações organizadas por recurso com `@Tag`;
* intenção, parâmetros e respostas de sucesso e erro de cada operação com `@Operation`, `@Parameter` e `@ApiResponse`;
* descrições e exemplos nos DTOs e em `ApiError` com `@Schema`;
* documentação desabilitada no profile `prod`;
* teste automatizado que verifica o contrato publicado.

Endereços com a aplicação em execução:

```text
http://localhost:8080/v3/api-docs
http://localhost:8080/v3/api-docs.yaml
http://localhost:8080/swagger-ui.html
```

---

## Aula 10

A Aula 10 evoluiu o domínio para registrar quem compra, quem vende e o que foi vendido:

* `Pessoa` guarda nome, e-mail, CPF, data de cadastro e status;
* `Cliente` e `Colaborador` são papéis que referenciam uma pessoa por composição, sem herança, e a mesma pessoa pode ter os dois;
* o colaborador possui matrícula única, função (`VENDEDOR`, `ESTOQUISTA`, `GERENTE` ou `ADMINISTRATIVO`) e data de admissão, e apenas vendedor e gerente podem vender;
* `Venda` e `ItemVenda` formam a venda com itens, e cada item guarda o preço do produto no momento da inclusão;
* o total da venda é calculado a partir dos itens, sem coluna própria no banco;
* a venda começa `ABERTA` e só aceita inclusão e remoção de itens, finalização ou cancelamento nesse estado;
* ao finalizar, o estoque de todos os itens é baixado na mesma transação, e a falha em qualquer item desfaz as baixas anteriores;
* `DocumentoFiscal` valida os dígitos verificadores de CPF e CNPJ, usado no domínio e nas anotações `@CpfValido` e `@CnpjValido` dos DTOs;
* produtos que já foram vendidos não podem ser excluídos;
* novo changelog `005-pessoas-clientes-vendas.yaml`, com chaves, unicidade e restrições `CHECK`;
* estados inválidos da venda retornam 400 pelo tratamento de erros.

O modelo ainda não possui login, senha ou perfis de acesso.

---

## Aula 11

A Aula 11 protegeu o saldo de estoque contra requisições simultâneas:

* uma transação atômica ainda pode sofrer atualização perdida: duas vendas que leem o mesmo saldo antes de gravar podem vender mais do que existe;
* o nível de isolamento continua o padrão do PostgreSQL, `READ COMMITTED`;
* a finalização da venda, a entrada e a saída manual de estoque recarregam o produto com `PESSIMISTIC_WRITE` pelo `EntityManager`, que no PostgreSQL equivale a `SELECT ... FOR UPDATE`;
* a segunda transação aguarda o commit da primeira e confere o saldo já atualizado;
* os itens da venda são bloqueados em ordem crescente do identificador do produto, para evitar deadlock entre vendas com os mesmos produtos;
* listagens, pesquisas, consulta de produto e inclusão de itens continuam sem bloqueio;
* teste com duas threads finaliza duas vendas de 4 unidades sobre um saldo de 5: uma venda fica `FINALIZADA`, a outra continua `ABERTA` com saldo insuficiente e o saldo final é 1;
* as descrições OpenAPI de finalização, entrada e saída passaram a informar o bloqueio;
* não há novo changelog, porque a aula alterou o comportamento transacional e não o schema.

Não foi implementada nova tentativa automática nem bloqueio otimista com `@Version`.

---

## Aula 12

A Aula 12 passou a exigir identificação para usar a API:

* `ContaAcesso` guarda login, hash da senha, status (`ATIVA` ou `BLOQUEADA`) e perfis (`OPERADOR` ou `ADMINISTRADOR`), e fica separada de `Pessoa`, `Cliente` e `Colaborador`, porque função profissional não é permissão de acesso;
* cada pessoa possui no máximo uma conta, e o login é único sem diferenciar maiúsculas e minúsculas;
* a senha é guardada somente como hash BCrypt, gerado pelo `DelegatingPasswordEncoder` com o prefixo `{bcrypt}`, e nunca aparece em resposta;
* a senha deve ter de 12 a 72 caracteres, e o serviço também confere o limite de 72 bytes em UTF-8 do BCrypt;
* a conta nova recebe sempre o perfil `OPERADOR`, e o cadastro não aceita perfis;
* `ContaAcessoUserDetailsService` carrega a conta no banco, e conta bloqueada ou pessoa inativa não autentica;
* `SecurityConfig` define uma cadeia stateless com HTTP Basic e CSRF desabilitado, já que não há cookie de autenticação;
* ficam públicos o health check, o OpenAPI, o Swagger UI, `POST /api/pessoas` e `POST /api/contas-acesso`, e as demais rotas retornam 401 sem credencial;
* o cadastro público de pessoa e conta serve apenas para criar a primeira conta e é uma simplificação das aulas;
* o OpenAPI passou a anunciar o esquema `basicAuth`, e as rotas públicas ficam sem exigência de segurança no contrato;
* novo changelog `006-contas-acesso.yaml`, com chaves, índice único do login e restrições `CHECK`;
* os testes de controller continuam isolados dos filtros, e `ContaAcessoSecurityTest` valida a segurança com os filtros ativos.

HTTP Basic envia a credencial em toda requisição e só deve ser usado com HTTPS. Ainda não existem JWT, diferença entre os perfis, limite de tentativas nem auditoria.

---

## Aula 13

A Aula 13 trocou o HTTP Basic por Bearer Token, para que a senha seja enviada apenas no login:

* `POST /api/autenticacao/login` valida login e senha e devolve um JWT com validade de 30 minutos;
* o login reutiliza o `AuthenticationManager`, que usa o `ContaAcessoUserDetailsService` e o `PasswordEncoder` da Aula 12, e login inexistente, senha errada, conta bloqueada e pessoa inativa recebem a mesma resposta 401 no formato `ApiError`;
* o token é assinado com HS256 e leva `iss`, `sub` com o login, `iat`, `exp`, `jti` e o claim `perfis`, que vem da conta autenticada e nunca do JSON enviado, e a senha nunca entra no token;
* a chave vem da variável `JWT_SECRET`, em Base64 e com pelo menos 32 bytes, e pode ser gerada com `openssl rand -base64 32`;
* `JwtProperties` concentra emissor, duração (`PT30M`) e chave, e `JwtConfig` cria a chave, o `JwtEncoder` e o `JwtDecoder`, que aceita só HS256 e confere assinatura, emissor e validade;
* `SecurityConfig` passou a usar `oauth2ResourceServer` com JWT, sem filtro manual, e o Basic deixou de liberar as rotas;
* `POST /api/autenticacao/login` ficou público, junto com os demais itens públicos da Aula 12;
* token alterado, malformado, expirado, de outro emissor ou assinado com outra chave retorna 401;
* o OpenAPI passou a anunciar o esquema `bearerAuth` com formato JWT;
* o profile `test` usa uma chave fixa só para os testes, e o `.env.example` traz apenas um valor de orientação;
* o profile `schema-reference` recebeu uma chave descartável e `SecurityConfig` passou a usar `@EnableWebSecurity`, para a aplicação sem servidor web continuar iniciando.

O token expira em 30 minutos contados da emissão, usado ou não. Bloquear a conta impede novos logins, mas um token já emitido continua válido até expirar, porque o servidor não guarda sessão nem lista de revogação. Também não existem refresh token, logout nem autorização por perfil.

---

## Aula 14

A Aula 14 passou a usar os perfis para decidir quem pode executar cada operação:

* o claim `perfis` do JWT é convertido em authorities `ROLE_OPERADOR` e `ROLE_ADMINISTRADOR` por um `JwtAuthenticationConverter`, e o prefixo `ROLE_` fica só na infraestrutura, fora do enum e do token;
* `SecurityConfig` habilitou `@EnableMethodSecurity` e passou a organizar as regras da mais específica para a mais geral, terminando em `denyAll()`:
  * públicos: health check, OpenAPI, Swagger UI e `POST /api/autenticacao/login`;
  * `ADMINISTRADOR`: criar conta, alterar perfis, alterar status da conta e qualquer `DELETE` em `/api/**`;
  * `OPERADOR` ou `ADMINISTRADOR`: as demais rotas de `/api/**`, incluindo a consulta e a troca da própria senha;
  * qualquer outra rota é negada;
* o cadastro público de `POST /api/pessoas` e `POST /api/contas-acesso` foi fechado, e as duas rotas passaram a exigir token;
* `ContaAcessoService` protege cadastro, alteração de perfis e alteração de status com `@PreAuthorize("hasRole('ADMINISTRADOR')")`, além da regra na cadeia HTTP;
* novos endpoints `PUT /api/contas-acesso/{id}/perfis` e `PUT /api/contas-acesso/{id}/status`, com os DTOs `PerfisContaAcessoRequest` e `StatusContaAcessoRequest`;
* `ContaAcesso` ganhou `substituirPerfis`, `concederPerfil` e `possuiPerfil`, e a conta nunca fica sem perfil;
* o administrador não remove o próprio perfil administrativo, não bloqueia a própria conta e o último administrador ativo não pode ser bloqueado nem perder o perfil, e essas violações retornam 400;
* sem token a resposta é 401, e com token de perfil insuficiente a resposta é 403;
* o primeiro administrador é criado pelo `AdministradorInicialRunner`, que só existe quando `INITIAL_ADMIN_ENABLED=true`, e o `AdministradorInicialService` não cria outra conta se já existir administrador ativo;
* as variáveis `INITIAL_ADMIN_*` vêm do `.env`, o `.env.example` traz apenas valores vazios e a senha nunca é versionada;
* não há novo changelog, porque o perfil e o status da conta já existiam desde a Aula 12;
* o OpenAPI passou a descrever as rotas administrativas e deixou de marcar as rotas de pessoa e conta como públicas.

Depois de alterar os perfis de uma conta, o token antigo continua com os perfis anteriores. A mudança só aparece em um token emitido por um novo login. A regra do último administrador é conferida pela aplicação e não protege contra duas alterações simultâneas.

---

## Aula 15

A Aula 15 organizou a estratégia de testes e passou a medir a cobertura:

* os testes ficam divididos em unitários de domínio, unitários de service com Mockito, integração com PostgreSQL e Liquibase, e testes HTTP com `MockMvc` e a cadeia de segurança ativa;
* `ContaAcessoTest` ganhou um teste parametrizado para login nulo, vazio ou em branco e testes para troca de hash e administração de perfis, todos sem Spring e sem banco;
* `GrupoProdutoServiceUnitTest` isola o `GrupoProdutoService` com repositories simulados e confere que nada é salvo ou excluído quando a regra é violada, enquanto `GrupoProdutoServiceTest` continua validando o service com o banco real;
* o JaCoCo foi adicionado ao `pom.xml`, com o `prepare-agent` nos testes e o relatório e o `check` na fase `verify`;
* o limite mínimo da aplicação inteira é de 85% das linhas e 70% dos branches, definido em propriedades no início do `pom.xml`, abaixo da cobertura medida para não quebrar o build e acima do necessário para impedir uma regressão ampla;
* a medição ficou em 92,49% das linhas (1256 de 1358) e 79,19% dos branches (255 de 322), com 261 testes;
* o relatório HTML é gerado em `target/site/jacoco/index.html` e não vai para o Git;
* alterar `jacoco.minimum.branch.coverage` para `0.90` faz o `check` falhar, o que confirma que o limite pertence ao build.

A cobertura mostra quais linhas foram executadas, mas não garante que as asserções estejam corretas, e o limite vale para o conjunto e não por classe. Não foram incluídos testes de carga, de mutação nem execução em pipeline.

---

## Aula 16

A Aula 16 acrescentou ao login um refresh token, para que o JWT possa continuar curto sem obrigar uma nova senha a cada 30 minutos:

* o login passou a devolver, além do JWT, um `refreshToken` opaco, gerado com `SecureRandom` (32 bytes em Base64 URL), e o instante `refreshTokenExpiresAt`;
* o banco guarda somente o hash SHA-256 do refresh token, na nova tabela `sessao_refresh_token`, de modo que ler o banco não permite usar o token;
* cada refresh token vale uma única vez: `POST /api/autenticacao/refresh` marca o token como utilizado e devolve um novo par, mantendo a mesma família (`familiaId`) e o mesmo limite absoluto;
* se um token já utilizado voltar a ser apresentado, toda a família é revogada, inclusive o token mais recente, porque não há como saber se foi repetição do cliente ou uso por terceiros;
* a sessão expira por inatividade (`REFRESH_TOKEN_IDLE_TIMEOUT`, padrão `PT30M`) e por expiração absoluta (`REFRESH_TOKEN_ABSOLUTE_EXPIRATION`, padrão `PT8H`), e a renovação não desloca o limite absoluto;
* as duas regras de tempo expiram exatamente no limite, e `RefreshTokenProperties` exige que a expiração absoluta seja maior que o idle timeout;
* a renovação revalida a conta, e conta bloqueada ou pessoa inativa não renova e tem a família revogada com o motivo `CONTA_INATIVA`;
* a busca do token usa `PESSIMISTIC_WRITE`, como o estoque na Aula 11, para que duas renovações simultâneas não gerem dois sucessores;
* `renovar` usa `noRollbackFor`, senão a revogação feita pela detecção de reutilização seria desfeita junto com a exceção que responde 401;
* `POST /api/autenticacao/logout` revoga a família do refresh token informado e responde 204 mesmo para um token desconhecido, e `POST /api/autenticacao/logout-todos` revoga todas as sessões da conta autenticada;
* `refresh` e `logout` ficaram públicos, porque o JWT pode já ter expirado, e `logout-todos` exige o Bearer;
* token ausente, desconhecido, expirado ou revogado recebe sempre a mesma resposta 401, com a mensagem `Refresh token inválido ou expirado`;
* o JWT ganhou o claim `sid`, com a família da sessão, para identificar de qual login ele veio;
* `SessaoAutenticacaoService` concentra o ciclo da sessão, e o `Clock` injetado permite testar os limites de tempo sem esperar;
* novo changelog `007-sessoes-refresh-token.yaml`, com chave estrangeira, índices por família e por conta e restrições `CHECK` para a expiração e para o motivo da revogação;
* o OpenAPI e a collection do Postman da Aula 16 passaram a cobrir os novos endpoints.

O JWT já emitido continua válido até expirar, mesmo depois do logout ou do bloqueio da conta, porque o servidor não consulta a sessão em cada requisição. O logout impede a renovação, e o cliente deve apagar os dois tokens. Também não existem limite de tentativas de login nem auditoria.

---

## Aula 17

A Aula 17 acrescentou ao login uma proteção contra tentativas repetidas e uma trilha de eventos de segurança:

* as falhas de login passaram a ser contadas por `login`, e a quinta falha dentro de 15 minutos bloqueia novas tentativas por 15 minutos, sem consultar a senha enquanto o bloqueio durar;
* os três valores são configuráveis em `AUTH_MAX_FAILED_ATTEMPTS` (5), `AUTH_FAILURE_WINDOW` (`PT15M`) e `AUTH_LOCK_DURATION` (`PT15M`), e `ProtecaoAutenticacaoProperties` impede a aplicação de iniciar com valores inválidos;
* o contador fica em `protecao_autenticacao` e é associado ao hash SHA-256 do login, normalizado com `trim` e minúsculas, então `HEYTOR` e `heytor` compartilham a mesma contagem, o login não é gravado em texto e o login inexistente também é contado;
* a resposta continua sendo 401 com `Login ou senha inválidos` para login inexistente, senha errada, conta bloqueada e bloqueio temporário, para não revelar quais contas existem;
* uma falha fora da janela reinicia a contagem, o bloqueio termina exatamente no instante `bloqueadaAte` e um login válido zera as falhas;
* o bloqueio temporário não altera `StatusContaAcesso`, que continua sendo a decisão administrativa de bloquear uma conta;
* a atualização do contador usa `INSERT ... ON CONFLICT DO NOTHING` e uma busca com `PESSIMISTIC_WRITE`, para que falhas simultâneas não percam contagem, e esse `ON CONFLICT` é próprio do PostgreSQL;
* a falha é registrada em um método transacional de outro bean, que confirma antes de o login responder 401, senão o contador seria desfeito junto com a exceção;
* `EventoSeguranca` guarda tipo, instante, conta que agiu, conta afetada, hash do login e endereço de origem, e o tipo é um enum fechado (`TipoEventoSeguranca`) com os 12 eventos de login, bloqueio, conta, refresh e logout;
* o evento nunca recebe senha, token, hash de refresh token ou login em texto, o endereço de origem recusa quebra de linha e tem no máximo 45 caracteres, e o hash do login deve ter 64 caracteres hexadecimais;
* a origem é `getRemoteAddr()`, e o cabeçalho `X-Forwarded-For` não é lido porque qualquer cliente pode forjá-lo, então atrás de um proxy aparecerá o endereço do proxy;
* login, bloqueio, recusa por bloqueio, criação de conta, troca de senha, alteração de perfis, alteração de status, refresh, logout e logout global geram eventos;
* os eventos de conta ficam na mesma transação da alteração, então se a alteração falhar o evento também não é gravado, e `ContaAcessoService.cadastrar` passou a receber o login do administrador, como já faziam `alterarPerfis` e `alterarStatus`;
* novo endpoint `GET /api/auditoria-seguranca`, só para `ADMINISTRADOR` na cadeia HTTP e no `@PreAuthorize` do service, com filtro por `tipo`, paginação e ordenação por `id`, `tipo` ou `ocorridoEm`, e o `EventoSegurancaResponse` não expõe o hash do login;
* não existe endpoint para criar, alterar ou excluir eventos;
* novo changelog `008-auditoria-protecao-autenticacao.yaml`, com as duas tabelas, as restrições `CHECK` e os índices por tipo, ator e alvo;
* o OpenAPI, os testes e a collection do Postman da Aula 17 cobrem a nova consulta.

A proteção é por login e não por origem, então não impede um mesmo palpite de senha contra muitos logins, nem um ataque distribuído, e quem conhece o login de outra pessoa consegue bloqueá-la por 15 minutos. Também não há limite global, limpeza de contadores antigos nem prazo de retenção dos eventos, e um login diferente a cada tentativa cria uma linha nova em `protecao_autenticacao`. O endereço IP é dado pessoal, e a trilha gravada pela própria aplicação ajuda na investigação, mas não prova autoria.

---

## Tecnologias

* Java 21
* Spring Boot 4.0.7
* Spring Data JPA
* Hibernate
* springdoc-openapi
* Spring Security
* JWT e OAuth2 Resource Server
* PostgreSQL 16
* Liquibase
* Maven Wrapper
* JUnit
* Mockito
* JaCoCo
* MockMvc
* Postman
* Git
* GitHub

---

## Estrutura

O projeto está organizado da seguinte forma:

```text
ProjetoHeytor/
├── .mvn/
├── src/
│   ├── main/
│   │   ├── java/com/curso/hefishing/
│   │   │   ├── api/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── exception/
│   │   │   │   ├── mapper/
│   │   │   │   └── validation/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── domain/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   └── service/
│   │   │
│   │   └── resources/
│   │       ├── db/changelog/
│   │       └── application*.properties
│   │
│   └── test/
│       ├── java/
│       └── resources/
│
├── .editorconfig
├── .env.example
├── .gitattributes
├── .gitignore
├── HELP.md
├── README.md
├── mvnw
├── mvnw.cmd
└── pom.xml
```

## Organização do código

### Domain

Contém as classes principais do sistema:

* `Produto`
* `GrupoProduto`
* `Fornecedor`
* `Pessoa`
* `Cliente`
* `Colaborador`
* `FuncaoColaborador`
* `Venda`
* `ItemVenda`
* `StatusVenda`
* `DocumentoFiscal`
* `Status`
* `ContaAcesso`
* `StatusContaAcesso`
* `PerfilAcesso`
* `SessaoRefreshToken`
* `MotivoRevogacaoRefreshToken`
* `ProtecaoAutenticacao`
* `EventoSeguranca`
* `TipoEventoSeguranca`

### Repository

Responsável pelo acesso ao banco através do Spring Data JPA:

* `ProdutoRepository`
* `GrupoProdutoRepository`
* `FornecedorRepository`
* `PessoaRepository`
* `ClienteRepository`
* `ColaboradorRepository`
* `VendaRepository`
* `ContaAcessoRepository`
* `SessaoRefreshTokenRepository`
* `ProtecaoAutenticacaoRepository`
* `EventoSegurancaRepository`

### Service

Contém as regras de negócio e as operações com o banco:

* `ProdutoService`
* `GrupoProdutoService`
* `FornecedorService`
* `PessoaService`
* `ClienteService`
* `ColaboradorService`
* `VendaService`
* `ContaAcessoService`
* `AutenticacaoService`
* `SessaoAutenticacaoService`
* `ProtecaoAutenticacaoService`
* `AuditoriaSegurancaService`
* `TokenService`

Também são utilizadas exceções para situações como recurso não encontrado e cadastro duplicado.

### Config

Contém a configuração do contrato OpenAPI, da segurança e do JWT:

* `OpenApiConfig`
* `SecurityConfig`
* `JwtConfig`
* `JwtProperties`
* `RefreshTokenProperties`
* `ProtecaoAutenticacaoProperties`

### Security

Integra o Spring Security com as contas de acesso:

* `ContaAcessoUserDetailsService`

### API

É a parte responsável pelas requisições HTTP.

Nela estão os:

* Controllers;
* DTOs;
* Mappers;
* validações de CPF e CNPJ;
* tratamento de erros.

---

## Banco de dados

O banco utilizado no projeto é o PostgreSQL.

Durante o desenvolvimento foram utilizados os bancos:

```text
hefishing_dev
hefishing_test
```

A criação e alteração das tabelas é feita pelo Liquibase.

Os arquivos ficam em:

```text
src/main/resources/db/changelog/
```

Changelogs principais:

```text
001-create-grupo-produto.yaml
002-create-produto.yaml
003-fornecedor-e-estoque-minimo.yaml
004-unique-nome-grupo-produto.yaml
005-pessoas-clientes-vendas.yaml
006-contas-acesso.yaml
007-sessoes-refresh-token.yaml
008-auditoria-protecao-autenticacao.yaml
```

O Hibernate está configurado para validar a estrutura do banco, enquanto o Liquibase é responsável pelas alterações do schema.

---

## Credenciais

As senhas do PostgreSQL não ficam dentro do código versionado, e as senhas das contas de acesso são guardadas somente como hash BCrypt.

O projeto utiliza variáveis de ambiente, por exemplo:

```properties
spring.datasource.password=${DB_DEV_PASSWORD}
```

A chave de assinatura do JWT também vem de variável de ambiente:

```properties
app.security.jwt.secret=${JWT_SECRET}
```

Cada ambiente deve gerar a sua chave, por exemplo com `openssl rand -base64 32`, e colocá-la no `.env` local. Nos testes é usada uma chave fixa, que existe somente no `application-test.properties`.

Os limites de tempo do refresh token podem ser definidos no `.env`, e não são segredos:

```properties
REFRESH_TOKEN_IDLE_TIMEOUT=PT30M
REFRESH_TOKEN_ABSOLUTE_EXPIRATION=PT8H
```

O mesmo vale para a política de bloqueio do login:

```properties
AUTH_MAX_FAILED_ATTEMPTS=5
AUTH_FAILURE_WINDOW=PT15M
AUTH_LOCK_DURATION=PT15M
```

O arquivo `.env.example` serve apenas como referência para as variáveis utilizadas.

O primeiro administrador é criado a partir de variáveis do `.env`, e o mecanismo fica desativado por padrão:

```properties
INITIAL_ADMIN_ENABLED=true
INITIAL_ADMIN_NAME=
INITIAL_ADMIN_EMAIL=
INITIAL_ADMIN_CPF=
INITIAL_ADMIN_LOGIN=
INITIAL_ADMIN_PASSWORD=
```

Com `INITIAL_ADMIN_ENABLED=true` e nenhum administrador ativo no banco, a aplicação cria a conta na inicialização. Depois da primeira execução a variável deve voltar para `false`, e as demais contas são criadas pela API.

Senhas reais e outras informações sensíveis não devem ser colocadas no Git.

---

## Como executar

### Pré-requisitos

É necessário ter instalado:

* Java 21;
* PostgreSQL;
* IntelliJ IDEA ou outra IDE compatível.

Não é necessário instalar o Maven separadamente, pois o projeto possui Maven Wrapper.

### Clonar o projeto

```bash
git clone https://github.com/heytoreduardo/ProjetoHeytor.git
```

Depois:

```bash
cd ProjetoHeytor
```

### Banco de dados

Crie os bancos:

```text
hefishing_dev
hefishing_test
```

Depois configure as variáveis de ambiente utilizadas pelo projeto para acessar o PostgreSQL e a chave `JWT_SECRET`, usando o `.env.example` como referência.

As tabelas não precisam ser criadas manualmente. O Liquibase faz essa parte quando a aplicação é executada.

### Executar os testes

No Windows:

```powershell
.\mvnw.cmd test
```

No Linux/macOS:

```bash
./mvnw test
```

Para gerar também o relatório de cobertura e aplicar o limite mínimo:

```bash
./mvnw clean verify
```

O relatório fica em `target/site/jacoco/index.html`.

Atualmente o projeto possui 326 testes e todos estão passando.

Resultado esperado:

```text
Tests run: 326, Failures: 0, Errors: 0, Skipped: 0

BUILD SUCCESS
```

### Executar a aplicação

No Windows:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

A aplicação utiliza a porta:

```text
8080
```

---

## Documentação da API

Com a aplicação em execução no profile `dev`, o contrato OpenAPI e a interface Swagger UI ficam disponíveis em:

```http
GET http://localhost:8080/v3/api-docs
GET http://localhost:8080/v3/api-docs.yaml
GET http://localhost:8080/swagger-ui.html
```

No profile `prod` a documentação fica desabilitada.

---

## Autenticação

A API usa JWT enviado como Bearer Token. O login e a senha são enviados somente ao endpoint de login, que devolve o token.

```http
POST http://localhost:8080/api/autenticacao/login
```

Body:

```json
{
  "login": "heytor.eduardo",
  "senha": "isca-viva-no-rio-2026"
}
```

Resposta:

```json
{
  "accessToken": "eyJraWQiOi...",
  "tokenType": "Bearer",
  "expiresIn": 1800,
  "expiresAt": "2026-11-26T21:30:00Z",
  "refreshToken": "kq3Zx0...",
  "refreshTokenExpiresAt": "2026-11-27T05:00:00Z"
}
```

Nas demais chamadas o token vai no cabeçalho:

```http
Authorization: Bearer eyJraWQiOi...
```

Somente o health check, a documentação, o login, a renovação e o logout pelo refresh token funcionam sem Bearer. Sem token válido a resposta é 401, e com token de perfil insuficiente a resposta é 403. O Bearer só deve ser usado com HTTPS.

### Renovar a sessão

```http
POST http://localhost:8080/api/autenticacao/refresh
```

Body:

```json
{
  "refreshToken": "kq3Zx0..."
}
```

A resposta tem o mesmo formato do login, com um novo JWT e um novo refresh token. O refresh token anterior deixa de valer, e o cliente deve trocar os dois de uma vez. Repetir um refresh token já utilizado revoga toda a sessão.

### Encerrar a sessão

```http
POST http://localhost:8080/api/autenticacao/logout
```

Body com o `refreshToken` atual. A resposta é 204, e o refresh token não renova mais a sessão. O JWT já emitido vale até expirar.

```http
POST http://localhost:8080/api/autenticacao/logout-todos
```

Exige o Bearer e revoga todas as sessões da conta autenticada, com resposta 204.

### Bloqueio temporário do login

Depois de 5 falhas consecutivas de um mesmo login em 15 minutos, as tentativas seguintes são recusadas por 15 minutos, inclusive com a senha correta. A resposta é sempre a mesma 401 `Login ou senha inválidos`, para que o cliente não consiga distinguir login inexistente, senha errada e bloqueio. Um login válido antes do limite zera as falhas.

### Consultar a auditoria de segurança

```http
GET http://localhost:8080/api/auditoria-seguranca?tipo=LOGIN_FALHA&page=0&size=20
```

Exige o perfil `ADMINISTRADOR`: sem token a resposta é 401 e com `OPERADOR` é 403. Os eventos vêm do mais recente para o mais antigo, e `tipo` é opcional.

```json
{
  "conteudo": [
    {
      "id": 42,
      "tipo": "LOGIN_FALHA",
      "ocorridoEm": "2026-11-26T21:00:00Z",
      "atorContaId": null,
      "alvoContaId": null,
      "enderecoOrigem": "127.0.0.1"
    }
  ],
  "pagina": 0,
  "tamanho": 20,
  "totalElementos": 1,
  "totalPaginas": 1,
  "primeira": true,
  "ultima": true
}
```

Os tipos são `LOGIN_SUCESSO`, `LOGIN_FALHA`, `LOGIN_RECUSADO_BLOQUEIO`, `BLOQUEIO_TEMPORARIO_ATIVADO`, `CONTA_CRIADA`, `SENHA_ALTERADA`, `PERFIS_ALTERADOS`, `STATUS_ALTERADO`, `REFRESH_SUCESSO`, `REFRESH_FALHA`, `LOGOUT` e `LOGOUT_GLOBAL`. Pode-se ordenar por `id`, `tipo` e `ocorridoEm`, e qualquer outro campo retorna 400.

| Operação                                                        | OPERADOR | ADMINISTRADOR |
| --------------------------------------------------------------- | :------: | :-----------: |
| consultar e operar os recursos do negócio                       |    sim   |      sim      |
| consultar a própria conta e alterar a própria senha             |    sim   |      sim      |
| criar conta, alterar perfis e alterar status                    |    não   |      sim      |
| excluir recursos (`DELETE`)                                     |    não   |      sim      |
| renovar a sessão e encerrar a sessão atual (refresh token)      |    sim   |      sim      |
| encerrar todas as sessões da própria conta                      |    sim   |      sim      |
| consultar a auditoria de segurança                              |    não   |      sim      |

---

## Health Check

Para verificar se a aplicação está funcionando:

```http
GET http://localhost:8080/api/health
```

Resposta:

```text
OK
```

---

# API

## Grupos de produtos

### Cadastrar grupo

```http
POST /api/grupos-produtos
```

Exemplo:

```json
{
  "nome": "Iscas Artificiais"
}
```

### Pesquisar grupos

```http
GET /api/grupos-produtos?nome=iscas&status=ATIVO&page=0&size=10&sort=nome,asc
```

Todos os parâmetros são opcionais. A resposta é paginada.

### Alterar grupo

```http
PUT /api/grupos-produtos/{id}
```

Exemplo:

```json
{
  "nome": "Iscas Artificiais de Superfície"
}
```

### Ativar ou inativar grupo

```http
PUT /api/grupos-produtos/{id}/status
```

Exemplo:

```json
{
  "status": "INATIVO"
}
```

### Excluir grupo

```http
DELETE /api/grupos-produtos/{id}
```

Retorna 204. Um grupo que ainda possui produtos não pode ser excluído e retorna 409.

---

## Fornecedores

### Cadastrar fornecedor

```http
POST /api/fornecedores
```

Exemplo:

```json
{
  "razaoSocial": "Pesca Forte Equipamentos Ltda",
  "cnpj": "98765432000198"
}
```

### Listar fornecedores

```http
GET /api/fornecedores
```

---

## Produtos

### Cadastrar produto

```http
POST /api/produtos
```

Exemplo:

```json
{
  "codigoBarras": "7890000000999",
  "descricao": "Isca Artificial Teste",
  "saldoEstoque": 25,
  "valorUnitario": 39.90,
  "estoqueMinimo": 5,
  "grupoId": 1,
  "fornecedorId": 2
}
```

### Buscar produto

```http
GET /api/produtos/{id}
```

Exemplo:

```http
GET /api/produtos/2
```

### Pesquisar produtos

```http
GET /api/produtos?descricao=vara&status=ATIVO&grupoId=1&abaixoEstoqueMinimo=true&page=0&size=10&sort=descricao,asc
```

Filtros disponíveis: `descricao`, `status`, `grupoId`, `fornecedorId` e `abaixoEstoqueMinimo`. A resposta é paginada.

### Alterar produto

```http
PUT /api/produtos/{id}
```

Exemplo:

```json
{
  "descricao": "Molinete 3000 Premium",
  "valorUnitario": 259.90,
  "estoqueMinimo": 4,
  "grupoId": 1,
  "fornecedorId": null
}
```

O código de barras, o saldo, a data de cadastro e o status não são alterados por esta rota.

### Ativar ou inativar produto

```http
PUT /api/produtos/{id}/status
```

Exemplo:

```json
{
  "status": "INATIVO"
}
```

### Registrar entrada de estoque

```http
POST /api/produtos/{id}/estoque/entradas
```

Exemplo:

```json
{
  "quantidade": 5
}
```

### Registrar saída de estoque

```http
POST /api/produtos/{id}/estoque/saidas
```

Exemplo:

```json
{
  "quantidade": 2
}
```

Se a quantidade for maior que o saldo, a API retorna 400 e o saldo não é alterado.

### Excluir produto

```http
DELETE /api/produtos/{id}
```

Retorna 204. Um produto que já foi vendido não pode ser excluído e retorna 409.

---

## Pessoas

### Cadastrar pessoa

```http
POST /api/pessoas
```

Exemplo:

```json
{
  "nome": "Carlos Almeida",
  "email": "carlos@example.com",
  "cpf": "52998224725"
}
```

O CPF deve ter 11 dígitos, sem pontuação, e dígitos verificadores válidos. O e-mail é guardado em minúsculas. CPF e e-mail repetidos retornam 409.

### Buscar pessoa

```http
GET /api/pessoas/{id}
```

### Pesquisar pessoas

```http
GET /api/pessoas?nome=carlos&cpf=52998224725&status=ATIVO&page=0&size=10&sort=nome,asc
```

### Alterar pessoa

```http
PUT /api/pessoas/{id}
```

Usa o mesmo corpo do cadastro.

### Ativar ou inativar pessoa

```http
PUT /api/pessoas/{id}/status
```

Exemplo:

```json
{
  "status": "INATIVO"
}
```

---

## Clientes

### Cadastrar cliente

```http
POST /api/clientes
```

Exemplo:

```json
{
  "pessoaId": 1,
  "telefone": "(51) 99999-0000"
}
```

A pessoa precisa estar ativa e só pode ter um cadastro de cliente.

### Buscar, pesquisar e alterar

```http
GET /api/clientes/{id}
GET /api/clientes?nome=carlos&status=ATIVO&page=0&size=10
PUT /api/clientes/{id}
```

A alteração substitui apenas o telefone:

```json
{
  "telefone": "(51) 98888-1111"
}
```

---

## Colaboradores

### Cadastrar colaborador

```http
POST /api/colaboradores
```

Exemplo:

```json
{
  "pessoaId": 2,
  "matricula": "VEN-001",
  "funcao": "VENDEDOR",
  "dataAdmissao": "2026-11-01"
}
```

A matrícula é única e a pessoa só pode ter um vínculo de colaborador.

### Buscar, pesquisar e alterar

```http
GET /api/colaboradores/{id}
GET /api/colaboradores?nome=bruno&funcao=VENDEDOR&page=0&size=10
PUT /api/colaboradores/{id}
```

A alteração substitui matrícula e função:

```json
{
  "matricula": "GER-001",
  "funcao": "GERENTE"
}
```

---

## Autenticação e contas de acesso

### Login

```http
POST /api/autenticacao/login
```

A resposta é 200 com o JWT e o refresh token, ou 401 com a mensagem `Login ou senha inválidos`, inclusive durante o bloqueio temporário por falhas consecutivas.

### Renovar, encerrar e encerrar todas

`POST /api/autenticacao/refresh` e `POST /api/autenticacao/logout` recebem `refreshToken` no corpo e não exigem Bearer. O `refresh` responde 200 com um novo par de tokens, ou 401 com a mensagem `Refresh token inválido ou expirado`, e o `logout` responde 204. `POST /api/autenticacao/logout-todos` exige o Bearer e responde 204.

### Cadastrar conta

Exige o perfil `ADMINISTRADOR`.

```http
POST /api/contas-acesso
```

Body:

```json
{
  "pessoaId": 1,
  "login": "heytor.eduardo",
  "senha": "isca-viva-no-rio-2026"
}
```

A resposta é 201 e traz id, pessoa, login, status e perfis, sem senha nem hash.

### Consultar a própria conta

```http
GET /api/contas-acesso/me
```

### Alterar a própria senha

```http
PUT /api/contas-acesso/me/senha
```

Body:

```json
{
  "senhaAtual": "isca-viva-no-rio-2026",
  "novaSenha": "molinete-leve-na-pedra-2026"
}
```

A resposta é 204. A senha anterior deixa de autenticar.

### Alterar perfis da conta

Exige o perfil `ADMINISTRADOR`.

```http
PUT /api/contas-acesso/{id}/perfis
```

Body:

```json
{
  "perfis": ["OPERADOR", "ADMINISTRADOR"]
}
```

A resposta é 200 com a conta. Perfis vazios ou desconhecidos retornam 400, e o administrador não remove o próprio perfil administrativo nem o do último administrador ativo. O novo perfil só aparece em um token emitido depois da alteração.

### Alterar status da conta

Exige o perfil `ADMINISTRADOR`.

```http
PUT /api/contas-acesso/{id}/status
```

Body:

```json
{
  "status": "BLOQUEADA"
}
```

A resposta é 200 com a conta. O administrador não bloqueia a própria conta nem o último administrador ativo, e essas tentativas retornam 400.

---

## Vendas

### Abrir venda

```http
POST /api/vendas
```

Exemplo:

```json
{
  "clienteId": 1,
  "vendedorId": 1
}
```

Cliente e vendedor precisam estar ativos, e o colaborador precisa ser vendedor ou gerente.

### Buscar venda

```http
GET /api/vendas/{id}
```

Retorna os itens, o preço praticado em cada um e o total calculado.

### Pesquisar vendas

```http
GET /api/vendas?status=ABERTA&clienteId=1&vendedorId=1&dataInicial=2026-11-01&dataFinal=2026-11-30&page=0&size=10&sort=dataVenda,desc
```

A listagem retorna o resumo da venda, sem os itens. Podem ser ordenadas por `id`, `dataVenda` e `status`.

### Adicionar item

```http
POST /api/vendas/{id}/itens
```

Exemplo:

```json
{
  "produtoId": 1,
  "quantidade": 2
}
```

O produto precisa estar ativo e só pode aparecer uma vez na venda. O valor unitário do item é o preço do produto naquele momento.

### Remover item

```http
DELETE /api/vendas/{vendaId}/itens/{itemId}
```

### Finalizar venda

```http
POST /api/vendas/{id}/finalizacao
```

Baixa o estoque de todos os itens e finaliza a venda. Se algum item não tiver saldo, retorna 400 e nenhum saldo é alterado.

### Cancelar venda

```http
POST /api/vendas/{id}/cancelamento
```

Só vendas abertas podem ser alteradas, finalizadas ou canceladas. Qualquer outra tentativa retorna 400.

---

## Paginação

As listagens de grupos, produtos, pessoas, clientes, colaboradores e vendas retornam uma página:

```json
{
  "conteudo": [],
  "pagina": 0,
  "tamanho": 20,
  "totalElementos": 0,
  "totalPaginas": 0,
  "primeira": true,
  "ultima": true
}
```

Parâmetros aceitos: `page` (começa em 0), `size` (padrão 20 e máximo 100) e `sort`.

Grupos podem ser ordenados por `id`, `nome` e `status`. Produtos podem ser ordenados por `id`, `codigoBarras`, `descricao`, `saldoEstoque`, `valorUnitario`, `estoqueMinimo`, `dataCadastro` e `status`. Pessoas, clientes, colaboradores e vendas possuem seus próprios campos de ordenação. Qualquer outro campo retorna 400.

---

# Tratamento de erros

A API possui respostas específicas para alguns erros.

### 400 Bad Request

Usado quando os dados enviados não passam pelas validações, quando o JSON está incorreto, quando uma saída de estoque é maior que o saldo, quando o CPF ou o CNPJ são inválidos, quando uma operação não é permitida para o estado da venda ou quando o campo de ordenação não é permitido.

### 404 Not Found

Usado quando o recurso solicitado não existe.

Exemplo:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Produto não encontrado: 999"
}
```

### 409 Conflict

Usado quando existe um conflito com um registro já cadastrado.

Por exemplo, tentar cadastrar novamente um produto com o mesmo código de barras, repetir o nome de um grupo, repetir CPF, e-mail ou matrícula, excluir um grupo que ainda possui produtos ou excluir um produto que já foi vendido.

---

# DTOs

Os DTOs são utilizados para definir os dados que entram e saem da API.

Principais classes:

```text
ProdutoRequest
ProdutoAtualizacaoRequest
ProdutoResponse

GrupoProdutoRequest
GrupoProdutoAtualizacaoRequest
GrupoProdutoResponse

FornecedorRequest
FornecedorResponse

PessoaRequest
PessoaResponse

ClienteRequest
ClienteAtualizacaoRequest
ClienteResponse

ColaboradorRequest
ColaboradorAtualizacaoRequest
ColaboradorResponse

ContaAcessoRequest
ContaAcessoResponse
AlterarSenhaRequest
PerfisContaAcessoRequest
StatusContaAcessoRequest

LoginRequest
RefreshTokenRequest
TokenResponse

EventoSegurancaResponse

VendaRequest
ItemVendaRequest
VendaResponse
VendaResumoResponse
ItemVendaResponse

StatusRequest
MovimentacaoEstoqueRequest
PaginaResponse
```

Também são utilizadas validações como:

* `@NotBlank`
* `@NotNull`
* `@Positive`
* `@PositiveOrZero`
* `@Size`
* `@Email`
* `@DecimalMin`
* `@Digits`
* `@CpfValido`
* `@CnpjValido`

---

# Mappers

Os mappers fazem a conversão entre as entidades e os DTOs.

Classes utilizadas:

```text
ProdutoMapper
GrupoProdutoMapper
FornecedorMapper
PessoaMapper
ClienteMapper
ColaboradorMapper
VendaMapper
ContaAcessoMapper
EventoSegurancaMapper
```

A ideia é deixar essa conversão separada das regras de negócio e dos Controllers.

---

# Testes

Foram criados testes para diferentes partes da aplicação.

```text
HeFishingApplicationTests
PersistenciaTest
IntegridadeBancoTest

ProdutoTest
GrupoProdutoTest
FornecedorTest
DocumentoFiscalTest
PessoaTest
ColaboradorTest
VendaTest
ContaAcessoTest
JwtConfigTest
RefreshTokenPropertiesTest
ProtecaoAutenticacaoPropertiesTest
SessaoRefreshTokenTest
ProtecaoAutenticacaoTest
EventoSegurancaTest

ProdutoServiceTest
GrupoProdutoServiceTest
GrupoProdutoServiceUnitTest
FornecedorServiceTest
PessoaServiceTest
ClienteServiceTest
VendaServiceTest
VendaServiceTransacaoTest
ContaAcessoServiceTest
AutenticacaoServiceTest
SessaoAutenticacaoServiceTest
ProtecaoAutenticacaoServiceTest
AdministradorInicialServiceTest

ProdutoControllerTest
GrupoProdutoControllerTest
PessoaControllerTest
PapeisControllerTest
VendaControllerTest
ContaAcessoSecurityTest
CicloTokenApiTest
ProtecaoAutenticacaoApiTest
OpenApiDocumentationTest
```

Resultado atual:

```text
326 testes executados
0 falhas
0 erros

BUILD SUCCESS
```

Também existe um teste relacionado à integridade do banco, verificando, entre outras coisas, que não é possível inserir estoque negativo. O `VendaServiceTransacaoTest` não usa transação de teste e confirma que, quando um item não possui saldo, nenhuma baixa de estoque é mantida e a venda continua aberta.

---

# Postman

Foi criada uma Collection do Postman para testar os endpoints da API.

Os testes realizados foram:

```text
00 - Health check
01 - Cadastrar grupo
02 - Cadastrar fornecedor
03 - Cadastrar produto
04 - Buscar produto por ID
05 - Listar grupos
06 - Listar produtos
07 - Produto inválido - 400
08 - Produto inexistente - 404
09 - Código de barras duplicado - 409
10 - JSON malformado - 400
```

A Collection também está disponível no repositório:

```text
HeFishing - Aula 07.postman_collection.json
HeFishing - Aula 08.postman_collection.json
HeFishing - Aula 09.postman_collection.json
HeFishing - Aula 10.postman_collection.json
HeFishing - Aula 12.postman_collection.json
HeFishing - Aula 13.postman_collection.json
HeFishing - Aula 14.postman_collection.json
HeFishing - Aula 16.postman_collection.json
HeFishing - Aula 17.postman_collection.json
```

A collection da Aula 08 acrescenta os testes de alteração, status, estoque, pesquisa paginada, exclusão e os cenários 400, 404 e 409. A da Aula 09 verifica o contrato OpenAPI e a Swagger UI. A da Aula 10 gera CPF e CNPJ válidos, cadastra pessoa, cliente, colaborador, produto e venda, mostra o preço histórico do item, finaliza e cancela vendas e confirma que um produto vendido não pode ser excluído.

A da Aula 12 define o Basic na raiz com as variáveis `authLogin` e `authPassword`, cria pessoa e conta, consulta a própria conta, confere o 401 com senha incorreta, altera a senha e repete os fluxos da Aula 10 já autenticados.

A da Aula 13 usa Bearer na raiz com a variável `accessToken`, que o login preenche automaticamente, confere o 401 com senha incorreta e com token alterado e repete os fluxos da Aula 10 com o token. Se receber 401 depois de 30 minutos, basta executar o login novamente.

A da Aula 14 começa com o login do administrador criado pelas variáveis `INITIAL_ADMIN_*`, que devem ser informadas em `adminLogin` e `adminPassword`. Com o token administrativo ela cadastra a pessoa e a conta `OPERADOR`, troca para o token do operador e confere os resultados 403 ao criar conta, excluir produto e alterar perfis. Depois repete os fluxos da Aula 10 como operador, volta ao administrador para excluir o produto vendido, altera os perfis da conta, confere o 400 com perfis vazios e ao bloquear a própria conta, e bloqueia a conta do operador.

A da Aula 16 parte da anterior, guarda o `refreshToken` nos logins e, depois de reativar a conta do operador, executa o ciclo da sessão: renova os tokens, confere o 401 ao reutilizar o refresh token anterior e ao usar o atual da mesma família, faz o logout e confere o 401 na renovação seguinte, confirma que o JWT já emitido ainda funciona e encerra todas as sessões com `logout-todos`.

A da Aula 17 parte da anterior e acrescenta o login com um identificador desconhecido, a consulta de eventos `LOGIN_FALHA` pelo administrador, sem hash, login nem senha na resposta, o 403 da mesma consulta para o operador e o experimento de bloqueio, em que a quinta senha incorreta é seguida de uma senha correta que também recebe 401, e o administrador confere o evento `BLOQUEIO_TEMPORARIO_ATIVADO`. O bloqueio atinge só a conta do operador criada na própria execução.

Elas podem ser importadas no Postman para testar a API em outro computador.

## Collection completa

Para testar tudo de uma vez existe uma collection única, com todos os fluxos das Aulas 07 a 17 separados em pastas, e um environment para o ambiente local:

```text
HeFishing.postman_collection.json
HeFishing - Local.postman_environment.json
```

Pastas da collection:

```text
01 - Saúde e acesso
02 - Contas e perfis
03 - Cadastros
04 - Vendas e estoque
05 - Administração de contas
06 - Refresh token e logout
07 - Auditoria e bloqueio
```

Para usar:

1. No Postman, clicar em **Import** e selecionar os dois arquivos.
2. Selecionar o environment **HeFishing - Local**.
3. Preencher `adminLogin` e `adminPassword` com os mesmos valores de `INITIAL_ADMIN_LOGIN` e `INITIAL_ADMIN_PASSWORD`.
4. Subir a aplicação com o profile `dev` e executar a collection pelo **Run collection**, na ordem.

A URL fica na variável `baseUrl` (`http://localhost:8080`). Os dados são gerados a cada execução, então a collection pode ser executada várias vezes seguidas sem conflito. Ela guarda o token do administrador em `adminAccessToken` para as operações de exclusão, que exigem o perfil `ADMINISTRADOR`, e devolve a conta do operador para o perfil `OPERADOR` antes da etapa de auditoria.

Resultado no Collection Runner:

```text
63 requisições
102 testes
0 falhas
```

---

# Git e GitHub

Repositório:

```text
https://github.com/heytoreduardo/ProjetoHeytor
```

Branch principal:

```text
main
```

Foram criadas tags para marcar o final de cada etapa:

```text
aula-00-inicio
aula-01-ambiente
aula-02-criacao-projeto
aula-03-modelagem-dominio
aula-04-persistencia
aula-05-repositories-servicos-transacoes
aula-06-evolucao-modelo-liquibase-diff
aula-07-api-rest-dtos-mappers
aula-08-crud-filtros-paginacao
aula-09-openapi-documentacao-api
aula-10-pessoas-colaboradores-vendas
aula-11-concorrencia-estoque-locking
aula-12-autenticacao-http-basic
aula-13-jwt-bearer-token
aula-14-autorizacao-perfis
aula-15-testes-cobertura-jacoco
aula-16-refresh-token-rotacao
aula-17-auditoria-protecao-autenticacao
```

---

# Conclusão

O HeFishing foi desenvolvido durante as Aulas 00 a 17, acompanhando a evolução do projeto desde a configuração do ambiente até a API REST com CRUD completo, controle de estoque, consultas paginadas, documentação OpenAPI e registro de vendas com pessoas, clientes e colaboradores, controle de concorrência no estoque, autenticação com Spring Security e JWT, autorização por perfis, cobertura de testes com JaCoCo, ciclo de vida dos tokens com refresh token e auditoria com proteção do login.

Durante o desenvolvimento foram utilizados conceitos de:

* Java;
* Maven;
* Spring Boot;
* modelagem de domínio;
* JPA e Hibernate;
* PostgreSQL;
* Liquibase;
* Spring Data JPA;
* Services;
* Transactions;
* DTOs;
* Mappers;
* validação;
* API REST;
* tratamento de exceções;
* Specifications e paginação;
* OpenAPI e Swagger UI;
* composição entre entidades e validação de CPF e CNPJ;
* vendas com itens e transações;
* concorrência, isolamento transacional e locking pessimista;
* Spring Security, hash de senha com BCrypt e HTTP Basic;
* JWT, Bearer Token e OAuth2 Resource Server;
* autorização por perfis com regras HTTP e `@PreAuthorize`;
* testes unitários, de integração e de API, e cobertura com JaCoCo;
* refresh token opaco com hash, rotação, expiração por inatividade e absoluta, revogação e logout;
* bloqueio temporário por falhas consecutivas, resposta genérica e eventos de segurança sem dados sensíveis;
* testes automatizados;
* MockMvc;
* Postman;
* Git e GitHub.

O projeto está concluído até a Aula 17.

## Projeto acadêmico

**HeFishing**

Sistema de gerenciamento de produtos para uma loja de artigos de pesca.

Projeto desenvolvido para fins acadêmicos no curso de Sistemas de Informação.
