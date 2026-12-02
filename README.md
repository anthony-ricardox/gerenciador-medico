# Gerenciador Médico

API REST para a gestão de uma clínica médica: especialidades, médicos, convênios, pacientes, agendamentos, consultas, exames e prontuários.

## Status dos módulos

| Módulo | Status |
|---|---|
| Especialidades | ✅ Pronto |
| Médicos | ✅ Pronto |
| Convênios | ✅ Pronto |
| Pacientes | ✅ Pronto |
| Agendamentos | ✅ Pronto |
| Consultas | ✅ Pronto |
| Exames | ✅ Pronto |
| Prontuários | ✅ Pronto |

## Tecnologias

- **Java 21** e **Spring Boot 3.5** (Web, Data JPA, Validation)
- **MySQL 8**, com as tabelas criadas e versionadas pelo **Flyway**
- **springdoc-openapi** (Swagger UI) para documentar e testar a API
- **JUnit 5, MockMvc e H2** nos testes
- **Maven Wrapper**: não é preciso instalar o Maven

## Como rodar

**Pré-requisitos:** JDK 21 ou superior e acesso a um banco MySQL 8.

**1. Clone o repositório**

```bash
git clone https://github.com/anthony-ricardox/gerenciador-medico.git
cd gerenciador-medico
```

**2. Crie o arquivo `.env`** a partir do modelo:

```powershell
# Windows (PowerShell)
Copy-Item .env.example .env
```

```bash
# Linux / macOS
cp .env.example .env
```

**3. Preencha o `.env`** com os dados do banco:

```properties
DB_URL=jdbc:mysql://HOST:PORTA/gerenciador_medico?sslMode=REQUIRED&serverTimezone=America/Sao_Paulo
DB_USERNAME=
DB_PASSWORD=
```

Antes de preencher, observe:

- A URL precisa começar com `jdbc:mysql://`. A "Service URI" que o painel do provedor mostra (`mysql://usuario:senha@...`) **não funciona** aqui.
- Use o host **principal** do banco. O host de réplica é só leitura, e nele o Flyway não consegue criar as tabelas.
- O `.env` está no `.gitignore`. **Nunca faça commit dele.** Compartilhe as credenciais apenas por um canal privado.

**4. Suba a API**

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
./mvnw spring-boot:run
```

Ao iniciar, o Flyway cria ou atualiza as tabelas automaticamente. A API fica disponível em:

- API: `http://localhost:8081`
- Swagger: `http://localhost:8081/swagger-ui.html`

Se aparecer `Port 8081 was already in use`, existe outra instância da API rodando. Encerre-a com `Ctrl + C` no terminal onde ela foi iniciada.

### Dados de exemplo

Na primeira vez que a API sobe, ela cadastra dados de exemplo para não começar vazia:

| O quê | Quantidade |
|---|---|
| Especialidades | 5 (Clínica Geral, Cardiologia, Pediatria, Dermatologia, Ortopedia) |
| Convênios | 5 (um deles, o Previna, já venceu) |
| Médicos | 5, um por especialidade |
| Pacientes | 6, de uma recém-nascida a um idoso; um é particular, sem convênio |
| Prontuários | preenchidos para 4 pacientes |
| Consultas | 3 já realizadas, com 4 exames (realizados, solicitado e cancelado) |
| Agendamentos | 7 para os próximos dias (agendados, confirmados e um cancelado) e 1 falta |

- Os dados passam pelas mesmas regras da API, porque são criados pelos services.
- Eles são carregados **só uma vez**. Se a paciente Maria Oliveira já existe no banco, nada é refeito.
- Especialidades e convênios com o mesmo nome são reaproveitados, não duplicados.
- Para desligar, troque `app.dados-de-exemplo=true` para `false` no `application.properties`. Nos testes ele já fica desligado.
- O código está em `config/DadosDeExemplo.java`.

## Testes

```powershell
.\mvnw.cmd test
```

Os testes usam um banco **H2 em memória** no modo MySQL, então não precisam de servidor de banco. Eles rodam **as mesmas migrations do Flyway** usadas em produção e validam o mapeamento das entidades (`ddl-auto=validate`). Um erro de SQL numa migration aparece nos testes antes de chegar ao banco compartilhado.

