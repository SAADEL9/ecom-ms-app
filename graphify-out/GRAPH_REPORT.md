# Graph Report - ecom-ms-app  (2026-12-28)

## Corpus Check
- Corpus is ~24,231 words - fits in a single context window. You may not need a graph.

## Summary
- 944 nodes · 2021 edges · 56 communities (22 shown, 34 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 108 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Discord Link API
- Kafka and Security Config
- Credit REST API
- Customer API and Entrypoints
- Analytics Event Pipeline
- Angular Build Config
- Docs and Templates
- Discord Tool Callback
- Discord Bot Client
- Angular Auth Bootstrap
- Bank Accounts API
- AI Agent Chat Wiring
- Credit Request Model
- Angular API Services
- JPA Domain Entities
- Discord Bot Runtime
- Customer Client Model
- Angular Dependencies
- Credit Domain Types
- Angular Feature Components
- Account Seeder Publisher
- Analytics Dashboard UI
- Angular Routing Guards
- Discord Linking Core
- Angular Dev Tooling
- Discord Tool Tests
- Bank Operation Events
- Angular Core Packages
- Persistence Repositories
- Bank Operation Tests
- Discord Chat Security Tests
- Discord Link Persistence
- Operation REST API
- Advisor Requests UI
- Accounts Discord Component
- Test Tool Callback
- Keycloak Bot Setup
- Analytics Service Module
- Credit Service Module
- Customer Service Module
- Discovery Service Module
- Ebank Bot Module
- Ebank Service Module
- Root Parent POM
- Gateway Service Module

## God Nodes (most connected - your core abstractions)
1. `CreditRequest` - 23 edges
2. `BankAccount` - 22 edges
3. `DiscordLinkService` - 21 edges
4. `@angular/core` - 19 edges
5. `Customer` - 18 edges
6. `DiscordLinkClient` - 18 edges
7. `CreditService` - 16 edges
8. `DiscordLinkControllerTest` - 16 edges
9. `DiscordLinkServiceTest` - 16 edges
10. `CreditRequestResponse` - 15 edges

## Surprising Connections (you probably didn't know these)
- `Discord Link Gateway Route` --conceptually_related_to--> `Gateway Service`  [INFERRED]
  gateway-service/src/main/resources/application.yml → README.md
- `Advisor Credit Requests Template` --conceptually_related_to--> `Credit Service`  [INFERRED]
  angular-frontend/src/app/advisor/advisor-requests.html → README.md
- `Advisor Credit Dashboard Template` --conceptually_related_to--> `Credit Service`  [INFERRED]
  angular-frontend/src/app/advisor/dashboard.html → README.md
- `New Credit Request Form Template` --conceptually_related_to--> `Credit Service`  [INFERRED]
  angular-frontend/src/app/credit/credit-form.html → README.md
- `My Credit Requests Template` --conceptually_related_to--> `Credit Service`  [INFERRED]
  angular-frontend/src/app/credit/my-requests.html → README.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **E-Bank Microservice System** — readme_discovery_service, readme_gateway_service, readme_customer_service, readme_ebank_service, readme_credit_service, readme_ebank_bot, readme_angular_frontend, readme_keycloak, readme_credit_db, readme_kafka [EXTRACTED 1.00]
- **Discord Linking Flow** — readme_discord_linking, readme_ebank_bot, readme_slash_link_command, readme_discord_agent_security_model, angular_frontend_src_app_accounts_accounts_template, gateway_service_src_main_resources_application_discord_link_route, readme_credit_service [INFERRED 0.85]
- **Credit Request Lifecycle and Advisor Review** — angular_frontend_src_app_credit_credit_form_template, angular_frontend_src_app_credit_my_requests_template, angular_frontend_src_app_advisor_advisor_requests_template, angular_frontend_src_app_advisor_dashboard_template, readme_credit_service [INFERRED 0.85]

## Communities (56 total, 34 thin omitted)

### Community 0 - "Discord Link API"
Cohesion: 0.05
Nodes (13): DiscordLinkCodeResponse, DiscordLinkResponse, DiscordLinkStatus, DiscordLinkControllerTest, TestJwtConfig, CreditServiceApplicationTests, DiscordLinkServiceTest, CustomerServiceApplicationTests (+5 more)

### Community 1 - "Kafka and Security Config"
Cohesion: 0.08
Nodes (8): KafkaConfig, SecurityConfig, SecurityConfig, SecurityConfig, DiscordCommands, KafkaConfig, SecurityConfig, SecurityConfig

### Community 2 - "Credit REST API"
Cohesion: 0.06
Nodes (8): CreditController, DiscordLinkController, CreditRequestDto, CreditRequestResponse, DecisionDto, DiscordLinkLookup, DiscordLinkRequest, CreditMcpTools

### Community 3 - "Customer API and Entrypoints"
Cohesion: 0.06
Nodes (12): AnalyticsServiceApplication, CreditServiceApplication, CustomerController, CustomerServiceApplication, Customer, CustomerRepository, CustomerService, DiscoveryServiceApplication (+4 more)

### Community 4 - "Analytics Event Pipeline"
Cohesion: 0.06
Nodes (10): AnalyticsTopology, AnalyticsController, AccountStatsView, WindowStatsView, AccountStats, OperationEvent, OperationType, CREDIT (+2 more)

### Community 5 - "Angular Build Config"
Cohesion: 0.05
Nodes (38): architect, prefix, projectType, root, schematics, sourceRoot, build, serve (+30 more)

### Community 6 - "Docs and Templates"
Cohesion: 0.13
Nodes (27): Angular CLI, AngularFrontend, Vitest Test Runner, Accounts Template, Advisor Credit Requests Template, Advisor Credit Dashboard Template, App Shell Navigation Template, New Credit Request Form Template (+19 more)

### Community 8 - "Discord Bot Client"
Cohesion: 0.12
Nodes (3): DiscordLinkClient, DiscordLinkException, DiscordLinkClientTest

### Community 9 - "Angular Auth Bootstrap"
Cohesion: 0.15
Nodes (7): App, appConfig, authInterceptor(), KeycloakService, @angular/core, @angular/platform-browser, @angular/router

### Community 10 - "Bank Accounts API"
Cohesion: 0.16
Nodes (4): EbankRestController, BankAccount, BankAccountRepository, EbankService

### Community 11 - "AI Agent Chat Wiring"
Cohesion: 0.15
Nodes (3): EbankAiAgent, EbankChatbotController, DiscordTools

### Community 12 - "Credit Request Model"
Cohesion: 0.19
Nodes (4): CreditRequest, CreditRequestRepository, CreditService, CreditServiceTest

### Community 13 - "Angular API Services"
Cohesion: 0.18
Nodes (9): GATEWAY_URL, DiscordLinkService, Account, AccountListState, RequestStatus, ERROR, SUCCESS, DiscordLinkCode (+1 more)

### Community 17 - "Angular Dependencies"
Cohesion: 0.11
Nodes (17): name, packageManager, private, version, @angular/build, @angular/cli, @angular/compiler, @angular/compiler-cli (+9 more)

### Community 18 - "Credit Domain Types"
Cohesion: 0.13
Nodes (9): CreditStats, Channel, ANGULAR, DISCORD, TELEGRAM, CreditStatus, ACCEPTEE, EN_ATTENTE (+1 more)

### Community 19 - "Angular Feature Components"
Cohesion: 0.24
Nodes (5): CreditService, CreditRequest, CreditStats, CreditStatus, @angular/common

### Community 21 - "Analytics Dashboard UI"
Cohesion: 0.20
Nodes (6): AnalyticsDashboard, AccountStats, AnalyticsService, errorMessage(), WindowStats, rxjs

### Community 22 - "Angular Routing Guards"
Cohesion: 0.16
Nodes (5): Dashboard, routes, roleGuard(), CreditForm, MyRequests

### Community 24 - "Angular Dev Tooling"
Cohesion: 0.13
Nodes (14): devDependencies, @angular/build, @angular/cli, @angular/compiler-cli, jsdom, prettier, typescript, vitest (+6 more)

### Community 27 - "Bank Operation Events"
Cohesion: 0.21
Nodes (5): OperationRequest, OperationType, CREDIT, DEBIT, OperationEvent

### Community 28 - "Angular Core Packages"
Cohesion: 0.17
Nodes (12): dependencies, @angular/common, @angular/compiler, @angular/core, @angular/forms, @angular/platform-browser, @angular/router, bootstrap (+4 more)

### Community 29 - "Persistence Repositories"
Cohesion: 0.26
Nodes (3): DiscordLinkCodeRepository, AccountOperation, AccountOperationRepository

## Knowledge Gaps
- **37 isolated node(s):** `com.saad:analytics-service`, `DEBIT`, `CREDIT`, `@angular/compiler`, `bootstrap` (+32 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 275 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **34 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `DiscordLinkService` connect `Discord Linking Core` to `Discord Link API`, `Discord Link Persistence`, `Credit REST API`, `MCP Tools Services`, `Account Seeder Publisher`, `Discord Link Tests`, `Persistence Repositories`?**
  _High betweenness centrality (0.025) - this node is a cross-community bridge._
- **What connects `com.saad:analytics-service`, `DEBIT`, `CREDIT` to the rest of the system?**
  _37 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Discord Link API` be split into smaller, more focused modules?**
  _Cohesion score 0.05285592497868713 - nodes in this community are weakly interconnected._
- **Why does `BankAccount` connect `Bank Accounts API` to `MCP Tools Services`, `JPA Domain Entities`, `Customer Client Model`, `Account Seeder Publisher`, `Bank Operation Events`, `Bank Operation Tests`?**
  _High betweenness centrality (0.021) - this node is a cross-community bridge._
- **Should `Kafka and Security Config` be split into smaller, more focused modules?**
  _Cohesion score 0.07886904761904762 - nodes in this community are weakly interconnected._
- **Why does `DiscordLinkClient` connect `Discord Bot Client` to `Discord Tool Callback`, `Discord Client HTTP`, `AI Agent Chat Wiring`, `MCP Tools Services`, `Discord Bot Runtime`, `Discord Chat Security Tests`?**
  _High betweenness centrality (0.021) - this node is a cross-community bridge._
- **Should `Credit REST API` be split into smaller, more focused modules?**
  _Cohesion score 0.057539682539682536 - nodes in this community are weakly interconnected._