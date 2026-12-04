# Banking Platform

Projeto de aprendizado em Java 21 e Spring Boot. A API oferece cadastro de
clientes, abertura de contas, consultas de saldo e movimentações bancárias.

## Executar

```bash
./mvnw spring-boot:run
```

A API usa o perfil padrão `in-memory`: os dados são perdidos ao reiniciar.
Para usar PostgreSQL, inicie o banco e ative o perfil `postgres` conforme abaixo.
Autenticação e autorização ainda não estão implementadas; não exponha a API
publicamente nem use dados reais.

## Banco local — preparação da persistência

Com Docker e o plugin Docker Compose instalados:

```bash
docker compose up -d --wait postgres
docker compose exec postgres psql -U banking -d banking
```

O banco fica em `localhost:5432`, database e usuário `banking`, senha local
`banking_local`. O volume `postgres-data` mantém os dados ao recriar o container.
Para parar sem apagar dados, use `docker compose down`.

As migrations `V1`, `V2` e `V3` criam clientes, contas, transações e lançamentos
contábeis. O perfil `postgres` aplica as migrations com Flyway e persiste os
dados com JPA:

```bash
docker compose up -d --wait postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres
```

O perfil padrão continua como `in-memory`; os dados são perdidos ao reiniciar.

## Endpoints

| Método | Caminho | Resultado |
| --- | --- | --- |
| POST | /customers | Cadastra cliente; 201 com Location |
| GET | /customers/{id} | Consulta cliente |
| POST | /accounts | Abre conta; 201 com Location |
| GET | /accounts/{id} | Consulta conta |
| GET | /accounts/{id}/balance | Consulta saldo |
| POST | /accounts/{id}/deposits | Deposita saldo |
| POST | /accounts/{id}/withdrawals | Realiza saque |
| POST | /transfers | Transfere entre contas |
| GET | /accounts/{id}/statement | Consulta movimentações |

Depósito e saque recebem valor e chave idempotente:

```json
{"amount":25.50,"idempotencyKey":"deposito-001"}
```

Uma chave idempotente só pode representar uma operação. Repetir a mesma
requisição retorna a transação original; reutilizar a chave com dados diferentes
retorna `409 Conflict`. Transferências recebem `sourceAccountId`,
`destinationAccountId`, `amount` e `idempotencyKey`.

Cadastro de cliente:

```bash
curl -i http://localhost:8080/customers \
  -H 'Content-Type: application/json' \
  -d '{"name":"Felippe","cpf":"52998224725","birthDate":"1995-05-20"}'
```

Copie o `id` retornado para `customerId` na abertura:

```json
{"customerId":"UUID-DO-CLIENTE","branch":"0001","number":"123456","digit":"7"}
```

Envie esse JSON por POST a `/accounts`. Agência tem 4 dígitos, número 6 e
dígito 1; use strings para preservar zeros iniciais. O saldo retorna como número
JSON decimal. Contas novas ficam ACTIVE com saldo zero.

Erros retornam `code`, `message` e `timestamp`: 400 para dados inválidos,
404 para cadastro inexistente e 409 para CPF ou número de conta duplicado.

## Verificar

```bash
./mvnw verify
```

`./mvnw verify` executa os testes unitários e os testes de integração com
PostgreSQL via Testcontainers; Docker precisa estar disponível. Os testes HTTP
usam MockMvc, sem abrir uma porta de rede.
