# Banking Platform

Projeto de aprendizado em Java 21 e Spring Boot. A API oferece cadastro de
clientes, abertura de contas, consultas de saldo e movimentações bancárias.

## Executar

```bash
./mvnw spring-boot:run
```

A API usa o perfil padrão `in-memory`: os dados são perdidos ao reiniciar.
Para usar PostgreSQL, inicie o banco e ative o perfil `postgres` conforme abaixo.
O perfil local `in-memory` gera um segredo JWT efêmero a cada inicialização.
No perfil `postgres`, configure `BANKING_JWT_SECRET` com pelo menos 32 bytes
aleatórios. A aplicação ainda é um projeto de aprendizado, não um sistema
financeiro pronto para produção.

## Banco local — preparação da persistência

Com Docker e o plugin Docker Compose instalados:

```bash
docker compose up -d --wait postgres
docker compose exec postgres psql -U banking -d banking
```

O banco fica em `localhost:5432`, database e usuário `banking`, senha local
`banking_local`. O volume `postgres-data` mantém os dados ao recriar o container.
Para parar sem apagar dados, use `docker compose down`.

As migrations `V1` a `V4` criam clientes, contas, transações, lançamentos
contábeis e credenciais. O perfil `postgres` aplica as migrations com Flyway e
persiste os dados com JPA:

```bash
export BANKING_JWT_SECRET="$(openssl rand -base64 48)"
docker compose up -d --wait postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

O perfil padrão continua como `in-memory`; os dados são perdidos ao reiniciar.

## Endpoints

| Método | Caminho | Resultado |
| --- | --- | --- |
| POST | /auth/register | Cadastra cliente e credencial; retorna JWT |
| POST | /auth/login | Autentica com CPF e senha |
| GET | /customers/{id} | Consulta cliente |
| POST | /accounts | Abre conta; 201 com Location |
| GET | /accounts/{id} | Consulta conta |
| GET | /accounts/{id}/balance | Consulta saldo |
| POST | /accounts/{id}/deposits | Deposita saldo |
| POST | /accounts/{id}/withdrawals | Realiza saque |
| POST | /transfers | Transfere entre contas |
| GET | /accounts/{id}/statement | Consulta movimentações |

Cadastre o cliente e a credencial juntas; CPF é o identificador de login e a
senha deve ter ao menos 12 caracteres:

```bash
curl -i http://localhost:8080/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Felippe","cpf":"52998224725","birthDate":"1995-05-20","password":"uma-senha-forte-aqui"}'
```

O cadastro retorna um token Bearer e o `customerId`. Para obter outro token:

```bash
curl -i http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"cpf":"52998224725","password":"uma-senha-forte-aqui"}'
```

Envie `Authorization: Bearer <accessToken>` nas rotas protegidas. O token expira
em 15 minutos. A abertura de conta associa a conta automaticamente ao cliente
do token; não envie `customerId`:

```json
{"branch":"0001","number":"123456","digit":"7"}
```

Depósito e saque exigem valor, chave idempotente e token:

```json
{"amount":25.50,"idempotencyKey":"deposito-001"}
```

Uma chave idempotente só pode representar uma operação. Repetir a mesma
requisição retorna a transação original; reutilizar a chave com dados diferentes
retorna `409 Conflict`. Transferências recebem `sourceAccountId`,
`destinationAccountId`, `amount` e `idempotencyKey`.

Agência tem 4 dígitos, número 6 e dígito 1; use strings para preservar zeros
iniciais. O saldo retorna como número JSON decimal. Contas novas ficam ACTIVE
com saldo zero.

Erros retornam `code`, `message` e `timestamp`: 400 para dados inválidos,
404 para cadastro inexistente e 409 para CPF ou número de conta duplicado.
Credenciais ou token inválidos retornam 401; recursos de outro cliente retornam
404 para não revelar se a conta existe.

## Verificar

```bash
./mvnw verify
```

`./mvnw verify` executa os testes unitários e os testes de integração com
PostgreSQL via Testcontainers; Docker precisa estar disponível. Os testes HTTP
usam MockMvc, sem abrir uma porta de rede.
