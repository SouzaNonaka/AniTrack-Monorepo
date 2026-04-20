# Plano de Rate Limit Distribuido (Incremental)

## Estado atual
- O `core-api` aplica rate limit em memoria por instancia.
- A identificacao de cliente ja considera `X-Forwarded-For` com proxies confiaveis e fingerprint do token autenticado.
- O contrato HTTP de bloqueio ja esta estavel:
  - status `429 Too Many Requests`
  - corpo JSON via `ApiError`
  - header `Retry-After`

## Problema em ambiente com replicas
- Como o contador fica em memoria local, cada replica enxerga um estado diferente.
- Na pratica, um cliente pode distribuir chamadas entre instancias e reduzir a efetividade do limite global.
- Isso enfraquece a protecao contra abuso quando escalamos horizontalmente.

## Proximo passo (baixo risco)
1. Introduzir armazenamento Redis para rate limit com feature flag:
   - `anitrack.rate-limit.distributed.enabled` (padrao `false`).
2. Manter estrategia de chave e regras de rota como estao hoje.
3. Preservar o mesmo comportamento de resposta `429` e `Retry-After`.
4. Com flag desligada, manter fallback para modo local se Redis nao estiver disponivel.
5. Com flag ligada, falhar na inicializacao quando houver problema de conexao com Redis, evitando protecao parcial silenciosa.

## Desenho sugerido
- Criar uma abstracao para estado do limite (`RateLimitStateStore`) com duas implementacoes:
  - `InMemoryRateLimitStateStore` (comportamento atual)
  - `RedisRateLimitStateStore` (novo, com operacoes atomicas/Lua)
- Manter o `RateLimitFilter` como fronteira de contrato:
  - sem mudanca de API
  - sem mudanca em controllers
  - sem mudanca no fluxo de seguranca

## Estrategia de rollout
1. **Fase 0**: merge com flag desligada (comportamento local atual).
2. **Fase 1**: habilitar em homologacao apenas para rotas de auth.
3. **Fase 2**: habilitar para busca de midia apos validar metricas.
4. **Fase 3**: habilitar para todas as rotas protegidas configuradas.

## Observabilidade minima
- Metricas:
  - `anitrack.ratelimit.allowed`
  - `anitrack.ratelimit.blocked`
  - tags: `route`, `keyType` (`user` ou `ip`), `mode` (`local` ou `redis`)
- Log estruturado para bloqueios:
  - `event=rate_limit_blocked`
  - `route`, `clientKeyHash`, `mode`, `retryAfterSeconds`, `correlationId`

## Riscos e mitigacoes
- **Latencia/indisponibilidade do Redis**: usar timeout e guarda de circuito nas operacoes de store.
- **Explosao de cardinalidade de chave**: manter normalizacao e hash das chaves de cliente.
- **Desvio de contrato**: cobrir com testes dedicados para garantir payload/header de `429` sem regressao.
