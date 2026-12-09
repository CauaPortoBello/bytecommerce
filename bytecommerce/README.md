# ByteCommerce — Sistema de Gestão de Pedidos e Pagamentos

Aplicação **Java 17 puro** (sem frameworks) que simula o fluxo de uma loja virtual — cadastro de produtos, criação de pedidos, validação e pagamento — para demonstrar, de forma prática e integrada, a aplicação de **Design Patterns**.

> Projeto autoral, evolução do desafio de conclusão da formação da DIO sobre Padrões de Projeto com Java. Todos os pagamentos são **simulações didáticas**: não há integração financeira real, credenciais ou comunicação com bancos e operadoras.

## Objetivo

Construir uma base de código limpa e testada em que cada padrão de projeto resolve um problema concreto do domínio e participa do fluxo real da aplicação — não apenas existe como classe isolada.

## Problema que resolve

Um fluxo de finalização de pedido mistura várias responsabilidades: validar regras de negócio, escolher o meio de pagamento, calcular descontos, atualizar estoque e status. Sem organização, isso vira um bloco de `if/else` difícil de testar e de estender. O ByteCommerce separa essas responsabilidades e permite, por exemplo, adicionar um novo meio de pagamento ou uma nova regra de validação **sem alterar o código existente**.

## Tecnologias

| Item | Versão / uso |
|------|--------------|
| Java | 17 (records, sealed interfaces, `switch` com setas) |
| Maven | build, testes e empacotamento (JAR executável) |
| JUnit 5 | testes unitários e de integração (inclui testes parametrizados) |
| Git / GitHub | versionamento |

Não há nenhuma dependência de produção; a única dependência do projeto é o JUnit 5, em escopo de teste.

## Funcionalidades

1. Cadastro e consulta de produtos (com busca por nome e controle de estoque).
2. Criação de pedidos com múltiplos produtos (itens repetidos têm as quantidades somadas).
3. Cálculo automático do valor total com `BigDecimal` (duas casas, arredondamento `HALF_UP`).
4. Validação dos pedidos por uma cadeia de regras configuráveis.
5. Processamento de pagamentos simulados.
6. Suporte a **PIX** (aprovação imediata com desconto), **cartão de crédito** (validação de número pelo algoritmo de Luhn, parcelas e limite) e **boleto** (gerado com vencimento, pagamento pendente).
7. Consulta do resultado do processamento e do histórico de tentativas de cada pedido.
8. Tratamento de erros com exceções específicas (`ByteCommerceException` e subclasses).

### Regras de negócio (valores padrão em `application.properties`)

| Regra | Valor padrão |
|-------|--------------|
| Máximo de produtos distintos por pedido | 10 |
| Máximo de unidades por produto | 10 |
| Valor mínimo do pedido | R$ 10,00 |
| Desconto no PIX | 5% |
| Máximo de parcelas no cartão (sem juros) | 12 |
| Prazo de vencimento do boleto | 3 dias |

Resultado do pagamento e efeito no pedido:

| Resultado | Pedido | Estoque |
|-----------|--------|---------|
| Aprovado (PIX, cartão) | `PAID` | baixado |
| Pendente (boleto) | `AWAITING_PAYMENT` | reservado (baixado) |
| Recusado (saldo/limite insuficiente) | `PAYMENT_REFUSED` — pode ser pago novamente | inalterado |

## Design Patterns aplicados

| Padrão | Onde está | Como participa do fluxo |
|--------|-----------|-------------------------|
| **Singleton** | `config.AppConfig` | Instância única, imutável e thread-safe (*initialization-on-demand holder*), carregada de `application.properties`. Fábricas e a cadeia de validação leem dela limites, desconto do PIX, parcelas e prazo do boleto. |
| **Strategy** | `strategy.PaymentStrategy` e implementações `PixPaymentStrategy`, `CreditCardPaymentStrategy`, `BoletoPaymentStrategy` (base comum em `AbstractPaymentStrategy`) | Cada meio de pagamento encapsula suas regras atrás da mesma interface. O método é escolhido em tempo de execução a partir do tipo de dado de pagamento informado. |
| **Factory Method** | `factory.PaymentProcessorFactory` (criador abstrato com `createProcessor()`) e `PixProcessorFactory`, `CreditCardProcessorFactory`, `BoletoProcessorFactory`; `PaymentProcessorFactoryRegistry` mapeia método → fábrica | O `PaymentService` obtém a fábrica do método e chama `processPayment`, sem conhecer a estratégia concreta. Novos métodos entram com `registry.register(...)`. |
| **Chain of Responsibility** | `validation.OrderValidationHandler`, `AbstractOrderValidationHandler` e os elos `OrderStatus…`, `Customer…`, `EmptyOrder…`, `Quantity…`, `Stock…`, `MinimumValue…`; montagem em `OrderValidationChain` | Todo `checkout` passa pela cadeia. Cada elo valida um aspecto e repassa ao próximo; o primeiro que reprovar interrompe o fluxo com `OrderValidationException` (que informa o elo responsável). |
| **Facade** | `facade.OrderCheckoutFacade` | Ponto único de uso: cadastra produtos, cria pedidos, valida, paga, atualiza o status e baixa o estoque. O cliente (por exemplo, a classe `Main`) não conhece serviços, fábricas ou validadores. |