O `ConcorrenciaTest` simula 10 cliques ao mesmo tempo, cada um na sua própria thread, e confere que só um pedido é aceito. Por isso ele grava de verdade no H2, sem `@Transactional`, e apaga no fim o que criou.

## Estrutura do projeto

```
src/main/java/com/gerenciador/medico
├── config/        configurações (serialização da paginação) e dados de exemplo
├── controller/    endpoints REST
├── dto/           records de entrada (Request) e de saída (Response)
├── exception/     exceções de negócio e tratamento global de erros
├── model/         entidades JPA e enums
├── repository/    acesso a dados (Spring Data JPA)
├── service/       regras de negócio e transações
└── validation/    validações próprias (@DataDeNascimento, @Telefone)

src/main/resources/db/migration   scripts do Flyway (V1__..., V2__...)
src/test/resources                configuração dos testes (H2)
```

## Banco de dados e migrations

Quem cria e altera as tabelas é o **Flyway**. O Hibernate apenas confere se as entidades batem com o banco.

| Versão | Tabela criada |
|---|---|
| V1 | `especialidade` |
| V2 | `medico` |
| V3 | `convenio` |
| V4 | `paciente` |
| V5 | `agendamento` |
| V6 | `consulta` |
| V7 | `exame` |
| V8 | `prontuario` (e abre um prontuário vazio para cada paciente que já existia) |

Regras para o time:

1. Toda mudança de estrutura vira uma **nova** migration, com o nome `V<número>__descricao.sql`. São **dois** underscores; com um só, o Flyway ignora o arquivo.
2. **Nunca edite uma migration que já rodou** no banco compartilhado. Para corrigir algo, crie uma migration nova.
3. Combine o número da próxima versão antes de criá-la, para evitar duas `V9`.
4. Rode `.\mvnw.cmd test` antes de subir a API. Os testes executam as migrations e pegam erros de SQL.

## Endpoints

Todas as rotas começam em `http://localhost:8081`.

O telefone é opcional em médicos, pacientes e convênios. Quando informado, precisa ter de 8 a 13 dígitos e pode usar espaço, parênteses, hífen e `+`, por exemplo `(11) 98765-4321`.

As listagens paginadas aceitam `page`, `size` e `sort`, por exemplo `?page=0&size=10&sort=nome,asc`. A resposta tem este formato:

```json
{
  "content": [ ],
  "page": { "size": 10, "number": 0, "totalElements": 0, "totalPages": 0 }
}
```

Os três são opcionais. Sem eles, a listagem devolve a primeira página com 10 itens. Para ver mais de uma vez, aumente o `size` (ex.: `?size=50`). O `totalElements` mostra quantos registros existem no total.

### Especialidades: `/api/especialidades`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/especialidades` | Cria uma especialidade |
| `GET` | `/api/especialidades` | Lista em ordem alfabética |
| `GET` | `/api/especialidades/{id}` | Busca por id |
| `PUT` | `/api/especialidades/{id}` | Atualiza |
| `DELETE` | `/api/especialidades/{id}` | Exclui. Devolve `409` se houver médicos vinculados |

O nome é único e a comparação ignora maiúsculas e minúsculas.

### Médicos: `/api/medicos`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/medicos` | Cadastra um médico |
| `GET` | `/api/medicos?especialidadeId=&ativo=` | Lista paginada, filtros opcionais por especialidade e por ativo/inativo |
| `GET` | `/api/medicos/{id}` | Busca por id |
| `PUT` | `/api/medicos/{id}` | Atualiza |
| `PATCH` | `/api/medicos/{id}/inativar` | Inativa. O registro não é apagado |
| `PATCH` | `/api/medicos/{id}/ativar` | Reativa |

Regras:

- O CRM é único por UF, e o e-mail também é único.
- A UF precisa ser a sigla de um estado brasileiro (`SP`, `RJ`, `MG`...). Minúsculas são aceitas e salvas em maiúsculas.
- Um médico com agendamentos futuros (`AGENDADO` ou `CONFIRMADO`) não pode ser inativado (`409`); é preciso cancelá-los antes.

