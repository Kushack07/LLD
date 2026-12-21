package com.lld.ride;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Interview-ready Uber ride-hailing low-level design.
 *
 * <p>The public API keeps the compact dispatch/accept/start/complete methods while
 * exposing the entities and extension points needed for the full ride lifecycle.
 */
public class RideHailing {
  public enum DriverStatus { AVAILABLE, ON_TRIP, OFFLINE }
  public enum TripStatus {
    REQUESTED, MATCHED, OFFERED, ACCEPTED, IN_PROGRESS, STARTED,
    COMPLETED, CANCELLED, NO_DRIVER_FOUND, REJECTED
  }
  public enum PaymentStatus { PENDING, PAID, FAILED, REFUNDED }
  public enum RideType { UBER_X, UBER_XL, UBER_POOL }

  public record Location(double lat, double lon) {
    public double distance(Location other) {
      Objects.requireNonNull(other, "other location");
      double x = lat - other.lat;
      double y = lon - other.lon;
      return Math.sqrt(x * x + y * y);
    }
  }

  public static abstract class User {
    public final String id;
    public final String name;
    public volatile boolean active = true;

    protected User(String id, String name) {
      requireText(id, "id");
      requireText(name, "name");
      this.id = id;
      this.name = name;
    }
  }

  public static class Rider extends User {
    private final List<String> rideHistory = new ArrayList<>();

    public Rider(String id, String name) {
      super(id, name);
    }

    public void addRideToHistory(String rideId) {
      rideHistory.add(rideId);
    }

    public List<String> rideHistory() {
      return List.copyOf(rideHistory);
    }
  }

  public static class Vehicle {
    public final String plateNumber;
    public final String model;
    public final RideType rideType;

    public Vehicle(String plateNumber, String model, RideType rideType) {
      requireText(plateNumber, "plateNumber");
      requireText(model, "model");
      this.plateNumber = plateNumber;
      this.model = model;
      this.rideType = Objects.requireNonNull(rideType, "rideType");
    }
  }

  public static class Driver extends User {
    public final Vehicle vehicle;
    public volatile Location location;
    public volatile DriverStatus status = DriverStatus.AVAILABLE;

    public Driver(String id, Location location) {
      this(id, id, null, location);
    }

    public Driver(String id, String name, Vehicle vehicle, Location location) {
      super(id, name);
      this.location = Objects.requireNonNull(location, "location");
      this.vehicle = vehicle;
    }
  }

  public static class Ride {
    public final String id;
    public final String riderId;
    public final Location pickup;
    public final Location dropoff;
    public final RideType rideType;
    public volatile TripStatus status;

    public Ride(String id, String riderId, Location pickup, Location dropoff, RideType rideType) {
      this.id = requireText(id, "ride id");
      this.riderId = requireText(riderId, "riderId");
      this.pickup = Objects.requireNonNull(pickup, "pickup");
      this.dropoff = Objects.requireNonNull(dropoff, "dropoff");
      this.rideType = Objects.requireNonNull(rideType, "rideType");
      this.status = TripStatus.REQUESTED;
    }
  }

  public static class Trip {
    public final String id;
    public final String riderId;
    public final String driverId;
    public final String rideId;
    public final RideType rideType;
    public volatile TripStatus status;
    public volatile double fare;
    public volatile PaymentStatus paymentStatus = PaymentStatus.PENDING;

    public Trip(String id, String riderId, String driverId) {
      this(id, riderId, driverId, null, RideType.UBER_X);
    }

    public Trip(String id, String riderId, String driverId, String rideId, RideType rideType) {
      this.id = requireText(id, "trip id");
      this.riderId = requireText(riderId, "riderId");
      this.driverId = requireText(driverId, "driverId");
      this.rideId = rideId;
      this.rideType = Objects.requireNonNull(rideType, "rideType");
      this.status = TripStatus.OFFERED;
    }
  }

  public static class Payment {
    public final String id;
    public final String tripId;
    public final double amount;
    public volatile PaymentStatus status;

    public Payment(String id, String tripId, double amount) {
      this.id = requireText(id, "payment id");
      this.tripId = requireText(tripId, "tripId");
      this.amount = amount;
      this.status = PaymentStatus.PENDING;
    }
  }

  public interface RideMatchingStrategy {
    Optional<Driver> match(List<Driver> availableDrivers, Location pickup, double radius);
  }

