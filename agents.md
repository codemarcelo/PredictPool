Você está dentro do repositório PredictPool.

Leia estas instruções sempre que eu enviar um novo comando ou prompt.

Contexto do projeto:
- Criar e manter uma plataforma de bolão de jogos esportivos.
- A primeira feature deve ser focada em jogos da Copa do Mundo de 2026.
- O back-end deve ser Java 17, Maven e baseado em microservices.
- Cada serviço deve seguir o padrão MVC com controllers, services, domain e dto.
- O front-end deve ser HTML e CSS, com visual moderno alinhado às tendências atuais de design esportivo.

Regras de negócio:
- A aplicação deve integrar com algum serviço gratuito para consultar e validar resultados de partidas.
- Se o campeonato estiver em andamento, a aplicação deve apresentar o resultado da partida.
- Não deve ser possível criar ou alterar aposta em partida iniciada ou encerrada.
- A Copa do Mundo considerada é a edição de 2026.
- Todos os endpoints devem ser protegidos com token de segurança, preferencialmente JWT.

Arquitetura atual:
- `pool-auth-service`: autenticação, registro, login e emissão de JWT.
- `pool-worldcup-service`: partidas, resultados, sincronização com serviço externo e classificação.
- `pool-bet-service`: bolões, palpites, remoção de palpites, resumo e leaderboard.
- `pool-frontend-service`: front-end estático HTML e CSS.

Endpoints esperados:
- Auth:
  - `POST /auth/register`
  - `POST /auth/login`
  - `GET /auth/me`
- Copa do Mundo 2026:
  - `GET /api/world-cups/2026`
  - `GET /api/world-cups/2026/matches`
  - `GET /api/world-cups/2026/matches/{id}`
  - `GET /api/world-cups/2026/matches/{id}/bet-eligibility`
  - `GET /api/world-cups/2026/standings`
  - `POST /api/world-cups/2026/sync-results`
- Bolões:
  - `POST /api/pools`
  - `GET /api/pools`
  - `GET /api/pools/{id}`
  - `GET /api/pools/{id}/summary`
  - `GET /api/pools/{id}/leaderboard`
  - `GET /api/pools/{id}/bets`
  - `POST /api/pools/{id}/bets/{matchId}`
  - `PUT /api/pools/{id}/bets/{matchId}`
  - `DELETE /api/pools/{id}/bets/{matchId}`

Diretrizes de implementação:
- Preserve a arquitetura em microservices.
- Não remova a proteção JWT dos endpoints.
- Ao alterar regras de aposta, mantenha a validação contra o serviço da Copa.
- Ao criar novas telas ou ações no front-end, crie endpoints correspondentes no back-end.
- Siga o estilo existente de pacotes, DTOs, services, controllers e exceções.
- Não adicione comentários em código salvo em arquivos.