### Convênios: `/api/convenios`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/convenios` | Cadastra um convênio |
| `GET` | `/api/convenios?ativo=` | Lista paginada, filtro opcional por ativo/inativo |
| `GET` | `/api/convenios/{id}` | Busca por id |
| `PUT` | `/api/convenios/{id}` | Atualiza |
| `PATCH` | `/api/convenios/{id}/inativar` | Inativa |
| `PATCH` | `/api/convenios/{id}/ativar` | Reativa |

Regras:

- O nome e o registro ANS (6 dígitos) são únicos.
- O fim da vigência não pode ser anterior ao início (`400`).
- Os tipos aceitos são `INDIVIDUAL`, `EMPRESARIAL` e `COLETIVO_POR_ADESAO`.
- A resposta traz o campo `vigente`, que indica se o convênio está ativo e dentro do período de vigência.

### Pacientes: `/api/pacientes`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/pacientes` | Cadastra um paciente |
| `GET` | `/api/pacientes?nome=&ativo=` | Lista paginada, com busca parcial por nome e filtro opcional por ativo/inativo |
| `GET` | `/api/pacientes/{id}` | Busca por id. A resposta inclui a idade calculada |
| `PUT` | `/api/pacientes/{id}` | Atualiza |
| `PATCH` | `/api/pacientes/{id}/inativar` | Inativa |
| `PATCH` | `/api/pacientes/{id}/ativar` | Reativa |

Regras:

- O CPF precisa ser válido e único. É aceito com ou sem pontuação e salvo só com os dígitos.
- A data de nascimento pode ser hoje (recém-nascido), mas não pode estar no futuro nem ser de mais de 130 anos atrás.
- O convênio é opcional. Convênio e número da carteirinha andam juntos: mandar só um dos dois devolve `400`.
- Para **entrar** num convênio, ele precisa estar vigente (`409` se não estiver). Se o convênio vencer depois, o paciente continua vinculado e pode ser editado normalmente.
- Um paciente com agendamentos futuros não pode ser inativado (`409`); é preciso cancelá-los antes.
- Todo paciente ganha um prontuário vazio no momento do cadastro.

### Agendamentos: `/api/agendamentos`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/agendamentos` | Agenda um horário |
| `GET` | `/api/agendamentos?medicoId=&pacienteId=&status=&data=` | Lista paginada com filtros opcionais. A `data` vai no formato `yyyy-MM-dd` |
| `GET` | `/api/agendamentos/{id}` | Busca por id |
| `PATCH` | `/api/agendamentos/{id}/confirmar` | Confirma um agendamento `AGENDADO` |
| `PATCH` | `/api/agendamentos/{id}/cancelar` | Cancela. Corpo: `{ "motivo": "..." }` |
| `PATCH` | `/api/agendamentos/{id}/reagendar` | Muda o horário. Corpo: `{ "dataHora": "..." }`. Devolve o agendamento atualizado |
| `PATCH` | `/api/agendamentos/{id}/falta` | Registra que o paciente faltou |

Regras:

- O horário começa em hora cheia (08:00, 09:00...), de segunda a sábado, entre 07:00 e 18:00.
- O agendamento precisa ser feito com pelo menos **30 minutos** de antecedência.
- O médico e o paciente precisam existir e estar ativos.
- O médico ou o paciente não podem ter outro agendamento ativo no mesmo horário.
- O cancelamento e o reagendamento só são aceitos com pelo menos **24 horas** de antecedência.
- O novo horário do reagendamento segue as mesmas regras de um agendamento novo. Depois de reagendado, o status volta para `AGENDADO` e precisa ser confirmado de novo.
- A falta só pode ser registrada depois do horário marcado.
- Pedidos simultâneos para o mesmo horário entram em fila (trava no banco com `SELECT ... FOR UPDATE`), então só um deles é aceito.

Fluxo de status:

```
AGENDADO ──confirmar──▶ CONFIRMADO
   │  ▲                      │
   │  └──reagendar (≥ 24h)───┤
   ├──cancelar (≥ 24h antes)─┼──▶ CANCELADO
   ├──falta (após o horário)─┼──▶ FALTOU
   └──registrar consulta─────┴──▶ REALIZADO
```

### Consultas: `/api/consultas`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/consultas` | Registra o atendimento de um agendamento |
| `GET` | `/api/consultas?pacienteId=&medicoId=` | Lista paginada, mais recentes primeiro |
| `GET` | `/api/consultas/{id}` | Busca por id |