  public static class NearestDriverStrategy implements RideMatchingStrategy {
    @Override
    public Optional<Driver> match(List<Driver> availableDrivers, Location pickup, double radius) {
      return availableDrivers.stream()
          .filter(Objects::nonNull)
          .filter(d -> d.status == DriverStatus.AVAILABLE)
          .filter(d -> d.location.distance(pickup) <= radius)
          .min(Comparator.comparingDouble(d -> d.location.distance(pickup)));
    }
  }

  public interface FareCalculator {
    double calculate(Ride ride, Trip trip);
  }

  public static class DistanceFareCalculator implements FareCalculator {
    private final double baseFare;
    private final double perDistanceUnit;

    public DistanceFareCalculator(double baseFare, double perDistanceUnit) {
      if (baseFare < 0 || perDistanceUnit < 0) throw new IllegalArgumentException("fare values must be non-negative");
      this.baseFare = baseFare;
      this.perDistanceUnit = perDistanceUnit;
    }

    @Override
    public double calculate(Ride ride, Trip trip) {
      if (ride == null) return baseFare;
      double distance = ride.pickup.distance(ride.dropoff);
      double multiplier = ride.rideType == RideType.UBER_XL ? 1.5
          : ride.rideType == RideType.UBER_POOL ? 0.8 : 1.0;
      return baseFare + distance * perDistanceUnit * multiplier;
    }
  }

  public interface PaymentProcessor {
    Payment process(Trip trip, double amount);
  }

  public static class AutoPaymentProcessor implements PaymentProcessor {
    @Override
    public Payment process(Trip trip, double amount) {
      if (trip == null) throw new IllegalArgumentException("trip is required");
      if (amount < 0) throw new IllegalArgumentException("amount must be non-negative");
      Payment payment = new Payment(UUID.randomUUID().toString(), trip.id, amount);
      payment.status = PaymentStatus.PAID;
      trip.paymentStatus = PaymentStatus.PAID;
      return payment;
    }
  }

  public interface RideObserver {
    void onRideStatusChanged(String rideId, TripStatus oldStatus, TripStatus newStatus);
  }

  public static class RideFactory {
    public Ride create(String riderId, Location pickup, Location dropoff, RideType rideType) {
      return new Ride(UUID.randomUUID().toString(), riderId, pickup, dropoff, rideType);
    }
  }

  public static final class RideConfiguration {
    private static final RideConfiguration INSTANCE = new RideConfiguration();
    public volatile double defaultRadius = 10.0;

    private RideConfiguration() {}

    public static RideConfiguration getInstance() {
      return INSTANCE;
    }
  }

  public static class RideNotFoundException extends RuntimeException {
    public RideNotFoundException(String id) { super("Ride or trip not found: " + id); }
  }

  public static class InvalidTransitionException extends RuntimeException {
    public InvalidTransitionException(TripStatus from, TripStatus to) {
      super("Invalid ride transition: " + from + " -> " + to);
    }
  }

  private final Map<String, Rider> riders = new ConcurrentHashMap<>();
  private final Map<String, Driver> drivers = new ConcurrentHashMap<>();
  private final Map<String, Ride> rides = new LinkedHashMap<>();
  private final Map<String, Trip> trips = new LinkedHashMap<>();
  private final Map<String, Payment> payments = new ConcurrentHashMap<>();
  private final List<RideObserver> observers = new ArrayList<>();
  private final ReentrantLock lock = new ReentrantLock();
  private volatile RideMatchingStrategy matchingStrategy = new NearestDriverStrategy();
  private volatile FareCalculator fareCalculator = new DistanceFareCalculator(5.0, 2.0);
  private volatile PaymentProcessor paymentProcessor = new AutoPaymentProcessor();
  private final RideFactory rideFactory = new RideFactory();

  private final Map<TripStatus, Set<TripStatus>> allowedTransitions = new EnumMap<>(TripStatus.class);

