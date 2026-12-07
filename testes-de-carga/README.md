# Teste de carga da API (JMeter)

O JMeter roda numa maquina temporaria do GitHub Actions e faz requisicoes contra a aplicacao na AWS
(ALB -> Nginx `/api` -> backend). Nada e criado na AWS.

Jornada de cada usuario virtual: login, KPIs do dashboard, lista de alunos paginada, aulas de um aluno
paginadas e, somente se `escrita` estiver ligada, cadastro de aluno.

## Antes de rodar

1. Aplicacao no ar (Terraform, depois deploy do BackEnd e do FrontEnd).
2. Secrets `AWS_*` atualizados com a sessao atual do Learner Lab.
3. Secrets `CARGA_EMAIL` e `CARGA_SENHA` (6 a 20 caracteres). O usuario e criado se nao existir.
4. Pelo menos um aluno cadastrado.

## Como rodar

O teste e a segunda etapa do deploy: merge na `develop` -> deploy -> o run fica em "Waiting" ->
"Review deployments" -> aprovar `teste-de-carga`. Sem aprovacao, o teste nao roda.

Configuracao unica, feita ANTES do primeiro merge: Settings > Environments > novo environment
`teste-de-carga` > marcar "Required reviewers" e adicionar quem pode aprovar.
Sem essa regra, o GitHub cria o environment vazio e o teste roda sozinho apos cada deploy.

## Resultado

Resumo na pagina do run e artefato `relatorio-teste-de-carga` (Dashboard HTML e CSV do Aggregate Report).
O run falha se houver qualquer erro ou se o p95 passar de 5 s.
Se `/dashboard/kpis` nao responder, ele fica fora do teste e o resumo avisa.

## Arquivos

- `VitaLife_Jornada_API.jmx`: roteiro do JMeter.
- `preparar.py`: confere API, login, dados e dashboard antes de aplicar carga.
- `resumo.py`: monta o CSV e aplica o criterio.