Regras:

- Cada agendamento tem no máximo uma consulta.
- O agendamento precisa estar `AGENDADO` ou `CONFIRMADO`, e passa a `REALIZADO` quando a consulta é registrada.
- A consulta só pode ser registrada a partir do dia do agendamento.
- A queixa principal e o diagnóstico são obrigatórios.
- Não existe `PUT` nem `DELETE`: o registro clínico é um documento legal e não pode ser alterado nem apagado.

### Exames: `/api/exames`

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/exames` | Solicita um exame dentro de uma consulta |
| `GET` | `/api/exames?pacienteId=&consultaId=&status=` | Lista paginada, mais recentes primeiro |
| `GET` | `/api/exames/{id}` | Busca por id |
| `PATCH` | `/api/exames/{id}/resultado` | Registra o resultado (corpo: `resultado`, `dataRealizacao`) |
| `PATCH` | `/api/exames/{id}/cancelar` | Cancela o exame (corpo: `motivo`) |

Regras:

- Todo exame pertence a uma consulta. O paciente e o médico solicitante vêm dela.
- O mesmo exame não pode ser pedido duas vezes na mesma consulta enquanto aguarda resultado. Isso vale também para pedidos simultâneos (trava no banco).
- Só exames `SOLICITADO` podem receber resultado ou ser cancelados.
- A data de realização não pode estar no futuro nem ser anterior à data da solicitação.

```
SOLICITADO ──registrar resultado──▶ REALIZADO
     └──────────cancelar──────────▶ CANCELADO
```

### Prontuários: `/api/pacientes/{id}/prontuario`

| Método | Caminho | Descrição |
|---|---|---|
| `GET` | `/api/pacientes/{id}/prontuario` | Ficha completa: dados clínicos e histórico de consultas com seus exames |
| `PUT` | `/api/pacientes/{id}/prontuario` | Substitui **todos** os dados clínicos. Campo que não vier fica vazio |
| `PATCH` | `/api/pacientes/{id}/prontuario` | Altera **só os campos enviados**. Texto vazio (`""`) apaga aquele campo |

As duas devolvem a ficha completa.

Regras:

- Cada paciente tem exatamente um prontuário, criado automaticamente no cadastro.
- Os dados clínicos são opcionais: tipo sanguíneo, alergias, doenças crônicas, medicamentos em uso e observações.
- Tipos sanguíneos aceitos: `A_POSITIVO`, `A_NEGATIVO`, `B_POSITIVO`, `B_NEGATIVO`, `AB_POSITIVO`, `AB_NEGATIVO`, `O_POSITIVO`, `O_NEGATIVO`.
- O histórico não é editável. Ele é montado a partir das consultas e exames já registrados, com as consultas mais recentes primeiro.

Exemplo de resposta do `GET`:

```jsonc
{
  "id": 1,
  "pacienteId": 1,
  "pacienteNome": "João Silva",
  "tipoSanguineo": "O_POSITIVO",
  "alergias": "Dipirona",
  "doencasCronicas": "Hipertensão",
  "medicamentosEmUso": "Losartana 50mg",
  "observacoes": null,
  "criadoEm": "2026-12-01T10:00:00",
  "atualizadoEm": "2026-12-01T10:05:00",
  "historico": [
    {
      "consultaId": 1,
      "dataHora": "2026-12-01T09:00:00",
      "medicoNome": "Dra. Ana Souza",
      "especialidade": "Cardiologia",
      "queixaPrincipal": "Dor no peito ao fazer esforço",
      "diagnostico": "Suspeita de angina estável",
      "prescricao": "AAS 100mg 1x ao dia",
      "exames": [
        { "exameId": 1, "nome": "Eletrocardiograma", "status": "REALIZADO",
          "resultado": "Ritmo sinusal, sem alterações", "dataRealizacao": "2026-12-02" }
      ]
    }
  ]
}
```

## Exemplo de uso

Para fazer um atendimento completo, siga a ordem abaixo. Troque os `id` pelos que a API devolver.

```jsonc
// 1. POST /api/especialidades
{ "nome": "Cardiologia", "descricao": "Doenças do coração" }

// 2. POST /api/medicos
{ "nome": "Dra. Ana Souza", "crm": "123456", "crmUf": "SP",
  "email": "ana.souza@exemplo.com", "telefone": "11999990000", "especialidadeId": 1 }

