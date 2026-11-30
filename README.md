# Assistente Financeiro Inteligente

> **Status do projeto:** Fases 1 a 3 implementadas; integrações externas e operação em nuvem permanecem no roadmap.

Sistema pessoal de gestão e análise financeira com inteligência artificial, desenvolvido para centralizar informações financeiras, analisar padrões de consumo e auxiliar na tomada de decisões relacionadas ao dinheiro.

O projeto tem como objetivo construir um assistente financeiro capaz de interpretar dados bancários, acompanhar receitas e despesas, identificar comportamentos de consumo e ajudar no planejamento de metas financeiras.

**Atenção:** este projeto ainda está em desenvolvimento. As funcionalidades descritas neste documento representam objetivos e planejamento, não necessariamente recursos já implementados ou disponíveis.

---

## 🎯 Objetivo

Desenvolver um assistente financeiro pessoal que utilize inteligência artificial para transformar dados financeiros em informações úteis e recomendações práticas.

A proposta é ir além de um simples controle de gastos: o sistema deverá compreender o histórico financeiro, identificar padrões e auxiliar no planejamento do patrimônio.

### Funcionalidades implementadas

- Autenticação por sessão com Spring Security e autorização por perfil (`ADMIN` / `USER`).
- Isolamento de dados por titular; registros compartilhados são visíveis no orçamento familiar.
- Contas correntes, cartões de crédito e carteira, com saldo e limite.
- Receitas e despesas com status, vencimento, parcelas e classificação assistida por IA.
- Resumo analítico por escopo: consolidado, individual ou compartilhado.
- Simulador determinístico de financiamento pela Tabela Price, entrada de 20% e compra adiada; a IA fornece apenas parecer consultivo.
- IA multi-provedor (Gemini/Groq) com motor local de fallback.
- Dashboard responsivo com gráficos, contas, extrato, alertas, metas e chat.
- H2 no perfil `dev`; PostgreSQL preparado no perfil `prod`.

### Roadmap

- Integração bancária Open Finance real e importação autorizada de dados.
- Autenticação multifator (MFA).
- Deploy em nuvem, observabilidade e operação de produção.

---

## 🛠️ Tecnologias

As tecnologias previstas para o desenvolvimento incluem:

| Tecnologia | Finalidade |
|---|---|
| Java | Linguagem principal do backend |
| Spring Boot | Desenvolvimento da aplicação e APIs |
| Spring Security | Autenticação e autorização |
| PostgreSQL | Banco de dados relacional |
| JSON | Estruturação e comunicação de dados |
| Gemini API | Integração com inteligência artificial |
| Open Finance | Obtenção autorizada de dados financeiros |

A arquitetura poderá ser adaptada conforme a evolução do projeto.

---

## 🏗️ Arquitetura planejada

A aplicação será organizada em camadas, separando responsabilidades para facilitar manutenção, segurança e evolução.

```text
                    FRONTEND
                       |
                       v
                SPRING BOOT API
                       |
          +------------+------------+
          |            |            |
          v            v            v
       SECURITY     SERVICES      AI SERVICE
          |            |            |
          |            v            v
          |        PROCESSAMENTO   GEMINI API
          |        FINANCEIRO
          |            |
          +------------+
                       |
                       v
                  POSTGRESQL
                       |
                       v
                  OPEN FINANCE
```

*Representação conceitual da arquitetura desejada. A implementação poderá sofrer alterações.*

---

## 🤖 Inteligência artificial

A inteligência artificial será utilizada como camada de interpretação e análise dos dados financeiros.

O objetivo é permitir que o usuário converse com o assistente em linguagem natural e obtenha respostas contextualizadas sobre sua situação financeira.

### Exemplos de funcionalidades desejadas

- "Quanto gastei com alimentação neste mês?"
- "Onde estou gastando mais dinheiro?"
- "Quais despesas posso reduzir?"
- "Quanto consigo guardar mensalmente?"
- "Estou mantendo uma boa evolução patrimonial?"
- "Quanto tempo levaria para atingir minha meta financeira?"

A IA deverá trabalhar com informações previamente selecionadas pelo backend, sem acesso direto ao banco de dados ou a credenciais financeiras.

Os cálculos e validações financeiras serão realizados pela aplicação, evitando depender exclusivamente das respostas geradas pelo modelo.

---

## 🔐 Segurança e privacidade

Como o sistema poderá processar informações financeiras pessoais, segurança será um dos principais requisitos do projeto.

### Medidas implementadas e planejadas