## Arquitetura e estrutura de diretórios

```
bytecommerce/
├── src/
│   ├── main/
│   │   ├── java/com/cauaporto/bytecommerce/
│   │   │   ├── Main.java                 # demonstração executável
│   │   │   ├── config/                   # AppConfig (Singleton)
│   │   │   ├── model/                    # Product, Order, OrderItem, PaymentData, PaymentResult, enums
│   │   │   ├── service/                  # ProductService, OrderService, PaymentService
│   │   │   ├── strategy/                 # PaymentStrategy e estratégias de PIX, cartão e boleto
│   │   │   ├── factory/                  # Factory Method dos processadores de pagamento
│   │   │   ├── facade/                   # OrderCheckoutFacade
│   │   │   ├── validation/               # Chain of Responsibility das validações
│   │   │   └── exception/                # exceções de negócio
│   │   └── resources/application.properties
│   └── test/java/com/cauaporto/bytecommerce/   # testes JUnit 5 (mesmos pacotes)
├── docs/arquitetura.md                   # diagramas Mermaid
├── README.md
├── pom.xml
├── .gitignore
└── LICENSE
```

Dependências entre pacotes: `facade` → `service` e `validation`; `service` → `factory` → `strategy` → `model`; `config` e `exception` são usados pelos demais. Os diagramas completos estão em [docs/arquitetura.md](docs/arquitetura.md).

Detalhes de projeto:

- `PaymentData` é uma *sealed interface* com três `record`s (`PixPaymentData`, `CardPaymentData`, `BoletoPaymentData`): o tipo de dado define o método de pagamento.
- `CardPaymentData` mascara o número do cartão em `toString()` e nas mensagens de resultado.
- Os dados ficam **em memória** (sem banco de dados) e os serviços não são thread-safe; veja as melhorias futuras.

## Pré-requisitos

- JDK 17 ou superior (`java -version`)
- Maven 3.8 ou superior (`mvn -version`)
- Git (opcional, para clonar o repositório)

## Instalação

```bash
git clone https://github.com/<seu-usuario>/bytecommerce.git
cd bytecommerce
```

## Compilação

```bash
mvn clean compile
```

Para gerar o JAR executável (executa também os testes):

```bash
mvn clean package
```

## Execução

```bash
java -jar target/bytecommerce-1.0.0.jar
```

Se os acentos aparecerem incorretos no terminal, execute com `java -Dfile.encoding=UTF-8 -jar target/bytecommerce-1.0.0.jar` (no Windows, use também `chcp 65001`).

## Execução dos testes

```bash
mvn clean test
```

A suíte tem **116 casos de teste** em 13 classes (testes parametrizados contados individualmente), cobrindo:

| Área | Classe de teste |
|------|-----------------|
| Cadastro e consulta de produtos | `ProductTest`, `ProductServiceTest` |
| Criação de pedidos e cálculo de totais | `OrderTest`, `OrderServiceTest` |
| Validações (cada elo e a cadeia) | `OrderValidationChainTest` |
| Pagamentos por PIX, cartão e boleto, incluindo saldo/limite insuficiente e dados inválidos | `PixPaymentStrategyTest`, `CreditCardPaymentStrategyTest`, `BoletoPaymentStrategyTest` |
| Fábricas e registro de processadores | `PaymentProcessorFactoryTest` |
| Configuração (Singleton, inclusive entre threads) | `AppConfigTest` |
| Integração do fluxo completo de finalização | `OrderCheckoutFacadeTest`, `MainTest` |
| Comportamento dos cinco Design Patterns | `DesignPatternsTest` |

## Exemplos de uso

Uso direto da fachada:

```java
AppConfig config = AppConfig.getInstance();
OrderCheckoutFacade facade = OrderCheckoutFacade.createDefault(config);

Product mouse = facade.registerProduct("Mouse Gamer", new BigDecimal("149.90"), 15);
Order order = facade.createOrder("Ana Souza", Map.of(mouse.getId(), 2));

PaymentResult result = facade.checkout(order.getId(),
        new PixPaymentData("ana@email.com", new BigDecimal("500.00")));

System.out.println(result.status() + " - " + result.message());
System.out.println("A pagar: " + config.formatMoney(result.finalAmount()));
System.out.println("Pedido: " + facade.findOrder(order.getId()).getStatus());
```

Saída:

```
APPROVED - Pagamento PIX aprovado com 5% de desconto.
A pagar: R$ 284,81
Pedido: PAID
```

Os outros métodos usam `CardPaymentData(titular, número, limiteDisponível, parcelas)` e `BoletoPaymentData(cpfOuCnpj)`. Erros de regra de negócio lançam subclasses de `ByteCommerceException`.

### Saída da demonstração (`Main`)