// 3. POST /api/pacientes  (convenioId e numeroCarteirinha são opcionais)
{ "nome": "João Silva", "cpf": "529.982.247-25", "dataNascimento": "1990-05-20",
  "email": "joao@exemplo.com", "telefone": "11988887777" }

// 4. POST /api/agendamentos  (use uma data futura)
{ "pacienteId": 1, "medicoId": 1, "dataHora": "2027-03-01T09:00:00", "observacao": "Primeira consulta" }

// 4b. (opcional) PATCH /api/agendamentos/1/reagendar
{ "dataHora": "2027-03-01T10:00:00" }

// 5. POST /api/consultas  (a partir do dia do agendamento)
{ "agendamentoId": 1, "queixaPrincipal": "Dor no peito ao fazer esforço",
  "diagnostico": "Suspeita de angina estável", "prescricao": "AAS 100mg 1x ao dia",
  "observacoes": "Retorno em 30 dias" }

// 6. POST /api/exames
{ "consultaId": 1, "nome": "Eletrocardiograma", "observacao": "Urgente" }

// 7. PATCH /api/exames/1/resultado
{ "resultado": "Ritmo sinusal, sem alterações", "dataRealizacao": "2027-03-02" }

// 8. PUT /api/pacientes/1/prontuario
{ "tipoSanguineo": "O_POSITIVO", "alergias": "Dipirona",
  "doencasCronicas": "Hipertensão", "medicamentosEmUso": "Losartana 50mg" }

// 8b. (opcional) PATCH /api/pacientes/1/prontuario  (muda só as alergias)
{ "alergias": "Dipirona, Penicilina" }

// 9. GET /api/pacientes/1/prontuario  (sem corpo: devolve a ficha com o histórico)
```

## Respostas de erro

Os erros seguem o formato **Problem Details** ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)):

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/api/pacientes",
  "errors": { "cpf": "inválido" }
}
```

| Status | Quando acontece |
|---|---|
| `400` | Campo do corpo ou parâmetro da URL inválido, campos incoerentes entre si (ex.: fim da vigência antes do início) ou ordenação (`sort`) por um campo que não existe. O detalhe vem em `errors` |
| `400` | JSON malformado |
| `404` | O recurso ou a rota não existe |
| `405` | A rota existe, mas não aceita esse método. O header `Allow` lista os métodos aceitos |
| `409` | Uma regra de negócio foi violada ou o dado já existe |
| `415` | O corpo não foi enviado como `application/json` |
| `500` | Erro inesperado. O detalhe fica só no log do servidor |

Todos os status acima usam o mesmo formato, inclusive os erros que o próprio Spring gera (`404` de rota, `405` e `415`).

Para valores de tipo errado, o campo `errors` explica o formato esperado:

```jsonc
// GET /api/agendamentos?status=XYZ
"errors": { "status": "valor inválido; use um destes: [AGENDADO, CONFIRMADO, CANCELADO, REALIZADO, FALTOU]" }

// POST /api/agendamentos com "dataHora": "01/12/2026 09:00"
"errors": { "dataHora": "data e hora inválidas; use o formato yyyy-MM-ddTHH:mm:ss" }
```

## Roadmap

- [x] **Exames:** solicitados durante a consulta, com status e registro de resultado
- [x] **Prontuários:** dados clínicos do paciente (alergias, tipo sanguíneo...) e histórico de consultas e exames
- [x] Tratamento de erros: ordenação inválida (`?sort=`) e parâmetros inválidos na URL
- [x] Bloquear a inativação de médico ou paciente com agendamentos futuros
- [x] Reagendamento e `PATCH` parcial do prontuário
- [x] Proteção contra pedidos simultâneos (agendamentos e exames duplicados)
- [x] Validações de telefone, UF do CRM e data de nascimento
- [x] Dados de exemplo ao subir a API
- [x] Paginação opcional no Swagger (`page`, `size` e `sort` sem campo `pageable` obrigatório)
- [x] Testes de integração dos módulos, de concorrência e dos dados de exemplo
- [ ] Autenticação e autorização (Spring Security + JWT)

## Licença

Distribuído sob a licença MIT. Veja [LICENSE](LICENSE).
