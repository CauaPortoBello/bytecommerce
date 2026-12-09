# Arquitetura do ByteCommerce

Este documento descreve a organização do código, a responsabilidade de cada pacote e o fluxo de finalização de um pedido. Os diagramas usam [Mermaid](https://mermaid.js.org/) e são renderizados automaticamente pelo GitHub.

## Pacotes e responsabilidades

| Pacote | Responsabilidade |
|--------|------------------|
| `config` | `AppConfig` (Singleton): configurações centralizadas lidas de `application.properties`. |
| `model` | Entidades e objetos de valor: `Product`, `Order`, `OrderItem`, `PaymentData` (sealed) e seus `record`s, `PaymentResult`, enums e `Money`. |
| `service` | Casos de uso sobre os dados em memória: `ProductService`, `OrderService`, `PaymentService`. |
| `strategy` | Padrão Strategy: `PaymentStrategy` e as estratégias de PIX, cartão e boleto. |
| `factory` | Padrão Factory Method: `PaymentProcessorFactory`, fábricas concretas e `PaymentProcessorFactoryRegistry`. |
| `facade` | Padrão Facade: `OrderCheckoutFacade`, ponto único de entrada. |
| `validation` | Padrão Chain of Responsibility: elos de validação e `OrderValidationChain`. |
| `exception` | Exceções de negócio, todas derivadas de `ByteCommerceException`. |

## Diagrama de classes

```mermaid
classDiagram
    direction TB

    class Main

    class AppConfig {
        <<Singleton>>
        +getInstance() AppConfig
        +getPixDiscountPercent() BigDecimal
        +getMaxCardInstallments() int
        +formatMoney(BigDecimal) String
    }

    class OrderCheckoutFacade {
        <<Facade>>
        +createDefault(AppConfig) OrderCheckoutFacade
        +registerProduct(name, price, stock) Product
        +createOrder(customer, items) Order
        +checkout(orderId, PaymentData) PaymentResult
        +placeAndCheckout(customer, items, PaymentData) PaymentResult
        +findPaymentResult(orderId) Optional
    }

    class ProductService
    class OrderService
    class PaymentService

    class OrderValidationChain {
        +createDefault(AppConfig) OrderValidationChain
        +validate(Order) void
    }
    class OrderValidationHandler {
        <<interface>>
        +setNext(OrderValidationHandler) OrderValidationHandler
        +validate(Order) void
    }
    class AbstractOrderValidationHandler {
        <<abstract>>
        #check(Order) void
    }
    class OrderStatusValidationHandler
    class CustomerValidationHandler
    class EmptyOrderValidationHandler
    class QuantityValidationHandler
    class StockValidationHandler
    class MinimumValueValidationHandler

    class PaymentProcessorFactoryRegistry {
        +register(PaymentProcessorFactory) void
        +forMethod(PaymentMethod) PaymentProcessorFactory
    }
    class PaymentProcessorFactory {
        <<abstract>>
        +createProcessor() PaymentStrategy
        +processPayment(Order, PaymentData) PaymentResult
    }
    class PixProcessorFactory
    class CreditCardProcessorFactory
    class BoletoProcessorFactory

    class PaymentStrategy {
        <<interface>>
        +getMethod() PaymentMethod
        +pay(Order, PaymentData) PaymentResult
    }
    class AbstractPaymentStrategy~T~ {
        <<abstract>>
        #process(Order, T) PaymentResult
    }
    class PixPaymentStrategy
    class CreditCardPaymentStrategy
    class BoletoPaymentStrategy

    class Order
    class OrderItem
    class Product
    class PaymentData {
        <<sealed interface>>
    }
    class PaymentResult {
        <<record>>
    }

    Main --> OrderCheckoutFacade
    Main --> AppConfig
    OrderCheckoutFacade --> ProductService
    OrderCheckoutFacade --> OrderService
    OrderCheckoutFacade --> PaymentService
    OrderCheckoutFacade --> OrderValidationChain
    OrderService --> ProductService
    PaymentService --> PaymentProcessorFactoryRegistry

    OrderValidationChain --> OrderValidationHandler
    OrderValidationHandler <|.. AbstractOrderValidationHandler
    AbstractOrderValidationHandler <|-- OrderStatusValidationHandler
    AbstractOrderValidationHandler <|-- CustomerValidationHandler
    AbstractOrderValidationHandler <|-- EmptyOrderValidationHandler
    AbstractOrderValidationHandler <|-- QuantityValidationHandler
    AbstractOrderValidationHandler <|-- StockValidationHandler
    AbstractOrderValidationHandler <|-- MinimumValueValidationHandler
    AbstractOrderValidationHandler --> OrderValidationHandler : next

    PaymentProcessorFactoryRegistry --> PaymentProcessorFactory
    PaymentProcessorFactory <|-- PixProcessorFactory
    PaymentProcessorFactory <|-- CreditCardProcessorFactory
    PaymentProcessorFactory <|-- BoletoProcessorFactory
    PaymentProcessorFactory ..> PaymentStrategy : creates

    PaymentStrategy <|.. AbstractPaymentStrategy
    AbstractPaymentStrategy <|-- PixPaymentStrategy
    AbstractPaymentStrategy <|-- CreditCardPaymentStrategy
    AbstractPaymentStrategy <|-- BoletoPaymentStrategy

    PixProcessorFactory ..> AppConfig
    CreditCardProcessorFactory ..> AppConfig
    BoletoProcessorFactory ..> AppConfig
    OrderValidationChain ..> AppConfig

    PaymentStrategy ..> PaymentResult
    PaymentStrategy ..> PaymentData
    Order "1" *-- "many" OrderItem : itens
    OrderItem --> Product
```

## Fluxo de finalização de um pedido

```mermaid
sequenceDiagram
    actor Cliente
    participant F as OrderCheckoutFacade
    participant C as OrderValidationChain
    participant P as PaymentService
    participant R as FactoryRegistry
    participant FM as PaymentProcessorFactory
    participant S as PaymentStrategy
    participant PS as ProductService

    Cliente->>F: checkout(orderId, paymentData)
    F->>C: validate(order)
    alt pedido reprovado por algum elo
        C-->>F: OrderValidationException
        F-->>Cliente: erro de validação (nada é pago)
    else pedido válido
        C-->>F: ok
        F->>P: process(order, paymentData)
        P->>R: forMethod(paymentData.method())
        R-->>P: fábrica do método
        P->>FM: processPayment(order, paymentData)
        FM->>S: createProcessor().pay(order, paymentData)
        S-->>FM: PaymentResult
        FM-->>P: PaymentResult
        P-->>F: PaymentResult
        alt aprovado
            F->>F: order.markPaid()
            F->>PS: decreaseStock(order)
        else pendente (boleto)
            F->>F: order.markAwaitingPayment()
            F->>PS: decreaseStock(order)
        else recusado
            F->>F: order.markPaymentRefused()
        end
        F-->>Cliente: PaymentResult
    end
```

## Cadeia de validação (ordem padrão)

```mermaid
flowchart LR
    A[Pedido] --> B[Status<br/>aberto para finalização?]
    B -->|ok| C[Cliente<br/>nome informado?]
    C -->|ok| D[Itens<br/>pedido não vazio?]
    D -->|ok| E[Quantidade<br/>limites por item e distintos]
    E -->|ok| F[Estoque<br/>quantidade disponível?]
    F -->|ok| G[Valor mínimo<br/>total suficiente?]
    G -->|ok| H[Pedido validado]
    B -->|reprovado| X[OrderValidationException]
    C -->|reprovado| X
    D -->|reprovado| X
    E -->|reprovado| X
    F -->|reprovado| X
    G -->|reprovado| X
```

## Ciclo de vida do pedido

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PAID : pagamento aprovado
    CREATED --> AWAITING_PAYMENT : boleto gerado
    CREATED --> PAYMENT_REFUSED : saldo ou limite insuficiente
    PAYMENT_REFUSED --> PAID : nova tentativa aprovada
    PAYMENT_REFUSED --> AWAITING_PAYMENT : nova tentativa com boleto
    PAYMENT_REFUSED --> PAYMENT_REFUSED : nova tentativa recusada
    PAID --> [*]
    AWAITING_PAYMENT --> [*]
```

## Decisões de projeto

- **Estratégia escolhida pelo dado, não por `if`:** `PaymentData` é uma sealed interface; cada `record` informa o seu `PaymentMethod`, e o registro de fábricas traduz método em fábrica.
- **Extensibilidade (aberto/fechado):** um novo meio de pagamento exige um novo `record` de dados, uma estratégia e uma fábrica, registrada com `PaymentProcessorFactoryRegistry.register(...)`. Novas regras de validação são novos elos encadeados com `setNext(...)`.
- **Dependências injetadas por construtor:** estratégias, fábricas, serviços, cadeia e fachada recebem o que precisam; apenas `AppConfig` é global, por ser configuração imutável.
- **Dinheiro com `BigDecimal`:** duas casas decimais, arredondamento `HALF_UP`, centralizado em `Money`.
- **Falhas explícitas:** dados inválidos lançam exceções específicas; recusas de negócio (saldo ou limite insuficiente) são resultados `REFUSED`, não exceções.
- **Limites conhecidos:** armazenamento em memória e serviços sem controle de concorrência.
