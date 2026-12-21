# Uber Ride-Hailing Architecture

## UML class diagram

```mermaid
classDiagram
  direction LR

  class User
  class Rider
  class Driver
  class Vehicle
  class Location
  class Ride
  class Trip
  class Payment
  class RideHailing
  class RideMatchingStrategy
  class NearestDriverStrategy
  class FareCalculator
  class DistanceFareCalculator
  class PaymentProcessor
  class AutoPaymentProcessor
  class RideFactory
  class RideObserver

  User <|-- Rider
  User <|-- Driver
  Driver "1" *-- "0..1" Vehicle
  Ride "1" --> "1" Location : pickup
  Ride "1" --> "1" Location : dropoff
  Rider "1" --> "*" Ride : requests
  Ride "1" --> "0..1" Trip
  Trip "*" --> "1" Driver
  Trip "1" --> "0..1" Payment
  RideHailing --> RideFactory
  RideHailing --> RideMatchingStrategy
  RideHailing --> FareCalculator
  RideHailing --> PaymentProcessor
  RideHailing --> "*" RideObserver
  RideMatchingStrategy <|.. NearestDriverStrategy
  FareCalculator <|.. DistanceFareCalculator
  PaymentProcessor <|.. AutoPaymentProcessor
```

**Applied principles**

- **SRP:** matching, fare calculation, payment, notifications, and ride coordination are separate responsibilities.
- **OCP:** strategy interfaces allow new matching, fare, and payment implementations without modifying the coordinator.
- **LSP:** user subtypes preserve the `User` contract.
- **ISP:** matching, fare, payment, and observer interfaces expose only their required operation.
- **DIP:** `RideHailing` depends on interfaces and is supplied configurable implementations.

## Ride lifecycle

```mermaid
stateDiagram-v2
  [*] --> REQUESTED
  REQUESTED --> MATCHED
  REQUESTED --> NO_DRIVER_FOUND
  REQUESTED --> CANCELLED
  MATCHED --> OFFERED
  OFFERED --> ACCEPTED
  OFFERED --> REJECTED
  REJECTED --> REQUESTED
  ACCEPTED --> IN_PROGRESS
  IN_PROGRESS --> COMPLETED
  REQUESTED --> CANCELLED
  MATCHED --> CANCELLED
  OFFERED --> CANCELLED
  ACCEPTED --> CANCELLED
  IN_PROGRESS --> CANCELLED
  COMPLETED --> [*]
  CANCELLED --> [*]
  NO_DRIVER_FOUND --> [*]
```

## Ride booking and matching sequence

```mermaid
sequenceDiagram
  actor Rider
  participant RideService as RideHailing
  participant RideFactory
  participant Matcher as RideMatchingStrategy
  participant Driver
  participant Observer as RideObserver

  Rider->>RideService: requestRide(riderId, pickup, dropoff, rideType)
  RideService->>RideFactory: create(...)
  RideFactory-->>RideService: Ride(REQUESTED)
  RideService-->>Rider: Ride

  RideService->>Matcher: match(availableDrivers, pickup, radius)
  Matcher-->>RideService: nearest Driver / none
  alt Driver found
    RideService->>RideService: create Trip and set MATCHED/OFFERED
    RideService->>Observer: onRideStatusChanged(...)
    RideService->>Driver: offer trip
    Driver->>RideService: accept(tripId)
    RideService->>Observer: notify ACCEPTED
  else No driver
    RideService->>Observer: notify NO_DRIVER_FOUND
  end
```

## Payment sequence

```mermaid
sequenceDiagram
  actor Driver
  participant RideService as RideHailing
  participant Fare as FareCalculator
  participant Payment as PaymentProcessor
  participant Observer as RideObserver

  Driver->>RideService: complete(tripId)
  RideService->>Fare: calculate(ride, trip)
  Fare-->>RideService: fare
  RideService->>RideService: transition IN_PROGRESS -> COMPLETED
  RideService->>Payment: process(trip, fare)
  Payment-->>RideService: PAID Payment
  RideService->>Observer: notify COMPLETED
  RideService-->>Driver: true
```