Os códigos de transação são aleatórios e a data de vencimento do boleto depende do dia da execução.

```
=== ByteCommerce - Sistema de Gestão de Pedidos e Pagamentos ===

=== 1. Cadastro de produtos ===
  PROD-001 | Teclado Mecânico   | R$ 299,90  | estoque: 10
  PROD-002 | Mouse Gamer        | R$ 149,90  | estoque: 15
  PROD-003 | Monitor 24"        | R$ 899,00  | estoque: 5
  PROD-004 | Cabo HDMI          | R$ 29,90   | estoque: 50

=== 2. Pedido pago com PIX ===
  ORD-0001 (Ana Souza)
    1x Teclado Mecânico = R$ 299,90
    2x Mouse Gamer = R$ 299,80
    Total: R$ 599,70
  Pagamento APROVADO - Pagamento PIX aprovado com 5% de desconto.
    Método: PIX | Total: R$ 599,70 | Desconto: R$ 29,99 | A pagar: R$ 569,71 | Transação: PIX-4772E470

=== 3. Pedido no cartão: limite insuficiente e nova tentativa ===
  ORD-0002 (Bruno Lima)
    1x Monitor 24" = R$ 899,00
    3x Cabo HDMI = R$ 89,70
    Total: R$ 988,70
  Pagamento RECUSADO - Limite insuficiente: valor a pagar 988.70, limite disponível 500.00.
    Método: Cartão de crédito | Total: R$ 988,70 | Desconto: R$ 0,00 | A pagar: R$ 988,70 | Transação: N/A
  Pagamento APROVADO - Pagamento aprovado no cartão **** **** **** 1111 em 3x de 329.57.
    Método: Cartão de crédito | Total: R$ 988,70 | Desconto: R$ 0,00 | A pagar: R$ 988,70 | Transação: CARD-4B0D073F

=== 4. Pedido com boleto ===
  ORD-0003 (Carla Dias)
    2x Cabo HDMI = R$ 59,80
    1x Mouse Gamer = R$ 149,90
    Total: R$ 209,70
  Pagamento PENDENTE - Boleto gerado (simulação) com vencimento em 12/12/2026. Aguardando compensação.
    Método: Boleto bancário | Total: R$ 209,70 | Desconto: R$ 0,00 | A pagar: R$ 209,70 | Transação: BOL-1C3B86EF

=== 5. Situações inválidas tratadas ===
  [ERRO TRATADO] Pedido sem itens -> O pedido não possui itens.
  [ERRO TRATADO] Quantidade acima do limite -> Quantidade acima do limite de 10 unidades para o produto Cabo HDMI.
  [ERRO TRATADO] Produto inexistente -> Produto não encontrado: PROD-999
  [ERRO TRATADO] Cartão com número inválido -> Número de cartão inválido.
  [ERRO TRATADO] Pedido já pago -> O pedido ORD-0001 não pode ser finalizado (status: Pago).

=== 6. Consulta de pedidos e resultados de pagamento ===
  ORD-0001 | Ana Souza     | R$ 599,70    | Pago                   | PIX / Aprovado
  ORD-0002 | Bruno Lima    | R$ 988,70    | Pago                   | Cartão de crédito / Aprovado
  ORD-0003 | Carla Dias    | R$ 209,70    | Aguardando pagamento   | Boleto bancário / Pendente
  ORD-0004 | Diego Alves   | R$ 0,00      | Criado                 | sem pagamento processado
  ORD-0005 | Elisa Rocha   | R$ 328,90    | Criado                 | sem pagamento processado
  ORD-0006 | Gabriela Reis | R$ 29,90     | Criado                 | sem pagamento processado

=== 7. Estoque final ===
  PROD-001 | Teclado Mecânico   | R$ 299,90  | estoque: 9
  PROD-002 | Mouse Gamer        | R$ 149,90  | estoque: 12
  PROD-003 | Monitor 24"        | R$ 899,00  | estoque: 4
  PROD-004 | Cabo HDMI          | R$ 29,90   | estoque: 45
```

## Possíveis melhorias futuras

- Persistência em banco de dados (por exemplo, JDBC ou JPA) no lugar do armazenamento em memória.
- Serviços thread-safe e controle de concorrência no estoque.
- Confirmação assíncrona da compensação do boleto (mudando o pedido de `AWAITING_PAYMENT` para `PAID`) e liberação de estoque reservado por expiração.
- Validação de dígitos verificadores de CPF/CNPJ e novos meios de pagamento via `registry.register(...)`.
- Interface de linha de comando interativa ou API REST sobre a fachada.
- Pipeline de integração contínua (GitHub Actions) executando `mvn verify`.

## Autor

**Cauã Porto Bello**

- GitHub: [github.com/CauaPortoBello](https://github.com/CauaPortoBello)
- LinkedIn: [linkedin.com/in/caua-porto-bello](https://linkedin.com/in/caua-porto-bello)

## Licença

Distribuído sob a licença MIT. Consulte o arquivo [LICENSE](LICENSE).
