# 📄 Gerador de Contratos (API)

API REST **multiempresa (multi-tenant)** para gerar contratos em PDF a partir dos dados do documento do cliente.

> 🚧 **Em desenvolvimento.** A base já está pronta: banco, migrations, entidades, testes e CI. Os endpoints ainda não existem. Veja o [roadmap](#-roadmap).

## 🎯 Como vai funcionar

1. Cada **empresa** (tenant) tem os seus usuários, com o perfil `ADMIN` ou `OPERADOR`.
2. O operador envia a foto ou o PDF do **documento do cliente**.
3. Um serviço de **OCR** extrai os dados (nome, CPF, RG, data de nascimento...) e cadastra o cliente.
4. A API **gera o contrato em PDF** e guarda o arquivo para download.

Os dados de cada empresa ficam isolados: toda tabela tem `tenant_id`, e uma empresa nunca enxerga os dados de outra.

## 🧰 Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.0.8 (Web MVC, Data JPA, Security, Validation) |
| Banco de dados | PostgreSQL 17, local com Docker Compose |
| Migrations | Flyway |
| Segurança | Spring Security com JWT (OAuth2 Resource Server) |
| Documentação | springdoc-openapi (Swagger UI, só no profile `dev`) |
| Produtividade | Lombok, MapStruct 1.5.5 |
| Testes | JUnit 5 e Testcontainers (PostgreSQL de verdade nos testes) |
| CI | GitHub Actions |
| Planejado | OCR na AWS (Textract/Rekognition), JasperReports, AWS S3 |

## 🏛️ Arquitetura

O projeto segue a **arquitetura hexagonal** (ports and adapters). O núcleo da aplicação não conhece Spring, JPA nem Lombok: ele só tem regras de negócio em Java puro.

```
src/main/java/br/com/autodoc/api
├─ application/
│  └─ domain/          ← regras de negócio: Tenant, Usuario, Cliente, Contrato e os enums
└─ adapters/
   ├─ in/
   │  ├─ dto/          ← o que entra e sai da API
   │  └─ mapper/       ← conversões entre DTO, domínio e entidade (MapStruct)
   └─ out/
      ├─ entities/     ← entidades JPA, uma por tabela
      └─ repository/   ← repositórios do Spring Data
```

A dependência sempre aponta **para dentro**: os adapters conhecem o domínio, e o domínio não conhece os adapters. A estrutura de pacotes ainda vai ganhar as ports e os casos de uso (veja o roadmap).

## 🗄️ Modelo de dados

| Tabela | O que guarda |
|---|---|
| `tb_tenant` | A empresa: nome fantasia, CNPJ e se está ativa |
| `tb_usuario` | Quem acessa o sistema: nome, e-mail, senha e perfil (`ADMIN` ou `OPERADOR`) |
| `tb_cliente` | Os dados do documento: nome, CPF, RG, órgão emissor, datas, nome da mãe e naturalidade |
| `tb_contrato` | O contrato: tipo, status, chave do PDF e motivo do erro, se houver |

Todas as tabelas têm `criado_em` e `atualizado_em`. O CPF é único **por empresa**: o mesmo CPF pode ser cliente de empresas diferentes.

Status do contrato:

| Status | Significado |
|---|---|
| `PENDENTE` | Criado, esperando a geração do PDF |
| `GERANDO` | O PDF está sendo gerado |
| `GERADO` | PDF pronto para download |
| `ERRO` | A geração falhou; o motivo fica em `motivo_erro` |
| `ASSINADO` | O cliente assinou (estado final) |
| `CANCELADO` | Cancelado (estado final) |

## ✅ Pré-requisitos

- **JDK 21**
- **Docker Desktop**, para o banco local e para os testes
- **Maven** é opcional: o projeto tem o Maven Wrapper (`mvnw`)
- **IntelliJ IDEA**, recomendado

## 🚀 Como rodar na sua máquina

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
AWS_ACCESS_KEY_ID=a-chave-do-usuario-do-projeto-na-aws
AWS_SECRET_ACCESS_KEY=o-segredo-dessa-chave
AWS_REGION=us-east-1
S3_BUCKET=nome-do-bucket-dos-contratos
OCR_PROVIDER=aws
STORAGE_PROVIDER=s3
```

> Escreva os valores **sem aspas**: nem toda ferramenta tira as aspas, e a AWS recusa, por exemplo, a região `"us-east-1"`.

O `.env` está no `.gitignore`, então **nunca vai para o GitHub**. O `JWT_SEGREDO` assina os tokens de login (mínimo de 32 caracteres) e o `ADMIN_SENHA_INICIAL` é a senha do primeiro usuário, criado só no profile `dev`. O Docker Compose lê esse arquivo para criar o usuário e a senha do banco.

> A porta é **5431**, e não a 5432 padrão, para não brigar com um PostgreSQL que já esteja instalado na máquina.

### 2. Suba o banco

```powershell
docker compose up -d
```

Isso sobe o container `GeradorContrato` com o PostgreSQL 17.

### 3. Rode a aplicação

O Spring **não lê o `.env` sozinho**. Passe as mesmas variáveis para a aplicação:

- **No IntelliJ:** em **Run → Edit Configurations**, abra a configuração de execução da aplicação (a classe `ApiGeradorContratosApplication`) e preencha as mesmas variáveis do `.env` em **Environment variables**. Depois é só dar o play.
- **No PowerShell:**

  ```powershell
  $env:DATABASE_URL="jdbc:postgresql://localhost:5431/GeradorContrato"
  $env:DATABASE_USER="seu_usuario"
  $env:DATABASE_PASSWORD="sua_senha"
  $env:SPRING_PROFILES_ACTIVE="dev"
  $env:JWT_SEGREDO="troque-por-um-segredo-com-pelo-menos-32-caracteres"
  $env:ADMIN_SENHA_INICIAL="troque-por-uma-senha"
  $env:AWS_ACCESS_KEY_ID="a-chave-do-usuario-do-projeto-na-aws"
  $env:AWS_SECRET_ACCESS_KEY="o-segredo-dessa-chave"
  $env:AWS_REGION="us-east-1"
  $env:S3_BUCKET="nome-do-bucket-dos-contratos"
  $env:OCR_PROVIDER="aws"
  $env:STORAGE_PROVIDER="s3"
  .\mvnw.cmd spring-boot:run
  ```

A API sobe em `http://localhost:8082`. Ao iniciar:

1. o **Flyway** aplica as migrations que ainda não rodaram;
2. o **Hibernate** confere se cada entidade bate com a tabela (`ddl-auto=validate`). Se faltar alguma coluna, a aplicação não sobe e o erro diz qual é.

No perfil `dev`, o SQL gerado aparece no log (`spring.jpa.show-sql=true`).

### 4. Faça login

Todos os endpoints exigem um token, menos o de login. No profile `dev`, a aplicação cria na subida a empresa "Empresa Teste" e o usuário `admin@teste.com` (perfil ADMIN), com a senha do `ADMIN_SENHA_INICIAL`.

```http
POST http://localhost:8082/auth/login
Content-Type: application/json

{ "email": "admin@teste.com", "senha": "<a senha do ADMIN_SENHA_INICIAL>" }
```

A resposta traz o `token`. Mande-o nas outras chamadas, no header `Authorization: Bearer <token>`. A empresa vem do próprio token: cada usuário só enxerga os dados da empresa dele. Nos logs, cada linha de uma requisição autenticada mostra a empresa, por exemplo `INFO [tenant=3]`.

### 5. Swagger (só no profile `dev`)

Com a aplicação rodando no profile `dev`, abra **http://localhost:8082/swagger-ui.html**. Os endpoints ficam separados em abas: **Login**, **Empresa**, **Usuário**, **Cliente**, **Contrato**, **Documento** e **Arquivo**.

1. Na aba **Login**, execute o `POST /auth/login`.
2. Pronto: o token da resposta já vale para todas as abas (não precisa colar no **Authorize**) e continua valendo se você recarregar a página.
3. Nas outras abas, é só executar: a empresa vem do token.

Fora do profile `dev`, o Swagger fica desligado (a página devolve 404).

### 6. Sem AWS (grátis)

O OCR e o armazenamento dos PDFs têm uma versão gratuita, que roda na sua máquina. Para trocar, mude só as variáveis, sem mexer em nenhuma classe:

| Variável | Com AWS | Sem AWS |
|---|---|---|
| `OCR_PROVIDER` | `aws` (Amazon Textract) | `tesseract` |
| `STORAGE_PROVIDER` | `s3` | `local` (PDFs na pasta `./arquivos`, fora do Git) |

Sem AWS, as variáveis `AWS_*` e `S3_BUCKET` não são usadas.

- **Tesseract:** instale pelo instalador do projeto UB-Mannheim e marque o idioma **Portuguese**, ou coloque o `por.traineddata` na pasta `tessdata`. Se instalou em outro lugar, informe a pasta em `TESSERACT_TESSDATA` (o padrão é `C:/Program Files/Tesseract-OCR/tessdata`). A leitura é menos precisa que a do Textract, então todos os campos voltam com `"revisar": true`.
- **Disco local:** o link de download vira `/arquivos?chave=...`, um endpoint da própria API que exige o token e só entrega os arquivos da sua empresa. Para usar outra pasta, informe `STORAGE_LOCAL_PASTA`.

## 🧪 Testes

Com o **Docker Desktop aberto**:

```powershell
.\mvnw.cmd verify
```

O **Testcontainers** sobe um PostgreSQL 17 descartável, o Flyway aplica todas as migrations, os testes rodam e o container é apagado no final. Assim, os testes usam o mesmo banco e as mesmas migrations da aplicação de verdade.

Para criar um teste de integração novo, estenda a classe `TesteIntegracaoBase`: ela já cuida do container e da conexão.

> Se aparecer `Could not find a valid Docker environment`, o Docker Desktop está fechado.

### Teste com a AWS de verdade (opcional)

Os testes normais **nunca** chamam a AWS: o S3 é simulado com mocks, e o CI não gasta créditos. Para conferir o bucket de verdade (o link temporário baixa o arquivo, expira e a URL sem assinatura é negada), carregue o `.env` e rode só esse teste:

```powershell
Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=]+)=(.*)$') { Set-Item "env:$($matches[1].Trim())" $matches[2] } }
$env:TESTAR_AWS="true"
.\mvnw.cmd test -Dtest=S3ArmazenamentoAdapterAwsTest
```

Cada execução custa uma fração de centavo dos créditos.

## 🐘 Banco de dados e migrations

As migrations ficam em `src/main/resources/db/migration`, no formato `V<número>__descricao.sql`.

> ⚠️ **Nunca edite uma migration que já está na `main`.** O Flyway guarda o que já foi executado e vai recusar o arquivo alterado. Toda mudança no banco vira uma **migration nova**.

Comandos úteis:

```powershell
# Ver as tabelas e as colunas
docker exec -it GeradorContrato psql -U seu_usuario -d GeradorContrato -c "\d"

# Ver quais migrations já rodaram
docker exec -it GeradorContrato psql -U seu_usuario -d GeradorContrato -c "SELECT version, description, success FROM flyway_schema_history;"

# Apagar o banco local e começar do zero (APAGA TODOS OS DADOS)
docker compose down -v
```

## ⚙️ CI

O workflow [`.github/workflows/maven.yml`](.github/workflows/maven.yml) roda em **todo PR para a `main`**: compila o projeto e roda os testes com o Testcontainers (`mvn -B verify`). Só faça o merge com o CI verde.

## 🤝 Como contribuir

As tasks ficam no [board do projeto](https://github.com/users/dev-Leirbag/projects/3). O fluxo:

1. Escolha uma task em **🟢 Pronta para começar**.
2. Converta em issue, para ganhar o número `#N`, e mova para **🔨 Em andamento**.
3. Crie a branch a partir da `main`, com o prefixo do tipo: `TIPO/N-descricao`.
4. Faça os commits no formato `[TIPO] #N: descrição`.
5. Abra o PR com `Closes #N` na descrição.
6. Depois do review, use **Squash and merge**.

| Tipo | Quando usar | Prefixo |
|---|---|---|
| ✨ Funcionalidade | O sistema passa a fazer algo novo | `FEAT` |
| 🐛 Correção de bug | Algo que deveria funcionar e não funciona | `FIX` |
| ♻️ Refatoração | Melhora o código sem mudar o que o sistema faz | `REFACTOR` |
| 🔧 Configuração | Dependências, banco, Docker, CI, ferramentas | `CHORE` |
| 🔍 Estudo | Pesquisa para tomar uma decisão | `SPIKE` |

**Uma task = um tipo.** Se achar um bug no meio de uma funcionalidade, crie outra task.

## 🗺️ Roadmap

O board é a fonte da verdade. Este é o resumo:

- [x] PostgreSQL local com Docker Compose
- [x] Flyway e migrations iniciais
- [x] Entidades JPA alinhadas com o banco
- [x] Testes com PostgreSQL de verdade (Testcontainers) no CI
- [x] Projeto Maven na raiz do repositório
- [ ] Reorganizar os pacotes conforme a arquitetura hexagonal
- [ ] Corrigir MapStruct + Lombok e separar os mappers por camada
- [ ] Regras de negócio no domínio
- [ ] Ports e adapters de persistência, com isolamento por tenant
- [ ] Casos de uso
- [ ] Controllers REST, tratamento de erros e documentação com Swagger
- [x] Login com JWT
- [x] Isolamento multi-tenant a partir do token
- [ ] OCR do documento (AWS) e endpoint de upload
- [ ] Contrato em PDF (JasperReports), armazenamento no S3 e o fluxo completo
- [ ] Adapters gratuitos, para quando os créditos da AWS acabarem
