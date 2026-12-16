# sboot-time-tracking-integration-service

Serviço Java 21 / Spring Boot 3 que integra provedores externos de ponto e mantém os fluxos de sincronização, tratamento auditável e consulta do espelho de ponto.

## Capacidades

O serviço possui dois contextos complementares:

1. **Integrações externas (Secullum)**: consulta eventos do provedor, normaliza os dados no modelo interno e aplica timeout, retry e circuit breaker.
2. **Ponto eletrônico**: recebe lotes offline, persiste eventos de forma idempotente, registra ajustes derivados e disponibiliza uma consulta tenant-scoped do espelho.

## Endpoints principais

| Endpoint | Finalidade |
|---|---|
| `GET /api/v1/integrations/events` | Consulta eventos normalizados do provedor Secullum. |
| `POST /api/time-clock/events/sync` | Sincroniza lote de eventos offline; retorna resultado individual por item (`CREATED`, `EXISTING` ou `REJECTED`). |
| `GET /api/time-clock/timesheet` | Consulta o espelho por funcionário e competência, com timezone explícito. |

Os contratos detalhados permanecem nos recursos OpenAPI do projeto e nos controllers correspondentes.

## Fronteira de confiança e multi-tenancy

As rotas `/api/time-clock/**` esperam tráfego atrás do API Gateway confiável. O Gateway valida o JWT, deriva o tenant do claim autenticado e remove headers de identidade recebidos do cliente antes de propagar o contexto interno.

- O serviço não deve aceitar tenant ou employee como autoridade a partir do corpo do evento.
- O contexto interno de tenant/employee deve ser fornecido exclusivamente pela fronteira autenticada.
- Consultas e gravações devem manter o escopo tenant + funcionário.
- A identidade idempotente de sincronização considera tenant, funcionário e `clientEventId`.
- O mesmo evento reenviado deve convergir para `EXISTING`, sem duplicar a marcação.
- Correlation ID é propagado para rastreabilidade; logs não devem registrar tokens, justificativas ou PII desnecessária.

**Não exponha o serviço diretamente à internet** sem reproduzir e testar os controles de autenticação, autorização e contexto confiável do Gateway.

## Persistência e migrations

PostgreSQL é o banco relacional destinado aos ambientes persistentes. Flyway mantém o histórico de schema; migrations devem ser aditivas/expand-only e preservar os eventos originais.

O modelo inclui eventos de ponto, ajustes derivados e estruturas auxiliares de processamento. Ajustes aprovados não sobrescrevem a marcação original.

> **Atenção à configuração atual:** `src/main/resources/application.yaml` ainda contém defaults locais H2, `ddl-auto: update` e console H2 habilitado. A existência do driver PostgreSQL e das migrations não significa que o perfil de produção já esteja endurecido. Antes de qualquer deploy, configure um perfil de produção explícito com PostgreSQL obrigatório, Flyway como autoridade de schema, validação JPA e console H2 desabilitado. A correção executável dessa configuração e seus testes está sendo tratada separadamente; não use o default local como configuração de produção.

## Espelho de ponto e limites de cálculo

O endpoint de espelho apresenta uma visão derivada e reexecutável. Marcações originais permanecem identificáveis; ajustes aprovados são derivados e auditáveis. Esta implementação não deve inferir tolerância, arredondamento, adicional noturno, horas extras, descontos, banco de horas ou regra coletiva sem política específica aprovada.

A existência dos endpoints e testes técnicos não equivale, isoladamente, à homologação ou certificação REP-P/PTRP. A geração/validação oficial de AFD/AEJ e as evidências regulatórias aplicáveis permanecem critérios próprios do produto.

## Testes

Execute a suíte do projeto com Maven instalado:

```bash
mvn test
```

Este checkout não contém Maven Wrapper (`mvnw`). Se o wrapper for adicionado futuramente, o comando poderá ser atualizado para `./mvnw test`.

Os testes de integração que dependem de Testcontainers exigem Docker disponível. A cobertura de sincronização deve verificar persistência PostgreSQL, retry idempotente, concorrência e isolamento físico tenant A/B. A jornada completa JWT real → Gateway → serviço → PostgreSQL ainda é um gate de integração separado; testes que injetam diretamente headers internos não substituem essa evidência.

## Segurança e dados

- Use somente credenciais injetadas por ambiente/secret manager; nunca versionar senhas, tokens ou URLs com credenciais.
- Não usar dados reais de empregados em fixtures, logs ou exemplos.
- Biometria e documentos de saúde não pertencem ao core de sincronização/espelho.
- Não registrar conteúdo de justificativas ou payloads pessoais em telemetria.
- Mudanças de autenticação, tenant ou dados sensíveis exigem revisão adicional de Arquitetura, Segurança/Privacy e QA.

## Estrutura

As responsabilidades são separadas entre controllers, serviços de domínio, adapters, clientes externos, persistência, DTOs, contratos e configuração. Consulte os pacotes e migrations para a implementação vigente; esta documentação não substitui o código nem os contratos executáveis.
