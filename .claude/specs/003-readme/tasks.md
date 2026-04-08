# TASKS.md — Spec 003: README.md

## Fase 3 — README.md do Projeto

### 3.1 — Estrutura base e header
- [x] Criar `README.md` na raiz do repositorio com header (nome, tagline, badges placeholder para Maven Central, Java 11+, License Apache 2.0, Build Status) e sumario (TOC) com links ancoras para todas as secoes — (S)

### 3.2 — Secao "O que e o Conductor"
- [x] Escrever paragrafo introdutorio explicando o conceito de workflows compostos por steps encadeados, destacando: zero dependencias no core, integracao com Spring Boot, steps composiveis — (S)

### 3.3 — Secao "Quick Start"
- [x] Escrever sub-secao com dependencia Maven do `conductor-core` (XML copiavel) e mencao ao `conductor-spring` — (S)
- [x] Escrever exemplo minimo compilavel com 2-3 steps sequenciais: definicao de um Context simples, implementacao de `IWorkflow<INPUT, CONTEXT, OUTPUT>`, execucao via `Workflow.builder(this).addStep(...).build()` e `configure().run(input)` — os tipos genericos e assinaturas devem corresponder exatamente a API existente em `IWorkflow`, `IStepWorkflow` e `Workflow` — (M)

### 3.4 — Secao "Modulos"
- [x] Criar tabela Markdown (GFM) listando os 4 modulos (`conductor-core`, `conductor-spring`, `conductor-diagram`, `conductor-sample`) com colunas Modulo, Descricao e Dependencias — (S)

### 3.5 — Secao "Tipos de Step"
- [x] Documentar os 7 tipos de step (Sequential, ConditionalStep, LoopStep, ParallelStep, RetryStep, TimeoutStep, SagaStep) com snippet de 3-5 linhas cada mostrando a construcao — os snippets devem usar as assinaturas reais dos construtores existentes no pacote `io.github.conductor.core.step.composite` — (M)

### 3.6 — Secao "Geracao de Fluxogramas"
- [x] Escrever secao sobre `conductor-diagram` com dependencia Maven, exemplo de uso programatico e exemplo de output Mermaid — todo o conteudo deve ser envolvido com comentario `<!-- TODO: atualizar quando conductor-diagram for implementado -->` pois o modulo ainda nao tem implementacao — (S)

### 3.7 — Secao "Exemplo Completo (conductor-sample)"
- [x] Escrever descricao breve do cenario e-commerce (processamento de pedido) baseado no `OrderProcessingWorkflow` existente, com comando para rodar (`mvn spring-boot:run -pl conductor-sample`) e exemplo de `curl` para o endpoint `POST /pedidos/processar` — (S)

### 3.8 — Secoes finais (Build e Licenca)
- [x] Escrever secao "Build" com comandos `mvn clean verify` e `mvn clean test -pl conductor-core` — (S)
- [x] Escrever secao "Licenca" com referencia Apache License 2.0 e link para arquivo LICENSE — verificar se o arquivo LICENSE existe na raiz; se nao existir, adicionar nota para cria-lo — (S)

### 3.9 — Revisao de consistencia
- [x] Validar que todos os snippets de codigo Java usam as assinaturas reais da API (nomes de classes, metodos, parametros) comparando com os fontes em `conductor-core/src/main/java` — (S)
- [x] Validar que o README esta em pt-BR, sem emojis, em tom tecnico direto, e nao duplica conteudo extenso do CLAUDE.md — (S)
