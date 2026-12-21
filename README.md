# Low-Level Design Implementations

Java 17 reference implementations for the open feature requests in this repository.
Each system lives under `src/main/java/com/lld/<system>` and has focused JUnit coverage.

Build and run tests:

```bash
mvn test
```

## Ride-hailing design

The Uber ride-hailing implementation is in
[`src/main/java/com/lld/ride/RideHailing.java`](src/main/java/com/lld/ride/RideHailing.java).
The architecture, UML, lifecycle, and booking/matching/payment sequences are documented in
[docs/uber-ride-hailing.md](docs/uber-ride-hailing.md).
