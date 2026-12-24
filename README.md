# 📄 Gerador de Contratos (API)

[![CI](https://github.com/dev-Leirbag/gerador-contratos/actions/workflows/maven.yml/badge.svg)](https://github.com/dev-Leirbag/gerador-contratos/actions/workflows/maven.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.0.8-brightgreen)

API REST **multiempresa** que lê o RG ou a CNH do cliente com OCR, cadastra o cliente e gera o **contrato em PDF**, pronto para baixar.

> ✅ **Versão 1 da API concluída.** Os próximos passos são melhorias e o front-end, que ainda vai ser definido. Veja os [próximos passos](#️-próximos-passos).

## 📑 Sumário

- [O que é](#-o-que-é)
- [Funcionalidades](#-funcionalidades)
- [Tecnologias](#-tecnologias)
- [Arquitetura](#️-arquitetura)
- [Segurança, multiempresa e LGPD](#-segurança-multiempresa-e-lgpd)
- [Endpoints](#-endpoints)
- [Modelo de dados](#️-modelo-de-dados)
- [Como rodar](#-como-rodar)
- [Como usar: do documento ao PDF](#-como-usar-do-documento-ao-pdf)
- [Com AWS ou de graça](#️-com-aws-ou-de-graça)
- [Imagem Docker e produção](#-imagem-docker-e-produção)
- [Testes](#-testes)
- [Banco de dados e migrations](#-banco-de-dados-e-migrations)
- [CI](#️-ci)
- [Como contribuir](#-como-contribuir)
- [Próximos passos](#️-próximos-passos)

## 🎯 O que é

Preencher contrato à mão é lento e erra fácil: o CPF sai com um dígito trocado, a data de nascimento vai no lugar da data de expedição... Esta API automatiza isso:

```mermaid
flowchart LR
    A[📷 Foto do RG ou da CNH<br/>frente e verso] --> B[🔎 OCR lê os dados]
    B --> C[✍️ Usuário confere<br/>e corrige]
    C --> D[👤 Cliente cadastrado]
    D --> E[📝 Contrato criado]
    E --> F[📄 PDF gerado<br/>e guardado]
    F --> G[⬇️ Link de download]
```

1. O usuário da empresa envia a foto do documento do cliente (frente e verso).
2. O **OCR** lê os campos (nome, CPF, RG, órgão emissor, datas, nome da mãe e naturalidade) e diz quais precisam de revisão.
3. O usuário confere, corrige e cadastra o cliente.
4. A API confere as regras, responde na hora e **gera o contrato em PDF** em segundo plano, com JasperReports.
5. O download é por um link temporário, que vale 10 minutos.

Cada **empresa** (tenant) só enxerga os próprios clientes, contratos e arquivos.

## ✨ Funcionalidades

- **Login com JWT** e três perfis:
  - `SUPER_ADMIN`: opera a plataforma e cadastra as empresas;
  - `ADMIN`: administra a própria empresa e cadastra os usuários dela;
  - `OPERADOR`: o dia a dia (clientes, documentos e contratos).

  Quem tem um perfil também tem os de baixo: o `SUPER_ADMIN` também faz o que o `ADMIN` e o `OPERADOR` fazem.
- **Multiempresa:** a empresa vem do token, nunca de um parâmetro que o usuário possa trocar.
- **Cadastro** de empresas, usuários e clientes, com validação de CPF e CNPJ. Uma empresa nova já nasce com o primeiro `ADMIN`, numa transação só: ou cria os dois, ou nenhum.
- **Tipo de contrato conferido na criação:** só é aceito um tipo que tenha um modelo `.jrxml`.
- **Leitura do documento (OCR)** do RG e da CNH:
  - junta a frente e o verso, ficando com o valor mais confiável de cada campo;
  - confere o dígito verificador do CPF e se as datas fazem sentido (nascimento no futuro, expedição antes do nascimento);
  - marca com `"revisar": true` o que o usuário precisa conferir. O nome da mãe vai sempre para revisão;
  - pode **cadastrar o cliente direto do documento**, quando a leitura é confiável. O nome da mãe fica para conferir, e o contrato só sai depois disso;
  - recusa o arquivo errado (vazio, maior que 5 MB, ou que não seja JPG, PNG ou PDF) **antes** de chamar o OCR;
  - tem limite de 50 leituras por empresa por dia, para ninguém gastar todos os créditos.
- **Contratos:** criar, listar (com filtro por status e paginação), gerar o PDF, baixar, assinar e cancelar.
- **Assinatura com prova:** a empresa envia o PDF assinado e digitalizado. A API guarda o arquivo junto com o original e registra quem enviou, quando e o *hash* (SHA-256) dos dois, a "impressão digital" que mostra se um arquivo foi trocado depois.
- **Geração do PDF em segundo plano**, com JasperReports e uma fila no RabbitMQ: ninguém fica esperando. Se der erro, o contrato fica em `ERRO`, com o motivo, e dá para tentar de novo.
- **Dois jeitos de rodar:** com a AWS (Textract e S3) ou **de graça** (Tesseract e disco local), trocando só a configuração.
- **Swagger** separado por abas. Depois do login, o token vale sozinho para todas as abas.
- **Erros padronizados** no formato [Problem Details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457).

## 🧰 Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.0.8 (Web MVC, Data JPA, Security, Validation) |
| Banco de dados | PostgreSQL 17 (local com Docker Compose) e Flyway para as migrations |
| Segurança | Spring Security com JWT (OAuth2 Resource Server, HS256) |
| PDF | JasperReports 7.1.1 e PDFBox 3 |
| Fila | RabbitMQ 4 (Spring AMQP) |
| OCR | Amazon Textract **ou** Tesseract (Tess4J) |
| Armazenamento | Amazon S3 (link pré-assinado) **ou** disco local |
| Documentação | springdoc-openapi 3 (Swagger UI) |
| Produtividade | Lombok e MapStruct 1.6.3 |
| Testes | JUnit 5, Mockito, Testcontainers (PostgreSQL e RabbitMQ de verdade) e ArchUnit |
| CI | GitHub Actions |

## 🏛️ Arquitetura

O projeto segue a **arquitetura hexagonal** (ports and adapters). As regras de negócio ficam no centro, em Java puro, sem Spring e sem JPA. Tudo o que fala com o mundo de fora (HTTP, banco, AWS, PDF) fica nas bordas, nos **adapters**.

```mermaid
flowchart LR
    subgraph IN [Adapters de entrada]
        C[Controllers REST]
        FC[Consumidor da fila]
        S[Interfaces dos services<br/>+ DTOs e mappers]
    end
    subgraph CORE [Núcleo: Java puro]
        SI[Services<br/>ClienteServiceImpl, GeracaoContratoServiceImpl...]
        D[Domínio<br/>Cliente, Contrato, Tenant, Usuario]
        P[Ports de saída<br/>interfaces]
    end
    subgraph OUT [Adapters de saída]
        DB[(PostgreSQL<br/>JPA)]
        OCR[OCR<br/>Textract ou Tesseract]
        PDF[PDF<br/>JasperReports]
        ARM[Arquivos<br/>S3 ou disco local]
        FILA[Fila<br/>RabbitMQ]
        SEG[Senha e token<br/>BCrypt e JWT]
    end
    C --> S --> SI
    FC --> S
    SI --> D
    SI --> P
    P -. implementada por .-> DB & OCR & PDF & ARM & FILA & SEG
```

```
src/main/java/br/com/autodoc/api
├─ application/                ← o núcleo: não conhece Spring, JPA nem AWS
│  ├─ domain/                  ← entidades de negócio, regras e exceções (Cliente, Contrato, Tenant...)
│  ├─ ports/out/               ← o que o núcleo precisa do mundo de fora (interfaces)
│  └─ service/                 ← as implementações dos services (sem @Service: os beans ficam no ServicesConfig)
├─ adapters/
│  ├─ fila/                    ← a mensagem da fila, usada por quem publica e por quem consome
│  ├─ in/
│  │  ├─ controller/           ← endpoints REST: só recebem e chamam o service
│  │  ├─ fila/                 ← o consumidor: recebe a mensagem e chama o service
│  │  ├─ service/              ← as interfaces dos services, que falam DTO
│  │  └─ web/                  ← DTOs, mappers (MapStruct), tratamento de erros e o tenant do token
│  └─ out/
│     ├─ persistence/          ← entidades JPA, repositórios e os adapters do banco
│     ├─ ocr/                  ← Textract, Tesseract e o OCR desligado
│     ├─ pdf/                  ← JasperReports
│     ├─ armazenamento/        ← S3 e disco local
│     ├─ fila/                 ← publica no RabbitMQ
│     └─ security/             ← BCrypt e JWT
└─ infra/config/               ← a montagem: beans dos services, segurança, Swagger, AWS
```

**As regras são conferidas pelo build.** O [ArchUnit](src/test/java/br/com/autodoc/api/ArquiteturaTest.java) quebra o teste se alguém, por exemplo:

- fizer o núcleo depender de Spring, JPA ou de um adapter de saída;
- fizer um controller usar uma classe de domínio, em vez de um DTO;
- fizer um adapter chamar a implementação de um service, em vez da interface;
- criar uma port que não seja interface;
- fugir do padrão de nomes (`...Entity` com `@Entity`, `...Repository`, `...Mapper`, `...DTO`).

**Trocar uma tecnologia não mexe no núcleo.** O OCR e o armazenamento têm duas implementações cada, e a escolha é só configuração (veja [Com AWS ou de graça](#️-com-aws-ou-de-graça)).

## 🔐 Segurança, multiempresa e LGPD

- **Token JWT** com o usuário, a empresa (`tenantId`) e o perfil. O token vence em 60 minutos.
- **A empresa vem do token.** Todas as consultas filtram por ela, e um recurso de outra empresa responde **404**, e não 403, para nem revelar que ele existe.
- **Quem cria empresas** é só o `SUPER_ADMIN`. O primeiro é criado pela própria API na primeira subida: o `admin@teste.com` no profile `dev`, e o seu em produção (veja [Imagem Docker e produção](#-imagem-docker-e-produção)). O `POST /usuarios` recusa esse perfil com **422**, seja quem for que pediu: senão, o administrador de uma empresa poderia dar a si mesmo o acesso a todas.
- **Senhas** guardadas com BCrypt. O segredo do JWT vem de variável de ambiente e nunca vai para o Git.
- **Os logs** mostram a empresa de cada requisição (`INFO [tenant=3]`), mas nunca o CPF, o RG ou o nome da mãe.
- **As fotos dos documentos não são salvas**: elas só existem durante a requisição.
- **Os PDFs** ficam num bucket privado, e o download é por um link que expira em 10 minutos. No disco local, o download passa por um endpoint que exige o token e confere a empresa.

## 📡 Endpoints

Todos exigem o header `Authorization: Bearer <token>`, menos o login. A documentação completa, com os campos de cada um, fica no Swagger.

| Aba | Método | Caminho | O que faz |
|---|---|---|---|
| Login | `POST` | `/auth/login` | Recebe e-mail e senha e devolve o token |
| Login | `GET` | `/auth/me` | Devolve o usuário logado, com o perfil e a empresa |
| Empresa | `POST` | `/tenants` | Cadastra uma empresa e o primeiro administrador dela (só `SUPER_ADMIN`) |
| Empresa | `GET` | `/tenants` | Lista todas as empresas (só `SUPER_ADMIN`; `pagina`, `tamanho`) |
| Usuário | `POST` | `/usuarios` | Cadastra um usuário na sua empresa (só `ADMIN`) |
| Usuário | `GET` | `/usuarios` | Lista os usuários da sua empresa (só `ADMIN`; `pagina`, `tamanho`) |
| Cliente | `POST` | `/clientes` | Cadastra um cliente |
| Cliente | `GET` | `/clientes` | Lista os clientes (`pagina`, `tamanho`) |
| Cliente | `GET` | `/clientes/{id}` | Busca um cliente |
| Cliente | `PUT` | `/clientes/{id}` | Atualiza um cliente |
| Cliente | `POST` | `/clientes/a-partir-do-documento` | Lê o documento e já cadastra o cliente (multipart: `frente`, `verso` opcional e `tipo`) |
| Cliente | `PATCH` | `/clientes/{id}/conferir-nome-mae` | Marca o nome da mãe como conferido (`nomeMae`: o lido ou o corrigido) |
| Documento | `POST` | `/documentos/extracao` | Lê o RG ou a CNH (multipart: `frente`, `verso` opcional e `tipo`) |
| Contrato | `POST` | `/contratos` | Cria um contrato `PENDENTE` |
| Contrato | `GET` | `/contratos` | Lista os contratos (`status`, `pagina`, `tamanho`) |
| Contrato | `GET` | `/contratos/{id}` | Busca um contrato |
| Contrato | `GET` | `/contratos/tipos` | Lista os tipos de contrato que têm modelo |
| Contrato | `POST` | `/contratos/{id}/gerar` | Põe a geração do PDF na fila e responde 202, com o contrato `GERANDO` |
| Contrato | `GET` | `/contratos/{id}/download` | Devolve o link de download e quando ele expira. Com `?versao=assinado`, o do PDF assinado |
| Contrato | `POST` | `/contratos/{id}/assinar` | Recebe o PDF assinado (multipart: `arquivo`, até 10 MB) e registra quem e quando |
| Contrato | `POST` | `/contratos/{id}/cancelar` | Cancela |
| Arquivo | `GET` | `/arquivos?chave=...` | Baixa o PDF guardado no disco local |

**Os erros** vêm sempre no mesmo formato:

```json
{ "status": 422, "title": "Regra de negócio", "detail": "O cliente precisa ser maior de idade", "instance": "/contratos/42/gerar" }
```

| Status | Quando |
|---|---|
| 400 | Campo obrigatório faltando ou inválido (a resposta lista os campos) |
| 401 | Sem token, token vencido ou login errado |
| 403 | Logado, mas sem o perfil exigido |
| 404 | Não existe, ou é de outra empresa |
| 409 | O banco recusou um registro duplicado (rede de segurança para duas requisições iguais ao mesmo tempo) |
| 422 | Regra de negócio (CNPJ, CPF ou e-mail já cadastrado, cliente menor de idade, documento vencido, contrato no status errado...) |
| 500 | Erro inesperado. Os detalhes ficam só no log |

## 🗄️ Modelo de dados

| Tabela | O que guarda |
|---|---|
| `tb_tenant` | A empresa: nome fantasia, CNPJ e se está ativa |
| `tb_usuario` | Quem acessa o sistema: nome, e-mail, senha (BCrypt) e perfil |
| `tb_cliente` | Os dados do documento: nome, CPF, RG, órgão emissor, datas, nome da mãe e naturalidade. A data de validade é opcional, porque o RG não tem |
| `tb_contrato` | O contrato: tipo, status, chave do PDF e o motivo do erro, se houver. Na assinatura: a chave do PDF assinado, quem, quando e o hash dos dois arquivos |

Todas as tabelas têm `tenant_id`, `criado_em` e `atualizado_em`. O CPF é único **por empresa**: o mesmo CPF pode ser cliente de empresas diferentes. No cliente, o `nome_mae_conferido` diz se falta conferir o nome da mãe.

**O ciclo de vida do contrato:**

```mermaid
stateDiagram-v2
    [*] --> PENDENTE: criar
    PENDENTE --> GERANDO: gerar
    ERRO --> GERANDO: gerar de novo
    GERANDO --> GERADO: PDF guardado
    GERANDO --> ERRO: falha no PDF, no armazenamento ou na fila
    GERADO --> ASSINADO: enviar o PDF assinado
    PENDENTE --> CANCELADO: cancelar
    GERADO --> CANCELADO: cancelar
    ERRO --> CANCELADO: cancelar
    ASSINADO --> [*]
    CANCELADO --> [*]
```

Para gerar, a empresa precisa estar ativa, e o cliente precisa ser maior de idade e ter o documento dentro da validade (o RG não tem validade, então sempre passa). Se alguma regra falhar, nada muda e o contrato continua como estava.

**A geração em segundo plano:**

```mermaid
sequenceDiagram
    participant U as Usuário
    participant A as API
    participant F as RabbitMQ
    participant C as Consumidor (na própria API)
    U->>A: POST /contratos/1/gerar
    A->>A: confere as regras e salva GERANDO
    A->>F: { contratoId, tenantId }
    F-->>A: guardei
    A-->>U: 202, GERANDO
    F->>C: entrega a mensagem
    C->>C: gera e guarda o PDF, salva GERADO (ou ERRO)
    U->>A: GET /contratos/1 (até sair do GERANDO)
```

- **Mensagem repetida:** a fila pode entregar a mesma duas vezes. Um contrato que não está mais `GERANDO` é ignorado.
- **O consumidor falhou** (o banco fora do ar, por exemplo): são 3 tentativas. Depois, a mensagem vai para a fila `contratos.geracao.falhas`, e o contrato fica em `ERRO`.
- **RabbitMQ fora do ar:** o contrato fica em `ERRO` na hora, e o resto da API continua funcionando.
- **A mensagem só tem ids:** nenhum dado pessoal passa pela fila.

## 🚀 Como rodar

### Pré-requisitos

- **JDK 21**
- **Docker Desktop**, para o banco local e para os testes
- **Maven** é opcional, porque o projeto tem o Maven Wrapper (`mvnw`)
- **IntelliJ IDEA**, recomendado
- Uma conta na **AWS** é opcional: dá para rodar [de graça](#️-com-aws-ou-de-graça)

Todos os comandos são rodados **na raiz do repositório**.

### 1. Crie o arquivo `.env` na raiz

```properties
DATABASE_URL=jdbc:postgresql://localhost:5431/GeradorContrato
DATABASE_USER=seu_usuario
DATABASE_PASSWORD=sua_senha
SERVER_PORT=8082
SPRING_PROFILES_ACTIVE=dev
JWT_SEGREDO=troque-por-um-segredo-com-pelo-menos-32-caracteres
ADMIN_SENHA_INICIAL=troque-por-uma-senha
RABBITMQ_USER=gerador
RABBITMQ_PASSWORD=troque-por-outra-senha
OCR_PROVIDER=aws
STORAGE_PROVIDER=s3
AWS_ACCESS_KEY_ID=a-chave-do-usuario-do-projeto-na-aws
AWS_SECRET_ACCESS_KEY=o-segredo-dessa-chave
AWS_REGION=us-east-1
S3_BUCKET=nome-do-bucket-dos-contratos
```

| Variável | Para que serve |
|---|---|
| `DATABASE_*` | A conexão com o banco. O Docker Compose usa o mesmo usuário e a mesma senha para criar o banco |
| `SERVER_PORT` | A porta da API (o padrão é 8082) |
| `SPRING_PROFILES_ACTIVE` | `dev` liga o Swagger, mostra o SQL no log e cria o primeiro usuário |
| `JWT_SEGREDO` | Assina os tokens de login (mínimo de 32 caracteres) |
| `ADMIN_SENHA_INICIAL` | A senha do primeiro `SUPER_ADMIN`. No profile `dev`, ele é o `admin@teste.com` |
| `RABBITMQ_USER` e `RABBITMQ_PASSWORD` | O acesso à fila. O Docker Compose cria o RabbitMQ com eles. O endereço padrão é `localhost:5672` (para mudar: `RABBITMQ_HOST` e `RABBITMQ_PORT`) |
| `CORS_ORIGENS` | Opcional. O endereço do front, se for diferente do da API (veja [Imagem Docker e produção](#-imagem-docker-e-produção)) |
| `OCR_PROVIDER` | `aws` (Textract) ou `tesseract` (grátis) |
| `STORAGE_PROVIDER` | `s3` (AWS) ou `local` (grátis) |
| `AWS_*` e `S3_BUCKET` | Só para quem usa a AWS |

> Escreva os valores **sem aspas**: nem toda ferramenta tira as aspas, e a AWS recusa, por exemplo, a região `"us-east-1"`.

O `.env` está no `.gitignore`, então **nunca vai para o GitHub**.

### 2. Suba o banco e a fila

```powershell
docker compose up -d
```

Isso sobe o container `GeradorContrato` com o PostgreSQL 17 na porta **5431** (e não na 5432 padrão, para não brigar com um PostgreSQL que já esteja instalado na máquina), e o `GeradorContratoFila` com o RabbitMQ na porta **5672**.

O painel da fila fica em **http://localhost:15672** (entre com o `RABBITMQ_USER` e o `RABBITMQ_PASSWORD`): em **Queues**, dá para ver as mensagens passando.

### 3. Rode a aplicação

O Spring **não lê o `.env` sozinho**. Passe as mesmas variáveis para a aplicação:

- **No IntelliJ:** em **Run → Edit Configurations**, abra a configuração da classe `ApiGeradorContratosApplication`, preencha as variáveis do `.env` em **Environment variables** e dê o play.
- **No PowerShell:** carregue o `.env` e rode com o Maven Wrapper:

  ```powershell
  Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=]+)=(.*)$') { Set-Item "env:$($matches[1].Trim())" $matches[2] } }
  .\mvnw.cmd spring-boot:run
  ```

A API sobe em `http://localhost:8082`. Na subida, o **Flyway** aplica as migrations novas, e o **Hibernate** confere se cada entidade bate com a tabela (`ddl-auto=validate`). Se faltar alguma coluna, a aplicação não sobe, e o erro diz qual é.

### 4. Abra o Swagger (profile `dev`)

Abra **http://localhost:8082/swagger-ui.html**. Os endpoints ficam separados nas abas **Login**, **Empresa**, **Usuário**, **Cliente**, **Contrato**, **Documento** e **Arquivo**.

1. Na aba **Login**, execute o `POST /auth/login` com o usuário `admin@teste.com` e a senha do `ADMIN_SENHA_INICIAL`. Ele é `SUPER_ADMIN` e também administra a "Empresa Teste", criada junto com ele.
2. Pronto: o token da resposta já vale para todas as abas (não precisa colar no **Authorize**) e continua valendo se você recarregar a página.

Fora do profile `dev`, o Swagger fica desligado (a página devolve 404).

## 🧭 Como usar: do documento ao PDF

O passo a passo que o front vai seguir, com o token do login no header `Authorization: Bearer <token>`:

**1. Ler o documento.** Envie a frente e, no caso do RG, o verso:

```http
POST /documentos/extracao
Content-Type: multipart/form-data

frente=<foto>   verso=<foto>   tipo=RG
```

A resposta traz cada campo com o valor lido, a confiança do OCR (de 0 a 100) e se o usuário precisa conferir:

```json
{
  "nomeCompleto": { "valor": "MARIA DA SILVA", "confianca": 98.5, "revisar": false },
  "cpf":          { "valor": "52998224725",    "confianca": 99.1, "revisar": false },
  "nomeMae":      { "valor": "ANA DA SILVA",   "confianca": 96.0, "revisar": true  }
}
```

**2. Cadastrar o cliente** com os dados conferidos:

```http
POST /clientes
{ "nomeCompleto": "Maria da Silva", "cpf": "52998224725", "rg": "123456789", "orgaoEmissor": "SSP/SP",
  "dataEmissao": "2019-09-18", "dataValidade": "2029-09-18", "dataNascimento": "1990-05-21",
  "nomeMae": "Ana da Silva", "naturalidade": "São Paulo - SP" }
```

**Ou os dois passos de uma vez:** `POST /clientes/a-partir-do-documento`, com o mesmo envio do passo 1:

- **Leitura confiável:** 201 com o cliente cadastrado e `"nomeMaeConferido": false`. Antes do contrato, confira o nome da mãe com `PATCH /clientes/1/conferir-nome-mae` e `{ "nomeMae": "Ana da Silva" }`.
- **Algo a conferir:** 422 com `camposParaRevisar` e `dadosLidos` (o mesmo formato do passo 1), e nada é salvo. Confira e cadastre pelo passo 2.

O Tesseract não dá nota por campo, então com ele tudo vai para revisão: o cadastro direto só acontece com o Textract.

**3. Criar o contrato:**

```http
POST /contratos
{ "tipoContrato": "PRESTACAO_SERVICO", "clienteId": 1 }
```

**4. Gerar o PDF:** `POST /contratos/1/gerar` responde **202** na hora, com o status `GERANDO`. O PDF sai em segundo plano: consulte o `GET /contratos/1` até o status virar `GERADO` (ou `ERRO`, com o `motivoErro`).

**5. Baixar:** `GET /contratos/1/download` devolve o link e quando ele expira:

```json
{ "url": "https://...", "expiraEm": "2026-09-29T15:10:00" }
```

**6. Assinar:** `POST /contratos/1/assinar` (multipart) com o PDF assinado e digitalizado no campo `arquivo`. A resposta traz `assinadoPor` e `assinadoEm`. Para baixar esse arquivo: `GET /contratos/1/download?versao=assinado`. Sem o parâmetro, vem o original.

**Os modelos de contrato** ficam em [`src/main/resources/templates/contratos`](src/main/resources/templates/contratos), um `.jrxml` por tipo. O tipo `PRESTACAO_SERVICO` usa o `prestacao_servico.jrxml`. Para mudar o layout, abra o arquivo no **Jaspersoft Studio**. Para criar um tipo novo, crie um `.jrxml` com o nome do tipo em minúsculas: ele já aparece no `GET /contratos/tipos`.

## ☁️ Com AWS ou de graça

O OCR e o armazenamento dos PDFs têm duas versões. A troca é só pela variável, sem mexer em nenhuma classe:

| Variável | Com AWS (padrão) | De graça, na sua máquina |
|---|---|---|
| `OCR_PROVIDER` | `aws`: Amazon Textract, mais preciso | `tesseract`: precisa do Tesseract instalado |
| `STORAGE_PROVIDER` | `s3`: bucket privado e link pré-assinado | `local`: PDFs na pasta `./arquivos`, fora do Git |

Sem AWS, as variáveis `AWS_*` e `S3_BUCKET` não são usadas. Dá para misturar, por exemplo Textract com disco local.

**Com AWS:** crie um usuário IAM com permissão só para o Textract (`AnalyzeDocument`) e para o bucket (`PutObject`, `GetObject` e `DeleteObject`). Depois preencha `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION` e `S3_BUCKET`. O bucket deve ficar **privado**.

**Tesseract:** instale pelo instalador do projeto UB-Mannheim e marque o idioma **Portuguese**. Se instalou fora de `C:/Program Files/Tesseract-OCR`, informe a pasta `tessdata` em `TESSERACT_TESSDATA`. A leitura é menos precisa que a do Textract, então todos os campos voltam com `"revisar": true`.

**Disco local:** o link de download vira `/arquivos?chave=...`, um endpoint da própria API que exige o token e só entrega os arquivos da sua empresa. Para usar outra pasta, informe `STORAGE_LOCAL_PASTA`.

## 🐳 Imagem Docker e produção

A imagem tem só o JRE e o `.jar`, roda com um usuário que não é o root e usa o profile `prod` (sem o Swagger e sem o SQL no log). Para gerar e rodar na sua máquina, com o banco do Docker Compose:

```powershell
docker build -t gerador-contratos-api .
docker run --rm --name gerador-contratos-api -p 8082:8082 --env-file .env -e SPRING_PROFILES_ACTIVE=prod `
  -e DATABASE_URL=jdbc:postgresql://host.docker.internal:5431/GeradorContrato `
  -e RABBITMQ_HOST=host.docker.internal gerador-contratos-api
curl.exe http://localhost:8082/actuator/health      # {"status":"UP"}
```

- **O `.env` nunca entra na imagem.** Em produção, os segredos são variáveis de ambiente do servidor.
- **O primeiro acesso:** com o banco vazio, a API cria a primeira empresa e o primeiro `SUPER_ADMIN` a partir de quatro variáveis: `ADMIN_EMAIL`, `ADMIN_SENHA_INICIAL`, `EMPRESA_NOME` e `EMPRESA_CNPJ`.
  - Se faltar alguma, a API sobe, e o log diz qual falta. Se o CNPJ ou o e-mail for inválido, ela não sobe, e o log explica.
  - Depois que existe uma empresa, elas são ignoradas: reiniciar não cria outro usuário nem troca a senha. Pode apagá-las do servidor depois do primeiro login.
- **A saúde:** o `GET /actuator/health` responde sem token. É o único endpoint do Actuator que existe. Ele fica `DOWN` se o banco cair, mas não se o RabbitMQ cair, porque aí só a geração do PDF para.
- **Para parar**, dê tempo de as requisições em andamento terminarem: `docker stop -t 30 gerador-contratos-api`. A API espera até 20 segundos, e o padrão do Docker é matar o container em 10.
- **O RabbitMQ contratado** (CloudAMQP, Amazon MQ...) costuma pedir `RABBITMQ_SSL=true`, `RABBITMQ_PORT=5671` e o `RABBITMQ_VHOST` da conta.
- **Atrás de um proxy**, a API usa o `X-Forwarded-Proto` e o `X-Forwarded-For`. Deixe a porta 8082 acessível só para o proxy, senão qualquer um inventa esses headers.
- **O front noutro endereço (CORS):** se o front ficar em `https://app.meudominio.com` e a API em `https://api.meudominio.com`, informe `CORS_ORIGENS=https://app.meudominio.com` (mais de um: separe por vírgula). Só esses endereços podem chamar a API pelo navegador, e um valor com `*` ou com barra no fim não deixa a API subir. Com o mesmo endereço para os dois, deixe vazio.
- **Com `STORAGE_PROVIDER=local`**, os PDFs somem junto com o container. Para guardar, acrescente `-v contratos-pdf:/app/arquivos`.
- **O `OCR_PROVIDER=tesseract` não funciona na imagem**, porque ela não tem o Tesseract instalado. Em produção, use o `aws`.

## 🧪 Testes

Com o **Docker Desktop aberto**:

```powershell
.\mvnw.cmd verify
```

São mais de 300 testes, de três tipos:

| Tipo | O que testa | Exemplo |
|---|---|---|
| Unidade | Domínio e services com mocks, sem Spring e sem banco | `ContratoServiceImplTest` |
| Integração | Banco de verdade (Testcontainers), HTTP com segurança e o fluxo completo | `GerarContratoFluxoTest` |
| Arquitetura | As regras da arquitetura hexagonal e o padrão de nomes | `ArquiteturaTest` |

O **Testcontainers** sobe um PostgreSQL 17 descartável, o Flyway aplica as migrations, os testes rodam e o container é apagado no final. Para criar um teste de integração novo, estenda a `TesteIntegracaoBase`: ela já cuida do container e da conexão.

**Os testes nunca chamam a AWS** (nem gastam créditos). O Textract e o S3 são simulados com mocks, e os testes de integração usam um armazenamento em memória. A fila também é falsa (gera o PDF na hora), menos no `FilaDeGeracaoFluxoTest`, que sobe um RabbitMQ descartável.

> Se aparecer `Could not find a valid Docker environment`, o Docker Desktop está fechado.

### Teste com o S3 de verdade (opcional)

Para conferir o bucket de verdade (o link temporário baixa o arquivo, expira, e a URL sem assinatura é negada), carregue o `.env` e rode só esse teste:

```powershell
Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=]+)=(.*)$') { Set-Item "env:$($matches[1].Trim())" $matches[2] } }
$env:TESTAR_AWS="true"
.\mvnw.cmd test -Dtest=S3ArmazenamentoAdapterAwsTest
```

Cada execução custa uma fração de centavo dos créditos.

## 🐘 Banco de dados e migrations

As migrations ficam em `src/main/resources/db/migration`, no formato `V<número>__descricao.sql`.

> ⚠️ **Nunca edite uma migration que já está na `main`.** O Flyway guarda o que já foi executado e vai recusar o arquivo alterado. Toda mudança no banco vira uma **migration nova**.

```powershell
# Ver as tabelas
docker exec -it GeradorContrato psql -U seu_usuario -d GeradorContrato -c "\d"

# Ver quais migrations já rodaram
docker exec -it GeradorContrato psql -U seu_usuario -d GeradorContrato -c "SELECT version, description, success FROM flyway_schema_history;"

# Apagar o banco e a fila locais e começar do zero (APAGA TODOS OS DADOS)
docker compose down -v
```

## ⚙️ CI

O workflow [`.github/workflows/maven.yml`](.github/workflows/maven.yml) roda em **todo PR para a `main`**: compila o projeto e roda todos os testes (`mvn -B verify`), inclusive os de integração e os de arquitetura. Só faça o merge com o CI verde.

## 🤝 Como contribuir

As tasks ficam no [board do projeto](https://github.com/users/dev-Leirbag/projects/3). O fluxo:

1. Escolha uma task em **🟢 Pronta para começar**.
2. Converta em issue, para ganhar o número `#N`, e mova para **🔨 Em andamento**.
3. Crie a branch a partir da `main`.
4. Faça os commits no formato `[TIPO] #N: descrição`, um commit por parte da funcionalidade.
5. Abra o PR com `Closes #N` na descrição e mova o card para **👀 Em revisão**.
6. Depois do review e com o CI verde, use **Squash and merge**.

| Tipo | Quando usar | Prefixo |
|---|---|---|
| ✨ Funcionalidade | O sistema passa a fazer algo novo | `FEAT` |
| 🐛 Correção de bug | Algo que deveria funcionar e não funciona | `FIX` |
| ♻️ Refatoração | Melhora o código sem mudar o que o sistema faz | `REFACTOR` |
| 🔧 Configuração | Dependências, banco, Docker, CI, testes de arquitetura | `CHORE` |
| 📝 Documentação | README e outros textos | `DOCS` |
| 🔍 Estudo | Pesquisa para tomar uma decisão | `SPIKE` |

**Uma task = um tipo.** Se achar um bug no meio de uma funcionalidade, crie outra task.

## 🗺️ Próximos passos

**Pronto na versão 1:**

- [x] Banco PostgreSQL com Flyway, Docker Compose e testes com Testcontainers no CI
- [x] Arquitetura hexagonal, com as regras conferidas pelo ArchUnit
- [x] Login com JWT, perfis e isolamento por empresa a partir do token
- [x] Cadastros de empresa, usuário e cliente, com tratamento de erros padronizado
- [x] Swagger separado por abas, com o token aplicado sozinho
- [x] Leitura do RG e da CNH com o Textract, frente e verso, e o endpoint de upload
- [x] Contrato em PDF com JasperReports, guardado no S3, e o fluxo completo de geração
- [x] Versões gratuitas do OCR (Tesseract) e do armazenamento (disco local)
- [x] Geração do PDF em segundo plano, com o RabbitMQ

**Ideias para as próximas versões** (o board é a fonte da verdade):

- [ ] Front-end (tecnologia ainda a definir)
- [ ] Mais tipos de contrato e modelos mais caprichados no Jaspersoft Studio
- [ ] Ajustar a leitura do Tesseract com fotos reais de RG e CNH
- [ ] Recuperar o contrato que ficar `GERANDO` se a API cair entre salvar e pôr na fila (*Transactional Outbox*)
- [ ] Limite de leituras guardado no banco (hoje ele zera quando a aplicação reinicia)
- [ ] Deploy
