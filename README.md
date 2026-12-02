# DearFuture — Backend

API de cápsulas do tempo privadas por usuário. Frontend: [dearFuture](https://github.com/sofl-aline/dearFuture).

## Status e arquitetura

Estão implementados cadastro, login, consulta do usuário autenticado, criação, listagem, detalhes e leitura de cápsulas. A API verifica o proprietário e libera a carta somente a partir da data de abertura. Os dados são persistidos com JPA e migrações Flyway.

O projeto utiliza arquitetura em camadas, organizada por funcionalidade (`internal/auth` e `internal/capsule`). Cada funcionalidade separa entidades, repositories, DTOs, services e controllers. Configurações ficam em `config` e exceções comuns em `shared/exception`.

`CapsuleController` expõe as operações de cápsulas e delega as regras a `CapsuleService`. `CapsuleSummaryMapper` gera os resumos sem expor a carta, e `CapsuleAvailability` centraliza a comparação de horários. Um `Clock` injetável permite controlar o tempo nos testes. Na autenticação, `AuthService` coordena cadastro e login, enquanto `TokenService` emite o JWT depois da validação das credenciais pelo Spring Security.

Essa organização atende ao domínio pequeno de cápsulas privadas, mantendo uma única aplicação e um banco de dados. Evita a complexidade operacional de múltiplos serviços e deixa claras as responsabilidades de persistência, regras e HTTP.

## Modelagem do domínio

As duas entidades do MVP são `User` e `Capsule`: cada cápsula pertence a um usuário. As [regras de negócio](docs/REGRAS-DE-NEGOCIO.md) registram as regras e o escopo do projeto. A entidade `User` permite alterar o nome por `changeDisplayName`, mas não há endpoint de edição de perfil. Cápsulas não podem ser editadas após a criação.

O diagrama apresenta atributos, tipos, construtores, métodos e multiplicidades. O [arquivo editável PlantUML](docs/uml/dominio.puml) também está disponível no repositório.

![Diagrama de classes UML do DearFuture](docs/uml/dominio.png)

## Executar

Requisitos: JDK 21, OpenSSL e acesso à internet para baixar dependências na primeira execução.

```sh
java -version
# No macOS, selecionar Java 21 também para o Maven:
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
sh scripts/generate-keys.sh
./mvnw verify
./mvnw spring-boot:run
```

A geração das chaves é feita uma vez por clone e recusa sobrescrever arquivos existentes.
No Windows, usar Git Bash para o script e `mvnw.cmd` para Maven. O Maven Wrapper já está incluído no repositório.

API: `http://localhost:8080/api/v1`. Frontend permitido: `http://localhost:5173`.
Banco local em `data/`, preservado após reinícios. Testes usam H2 em memória.
Não apagar `data/` para resolver migrações sem entender a consequência para os dados.

## Configuração

| Variável | Padrão |
| --- | --- |
| `SERVER_PORT` | `8080` |
| `DB_URL` | `jdbc:h2:file:./data/dearfuture` |
| `DB_USERNAME` | `sa` |
| `DB_PASSWORD` | vazia, somente para demonstração local |
| `CORS_ORIGINS` | `http://localhost:5173` (múltiplas origens separadas por vírgula) |
| `JWT_PUBLIC_KEY` | `file:./secrets/public.pem` |
| `JWT_PRIVATE_KEY` | `file:./secrets/private.pem` |

Spring não carrega um `.env` automaticamente nesta configuração. Exportar variáveis no terminal ou configurar a IDE.
Não versionar chaves privadas, tokens, cartas reais, senhas ou o banco.
Testes locais também exigem executar o script de chaves. O CI gera chaves descartáveis.

## Autenticação e privacidade

As senhas são armazenadas como hash PBKDF2. O login retorna um JWT assinado com RSA, enviado nas requisições protegidas como `Authorization: Bearer <token>`.

Todas as rotas de cápsulas exigem autenticação e limitam as consultas ao proprietário. Uma cápsula inexistente ou de outra conta retorna `404`. A tentativa de ler a própria carta antes da abertura retorna `409`.

Tokens duram 15 minutos, sem refresh token. O frontend deve manter token somente em memória.
Logout no frontend descarta token e dados; token previamente copiado permanece válido até expirar.
Sem recuperação de senha, administração ou compartilhamento no MVP.
A carta só é liberada ao proprietário no instante de abertura ou depois dele.
As respostas de criação, listagem e detalhes não incluem o texto da carta, mesmo depois da abertura. O status `SEALED` ou `AVAILABLE` é calculado a cada consulta.

## Endpoints

Todos os caminhos abaixo usam o prefixo `/api/v1`.

| Método | Caminho | Resultado |
| --- | --- | --- |
| `POST` | `/auth/register` | Cadastrar uma conta (`201`). |
| `POST` | `/auth/login` | Validar credenciais e emitir o token (`200`). |
| `GET` | `/auth/me` | Consultar o usuário autenticado (`200`). |
| `POST` | `/capsules` | Criar uma cápsula e retornar resumo e header `Location` (`201`). |
| `GET` | `/capsules` | Listar os resumos das próprias cápsulas (`200`). |
| `GET` | `/capsules/{id}` | Consultar o resumo de uma cápsula própria (`200`). |
| `GET` | `/capsules/{id}/message` | Ler a carta após a abertura (`200`). |

O contrato completo, com payloads e respostas de erro, está em [docs/api.md](docs/api.md).
A validação deve incluir duas contas e chamada direta à API, além da interface.
A demonstração local não deve ser publicada sem HTTPS e controles adicionais de acesso/login.

## Testes

Execute `./mvnw verify` para compilar, testar e empacotar a aplicação. A suíte cobre regras de domínio, serviços, persistência, endpoints, autenticação e o fluxo integrado com duas contas. O relógio controlado verifica o bloqueio antes da abertura e a liberação no instante exato.

O GitHub Actions executa a verificação em pull requests e em pushes na `main`, com Java 21 e chaves descartáveis de teste.

## Equipe

- Aline Silva Oliveira de Figueiredo Lima
- Mateus Cavalcante de Lima
- José Vasconcelos de Carvalho Neto
- Rafaella Porto
- Romulo Frade Cardoso Fernandes

Cada integrante trabalha em branch própria, com commits individuais e PRs revisados.
