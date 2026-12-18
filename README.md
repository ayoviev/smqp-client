# SMQP Client

A command-line client in Java 21 for **SMQP** (Simple Message Queuing Protocol), a text-based, AMQP-inspired
protocol for talking to a message broker over TCP. It supports publishing messages and subscribing to queues
through exchanges.

Originally written as part of a Distributed Systems course at TU Wien.

## Features

- Connects to a broker over a plain TCP socket and performs the `ok SMQP` handshake
- Declares exchanges of several types (`DEFAULT`, `DIRECT`, `FANOUT`, `TOPIC`) and binds queues with binding keys
- Publishes messages with routing keys
- Subscribes to a queue; incoming messages are printed on a dedicated background thread
- Interactive CLI with input validation (`ok` / `error` replies)
- Broker addresses are configured through `.properties` files

## Architecture

| Package | Responsibility |
|---|---|
| `dslab.client` | Application entry point and lifecycle (`Client`) |
| `dslab.cli` | Interactive command loop and command parsing (`ClientCLI`) |
| `dslab.connection` | Protocol implementation: `Channel` (socket I/O), `Subscription` (receiver thread) |
| `dslab.config` | Loads per-client configuration from the classpath |

The CLI depends on interfaces (`IClient`, `IChannel`, `IClientCLI`), which keeps the protocol layer easy to swap or mock.

## Build and run

Requires JDK 21 and Maven.

```bash
mvn compile
mvn exec:java@client-0     # also client-1, client-2
```

Brokers are defined in `src/main/resources/client-N.properties`:

```properties
broker-0.host=localhost
broker-0.port=20000
```

## CLI commands

| Command | Description |
|---|---|
| `channel <broker>` | Connect to a broker defined in the config (e.g. `broker-0`) |
| `publish <exchange> <type> <routingKey> <message>` | Declare the exchange and publish a message |
| `subscribe <exchange> <type> <queue> <bindingKey>` | Declare, bind and start receiving messages; press Enter to stop |
| `shutdown` | Disconnect and exit |

Each command replies with `ok` or `error`.

## Tech

Java 21, Maven, SLF4J, Lombok, Log4j2 config; JUnit 5 / AssertJ / Awaitility available for tests.

## Note

The test suite and broker mock used during the course belong to the course and are not included.
