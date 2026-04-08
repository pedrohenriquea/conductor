# Spec: README.md — Documentacao do Projeto

## Objetivo
Criar um README.md na raiz do repositorio que sirva como ponto de entrada para
desenvolvedores que queiram entender, usar e contribuir com o Conductor.

## Estrutura do README

### 1. Header
- Nome do projeto: **Conductor**
- Tagline curta (1 linha): biblioteca Java para modelar fluxos de negocio como workflows declarativos
- Badges (placeholders): Maven Central, Java 11+, License Apache 2.0, Build Status

### 2. O que e o Conductor
- Paragrafo curto explicando o conceito: workflows compostos por steps encadeados
- Destaques: zero dependencias no core, integracao nativa com Spring Boot, steps composiveis

### 3. Quick Start

#### 3.1 Dependencia Maven
```xml
<dependency>
    <groupId>io.github.conductor</groupId>
    <artifactId>conductor-core</artifactId>
    <version>${conductor.version}</version>
</dependency>
```
- Mencionar tambem `conductor-spring` para autoconfiguracao Spring Boot

#### 3.2 Exemplo minimo
- Criar um workflow simples com 2-3 steps sequenciais
- Mostrar: definicao do Context, implementacao de `IWorkflow`, execucao via `Workflow.builder().build().run()`
- Codigo compilavel e autocontido

### 4. Modulos
Tabela com os 4 modulos:

| Modulo | Descricao | Dependencias |
|--------|-----------|--------------|
| conductor-core | Engine do workflow, interfaces e orquestrador | Nenhuma (zero deps) |
| conductor-spring | Autoconfiguracao Spring Boot | core + Spring Boot (provided) |
| conductor-diagram | Geracao de fluxogramas Mermaid/PlantUML | core |
| conductor-sample | Projeto exemplo (e-commerce) | core + spring |

### 5. Tipos de Step
Secao listando todos os tipos de step suportados com exemplo curto de cada:

1. **Sequential** — execucao em sequencia (padrao)
2. **ConditionalStep** — branch baseado em `Predicate<CONTEXT>`
3. **LoopStep** — repete enquanto condicao for true (com maxIterations)
4. **ParallelStep** — execucao paralela com estrategia ALL ou ANY
5. **RetryStep** — retry com politica fixa ou exponencial
6. **TimeoutStep** — limite de tempo, lanca `TimeoutStepException`
7. **SagaStep** — step com compensador para rollback

Cada item deve ter um snippet de 3-5 linhas mostrando a construcao.

### 6. Geracao de Fluxogramas
- Explicar que o modulo `conductor-diagram` gera diagramas a partir da definicao do workflow
- Dependencia Maven do `conductor-diagram`
- Exemplo de uso programatico (API publica do modulo)
- Exemplo de output Mermaid gerado
- Mencionar que o output pode ser renderizado no GitHub, em docs, ou via Mermaid CLI

### 7. Exemplo Completo (conductor-sample)
- Breve descricao do cenario de e-commerce (processamento de pedido)
- Como rodar o sample:
  ```bash
  mvn spring-boot:run -pl conductor-sample
  ```
- Endpoint de teste:
  ```bash
  curl -X POST http://localhost:8080/pedidos/processar \
    -H "Content-Type: application/json" \
    -d '{"clienteId":"123","itens":[{"sku":"PROD-A","quantidade":2,"precoUnitario":49.90}]}'
  ```

### 8. Build
```bash
mvn clean verify          # build completo com testes
mvn clean test -pl conductor-core   # apenas o core
```

### 9. Licenca
Apache License 2.0 — link para o arquivo LICENSE.

## Requisitos

### Idioma
- README em **portugues brasileiro** (pt-BR), consistente com o restante da documentacao do projeto (CLAUDE.md, specs)

### Tom
- Direto, tecnico, sem marketing excessivo
- Exemplos de codigo devem ser copiaveeis e funcionais

### Formatacao
- Markdown padrao GitHub (GFM)
- Code blocks com syntax highlighting (`java`, `xml`, `bash`)
- Sumario (TOC) no inicio com links ancoras

### Restricoes
- Nao inventar APIs que nao existam — para o modulo `conductor-diagram` que ainda nao foi implementado, usar placeholder marcado com `<!-- TODO: atualizar quando conductor-diagram for implementado -->`
- Nao incluir emojis
- Nao duplicar conteudo extenso do CLAUDE.md — o README e para usuarios da lib, nao para contribuidores usando IA