  public RideHailing() {
    allowedTransitions.put(TripStatus.REQUESTED,
        EnumSet.of(TripStatus.MATCHED, TripStatus.NO_DRIVER_FOUND, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.MATCHED,
        EnumSet.of(TripStatus.OFFERED, TripStatus.ACCEPTED, TripStatus.REJECTED, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.OFFERED,
        EnumSet.of(TripStatus.ACCEPTED, TripStatus.REJECTED, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.ACCEPTED,
        EnumSet.of(TripStatus.IN_PROGRESS, TripStatus.STARTED, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.IN_PROGRESS,
        EnumSet.of(TripStatus.COMPLETED, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.STARTED,
        EnumSet.of(TripStatus.COMPLETED, TripStatus.CANCELLED));
    allowedTransitions.put(TripStatus.NO_DRIVER_FOUND,
        EnumSet.of(TripStatus.REQUESTED, TripStatus.MATCHED, TripStatus.CANCELLED));
  }

  public void setMatchingStrategy(RideMatchingStrategy strategy) {
    matchingStrategy = Objects.requireNonNull(strategy, "matchingStrategy");
  }

  public void setFareCalculator(FareCalculator calculator) {
    fareCalculator = Objects.requireNonNull(calculator, "fareCalculator");
  }

  public void setPaymentProcessor(PaymentProcessor processor) {
    paymentProcessor = Objects.requireNonNull(processor, "paymentProcessor");
  }

  public void addObserver(RideObserver observer) {
    observers.add(Objects.requireNonNull(observer, "observer"));
  }

  public void removeObserver(RideObserver observer) {
    observers.remove(observer);
  }

  public void addRider(Rider rider) {
    Objects.requireNonNull(rider, "rider");
    riders.put(rider.id, rider);
  }

  public void addDriver(Driver driver) {
    Objects.requireNonNull(driver, "driver");
    drivers.put(driver.id, driver);
  }

  public Optional<Rider> getRider(String id) {
    return Optional.ofNullable(riders.get(id));
  }

  public Optional<Driver> getDriver(String id) {
    return Optional.ofNullable(drivers.get(id));
  }

  public Ride requestRide(String riderId, Location pickup, Location dropoff) {
    return requestRide(riderId, pickup, dropoff, RideType.UBER_X);
  }

  public Ride requestRide(String riderId, Location pickup, Location dropoff, RideType rideType) {
    if (!riders.containsKey(riderId)) throw new IllegalArgumentException("Unknown rider: " + riderId);
    Rider rider = riders.get(riderId);
    if (!rider.active) throw new IllegalArgumentException("Rider is inactive");
    Ride ride = rideFactory.create(riderId, pickup, dropoff, rideType);
    rides.put(ride.id, ride);
    rider.addRideToHistory(ride.id);
    notifyStatus(ride.id, TripStatus.REQUESTED, TripStatus.REQUESTED);
    return ride;
  }

  public Trip matchRide(String rideId, double radius) {
    lock.lock();
    try {
      Ride ride = rides.get(rideId);
      if (ride == null) throw new RideNotFoundException(rideId);
      if (ride.status != TripStatus.REQUESTED && ride.status != TripStatus.NO_DRIVER_FOUND) {
        throw new InvalidTransitionException(ride.status, TripStatus.MATCHED);
      }
      Optional<Driver> match = matchingStrategy.match(
          new ArrayList<>(drivers.values()), ride.pickup, radius);
      if (match.isEmpty()) {
        transitionRide(ride, TripStatus.NO_DRIVER_FOUND);
        return null;
      }
      Driver driver = match.get();
      driver.status = DriverStatus.ON_TRIP;
      transitionRide(ride, TripStatus.MATCHED);
      Trip trip = new Trip(UUID.randomUUID().toString(), ride.riderId, driver.id,
          ride.id, ride.rideType);
      trip.status = TripStatus.OFFERED;
      trips.put(trip.id, trip);
      transitionRide(ride, TripStatus.OFFERED);
      return trip;
    } finally {
      lock.unlock();
    }
  }

  public Optional<Trip> acceptRide(String tripId) {
    lock.lock();
    try {
      Trip trip = requireTrip(tripId);
      if (trip.status != TripStatus.OFFERED && trip.status != TripStatus.MATCHED) return Optional.empty();
      transitionTrip(trip, TripStatus.ACCEPTED);
      if (trip.rideId != null) {
        Ride ride = rides.get(trip.rideId);
        if (ride != null) transitionRide(ride, TripStatus.ACCEPTED);
      }
      return Optional.of(trip);
    } finally {
      lock.unlock();
    }
  }

  public boolean reject(String tripId) {
    lock.lock();
    try {
      Trip trip = trips.get(tripId);
      if (trip == null || (trip.status != TripStatus.OFFERED && trip.status != TripStatus.MATCHED)) return false;
      trip.status = TripStatus.REJECTED;
      Driver driver = drivers.get(trip.driverId);
      if (driver != null) driver.status = DriverStatus.AVAILABLE;
      if (trip.rideId != null) {
        Ride ride = rides.get(trip.rideId);
        if (ride != null) transitionRide(ride, TripStatus.REQUESTED);
      }
      return true;
    } finally {
      lock.unlock();
    }
  }

  public boolean start(String tripId) {
    lock.lock();
    try {
      Trip trip = trips.get(tripId);
      if (trip == null) return false;
      if (trip.status != TripStatus.ACCEPTED) return false;
      transitionTrip(trip, TripStatus.IN_PROGRESS);
      if (trip.rideId != null) {
        Ride ride = rides.get(trip.rideId);
        if (ride != null) transitionRide(ride, TripStatus.IN_PROGRESS);
      }
      return true;
    } finally {
      lock.unlock();
    }
  }

  public boolean complete(String tripId) {
    lock.lock();
    try {
      Trip trip = trips.get(tripId);
      if (trip == null) return false;
      if (trip.status != TripStatus.IN_PROGRESS && trip.status != TripStatus.STARTED) return false;
      Ride ride = trip.rideId == null ? null : rides.get(trip.rideId);
      trip.fare = fareCalculator.calculate(ride, trip);
      transitionTrip(trip, TripStatus.COMPLETED);
      if (ride != null) transitionRide(ride, TripStatus.COMPLETED);
      Payment payment = paymentProcessor.process(trip, trip.fare);
      payments.put(payment.id, payment);
      Driver driver = drivers.get(trip.driverId);
      if (driver != null) driver.status = DriverStatus.AVAILABLE;
      return true;
    } finally {
      lock.unlock();
    }
  }

  public boolean cancel(String tripId) {
    lock.lock();
    try {
      Trip trip = trips.get(tripId);
      if (trip == null) return false;
      if (trip.status == TripStatus.COMPLETED || trip.status == TripStatus.CANCELLED) return false;
      transitionTrip(trip, TripStatus.CANCELLED);
      if (trip.rideId != null) {
        Ride ride = rides.get(trip.rideId);
        if (ride != null) transitionRide(ride, TripStatus.CANCELLED);
      }
      Driver driver = drivers.get(trip.driverId);
      if (driver != null) driver.status = DriverStatus.AVAILABLE;
      return true;
    } finally {
      lock.unlock();
    }
  }

  public boolean cancelRide(String rideId) {
    lock.lock();
    try {
      Ride ride = rides.get(rideId);
      if (ride == null) return false;
      if (ride.status == TripStatus.COMPLETED || ride.status == TripStatus.CANCELLED) return false;
      transitionRide(ride, TripStatus.CANCELLED);
      trips.values().stream()
          .filter(t -> rideId.equals(t.rideId))
          .filter(t -> t.status != TripStatus.COMPLETED && t.status != TripStatus.CANCELLED)
          .forEach(t -> {
            t.status = TripStatus.CANCELLED;
            Driver d = drivers.get(t.driverId);
            if (d != null) d.status = DriverStatus.AVAILABLE;
          });
      return true;
    } finally {
      lock.unlock();
    }
  }

  /** Backward-compatible compact dispatch API. */
  public Trip dispatch(String riderId, Location location, double radius) {
    Ride ride = rideFactory.create(riderId, location, location, RideType.UBER_X);
    rides.put(ride.id, ride);
    return matchRide(ride.id, radius);
  }

  /** Backward-compatible compact accept API. */
  public synchronized boolean accept(String tripId) {
    return acceptRide(tripId).isPresent();
  }

  public Trip getTrip(String id) {
    return trips.get(id);
  }

  public Ride getRide(String id) {
    return rides.get(id);
  }

  public Optional<Payment> getPaymentByTrip(String tripId) {
    return payments.values().stream().filter(p -> p.tripId.equals(tripId)).findFirst();
  }

  public List<Ride> rideHistory(String riderId) {
    return rides.values().stream()
        .filter(r -> r.riderId.equals(riderId))
        .collect(java.util.stream.Collectors.toUnmodifiableList());
  }

  private Trip requireTrip(String tripId) {
    Trip trip = trips.get(tripId);
    if (trip == null) throw new RideNotFoundException(tripId);
    return trip;
  }

  private void transitionTrip(Trip trip, TripStatus next) {
    if (!allowedTransitions.getOrDefault(trip.status, Set.of()).contains(next)
        && trip.status != next) {
      throw new InvalidTransitionException(trip.status, next);
    }
    TripStatus old = trip.status;
    trip.status = next;
    notifyStatus(trip.rideId == null ? trip.id : trip.rideId, old, next);
  }

  private void transitionRide(Ride ride, TripStatus next) {
    TripStatus old = ride.status;
    ride.status = next;
    notifyStatus(ride.id, old, next);
  }

  private void notifyStatus(String rideId, TripStatus oldStatus, TripStatus newStatus) {
    for (RideObserver observer : List.copyOf(observers)) {
      observer.onRideStatusChanged(rideId, oldStatus, newStatus);
    }
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
    return value;
  }
}