- [x] Autenticação por sessão com Spring Security.
- [x] Autorização ADMIN/USER verificada no backend.
- [x] Isolamento de dados por titular e compartilhamento explícito.
- [x] Contexto da IA montado pelo backend a partir dos dados autorizados.
- [ ] Autenticação multifator (MFA).
- [ ] Criptografia de informações sensíveis em repouso.
- [ ] Banco de dados sem exposição pública.
- [ ] Backups criptografados e auditoria de segurança.

**Princípio de segurança:** nenhum sistema pode ser considerado inviolável. O projeto deverá adotar camadas de proteção para reduzir riscos, limitar danos e permitir recuperação em caso de incidentes.

---

## 👥 Controle de usuários

O sistema considera mais de uma conta de acesso. Cada transação e perfil financeiro tem um usuário titular; registros só ficam visíveis a esse titular, exceto os explicitamente marcados como compartilhados para o orçamento familiar.

A estrutura inicialmente planejada contempla:

- **Administrador:** responsável pelas configurações administrativas e pelo acesso permitido às informações próprias ou compartilhadas.
- **Usuário autorizado:** poderá acessar as próprias informações, além dos registros compartilhados, e interagir com a inteligência artificial usando apenas esse contexto.

As permissões deverão ser verificadas no backend, nunca exclusivamente na interface.

---

## 🏦 Integração com Open Finance

Uma das funcionalidades futuras será a integração com o Open Finance para obter informações bancárias mediante autorização do titular.

A integração deverá permitir, conforme a disponibilidade do provedor e das instituições:

- Consulta de contas bancárias.
- Importação de transações.
- Consulta de saldos.
- Identificação de receitas e despesas.
- Atualização periódica das informações.

O acesso dependerá de consentimento válido e das condições oferecidas pelo provedor de integração. A disponibilidade de dados históricos poderá variar.

---

## 📊 Inteligência financeira

Além de organizar informações, o sistema deverá desenvolver mecanismos para interpretar o comportamento financeiro ao longo do tempo.

Entre os objetivos estão:

- Identificar categorias com maior concentração de despesas.
- Comparar períodos financeiros.
- Detectar alterações relevantes nos hábitos de consumo.
- Identificar despesas recorrentes.
- Avaliar a capacidade de economia.
- Projetar evolução patrimonial.
- Sugerir estratégias para alcançar objetivos financeiros.

As recomendações deverão considerar o histórico, as metas e o contexto financeiro registrado no sistema.

---

## 🗄️ Banco de dados

O PostgreSQL será utilizado como banco de dados principal.

A modelagem deverá contemplar entidades como:

- Usuários e permissões.
- Contas financeiras.
- Cartões.
- Transações.
- Categorias.
- Receitas e despesas.
- Metas financeiras.
- Dívidas.
- Investimentos.
- Conexões bancárias.
- Perfil financeiro.
- Análises realizadas pela IA.
- Recomendações.
- Feedback do usuário.
- Logs de auditoria e eventos de segurança.

A estrutura definitiva será estabelecida durante a implementação.

O perfil `dev` usa H2 e é ativado por padrão. Para usar PostgreSQL, ative o perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`) e configure `DB_URL`, `DB_USER` e `DB_PASS` no ambiente.

### API financeira

- `GET /api/contas?escopo=CONSOLIDADO|INDIVIDUAL|COMPARTILHADO`
- `GET /api/transacoes?escopo=...` e `POST /api/transacoes`
- `GET /api/dashboard/resumo?escopo=...`
- `POST /api/simulador`
- `POST /api/chat`

O saldo da conta é ajustado quando uma movimentação vinculada é criada como `PAGO`; movimentações pendentes ou atrasadas não alteram o saldo. No simulador, `taxaJurosMensal` é informada em porcentagem (por exemplo, `2.5` significa 2,5% ao mês), o segundo cenário usa entrada de 20% do valor total, e a compra adiada não presume rendimento da poupança.

---

## 🗺️ Roadmap

As Fases 1 a 3 (estrutura, autenticação, isolamento e modelagem financeira) estão implementadas. Os próximos marcos são a integração Open Finance real, MFA e preparação para deploy em nuvem.

---

## 📌 Situação atual

O projeto oferece um dashboard analítico e simulação financeira sobre dados inseridos no sistema. As contas e transações não são sincronizadas com instituições financeiras; a integração Open Finance e os controles de produção ainda precisam ser implementados antes de uso com dados bancários reais.

---

## 📄 Licença

Licença ainda não definida.

---

**Projeto pessoal — Assistente Financeiro Inteligente**

*Desenvolvido com Java, Spring Boot, PostgreSQL e inteligência artificial.*
