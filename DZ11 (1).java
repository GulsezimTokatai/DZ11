package org.example;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

//abstract class User {
//    int id;
//    String name;
//    String email;
//    String phone;
//
//    void login() {}
//    void updateData() {}
//}
//
//class Customer extends User {
//    int loyaltyPoints;
//
//    void register() {}
//}
//
//class Admin extends User {
//    void logAction() {}
//}
//
//class Category {
//    int id;
//    String name;
//}
//
//class Product {
//    int id;
//    String title;
//    String description;
//    double price;
//    int stock;
//    Category category;
//
//    void create() {}
//    void update() {}
//    void delete() {}
//}
//
//class OrderItem {
//    Product product;
//    int quantity;
//}
//
//class Order {
//    int id;
//    String status;
//    Customer customer;
//    OrderItem[] items;
//    double totalPrice;
//
//    void createOrder() {}
//    void cancel() {}
//    void pay() {}
//}
//
//class Payment {
//    int id;
//    String type;
//    double amount;
//    String status;
//
//    void process() {}
//    void refund() {}
//}
//
//class Delivery {
//    int id;
//    String address;
//    String deliveryStatus;
//    String courier;
//
//    void send() {}
//    void track() {}
//    void complete() {}
//}
//class Review {
//    Customer customer;
//    Product product;
//    int rating;
//    String comment;
//}
//public class DZ11 {
//    public static void main(String[] args) {
//        Customer c = new Customer();
//        c.id = 1;
//        c.name = "Aruzhan";
//        c.email = "aru@mail.com";
//        c.loyaltyPoints = 50;
//        Category cat = new Category();
//        cat.id = 10;
//        cat.name = "Electronics";
//        Product p = new Product();
//        p.id = 100;
//        p.title = "Laptop";
//        p.price = 350000;
//        p.stock = 5;
//        p.category = cat;
//        OrderItem item = new OrderItem();
//        item.product = p;
//        item.quantity = 1;
//        Order order = new Order();
//        order.id = 5000;
//        order.customer = c;
//        order.items = new OrderItem[]{item};
//        order.status = "Оформлен";
//        order.totalPrice = p.price;
//        Payment pay = new Payment();
//        pay.id = 900;
//        pay.type = "Card";
//        pay.amount = order.totalPrice;
//        pay.status = "Paid";
//        Delivery d = new Delivery();
//        d.id = 700;
//        d.address = "Astana, Qabanbay batyr 12";
//        d.deliveryStatus = "В пути";
//        System.out.println("---- TEST ----");
//        System.out.println("Customer: " + c.name);
//        System.out.println("Product: " + p.title);
//        System.out.println("Order total: " + order.totalPrice);
//        System.out.println("Payment status: " + pay.status);
//        System.out.println("Delivery: " + d.deliveryStatus);
//    }
//}


enum Role { CLIENT, DISPATCHER, DRIVER }

class User {
    int id;
    String name;
    Role role;
    String phone;

    User(int id, String name, Role role, String phone) {
        this.id = id; this.name = name; this.role = role; this.phone = phone;
    }

    public String toString() { return "[" + id + "] " + name + " (" + role + ")"; }
}
enum OrderStatus { CREATED, ASSIGNED, IN_TRANSIT, DELIVERED, CANCELLED, PAID }

class Order {
    int id;
    User client;
    String pickup;
    String dropoff;
    double weightKg;
    OrderStatus status = OrderStatus.CREATED;
    User assignedDriver = null;
    String route = null;

    Order(int id, User client, String pickup, String dropoff, double weightKg) {
        this.id = id; this.client = client; this.pickup = pickup; this.dropoff = dropoff; this.weightKg = weightKg;
    }

    public String toString() {
        return "Order#" + id + " [" + status + "] client=" + client.name
                + " from=" + pickup + " to=" + dropoff + " weight=" + weightKg + "kg"
                + (assignedDriver==null? "" : " driver=" + assignedDriver.name);
    }
}
class Vehicle {
    int id;
    String plate;
    double capacityKg;
    double lat = 0.0, lon = 0.0;

    Vehicle(int id, String plate, double capacityKg) {
        this.id = id; this.plate = plate; this.capacityKg = capacityKg;
    }
}

class UserService {
    Map<Integer, User> users = new HashMap<>();
    AtomicInteger nextId = new AtomicInteger(1);

    User register(String name, Role role, String phone) {
        int id = nextId.getAndIncrement();
        User u = new User(id, name, role, phone);
        users.put(id, u);
        System.out.println("[UserService] Registered: " + u);
        return u;
    }
    User findById(int id) { return users.get(id); }

    List<User> getDrivers() {
        List<User> out = new ArrayList<>();
        for (User u : users.values()) if (u.role == Role.DRIVER) out.add(u);
        return out;
    }
}
class OrderService {
    Map<Integer, Order> orders = new HashMap<>();
    AtomicInteger nextId = new AtomicInteger(1000);
    NotificationService notifier;
    RouteService routeService;
    UserService userService;

    OrderService(UserService us, RouteService rs, NotificationService ns) {
        userService = us; routeService = rs; notifier = ns;
    }

    Order createOrder(User client, String from, String to, double weightKg) {
        int id = nextId.getAndIncrement();
        Order o = new Order(id, client, from, to, weightKg);
        orders.put(id, o);
        System.out.println("[OrderService] Created " + o);
        notifier.notifyUser(client, "Your order #" + id + " created.");
        return o;
    }

    boolean assignDriver(Order order) {
        for (User d : userService.getDrivers()) {
            Vehicle v = FleetService.getVehicleForDriver(d.id);
            if (v != null && v.capacityKg >= order.weightKg) {
                order.assignedDriver = d;
                order.status = OrderStatus.ASSIGNED;
                order.route = routeService.computeRoute(order.pickup, order.dropoff);
                System.out.println("[OrderService] Assigned driver " + d.name + " to order#" + order.id);
                notifier.notifyUser(order.client, "Driver " + d.name + " assigned for order #" + order.id);
                notifier.notifyDriver(d, "You have new order #" + order.id + " route: " + order.route);
                return true;
            }
        }
        System.out.println("[OrderService] No suitable driver found for order#" + order.id);
        notifier.notifyUser(order.client, "No driver available currently for order #" + order.id);
        return false;
    }

    void startDelivery(Order order) {
        if (order.status == OrderStatus.ASSIGNED) {
            order.status = OrderStatus.IN_TRANSIT;
            notifier.notifyUser(order.client, "Order #" + order.id + " is on the way.");
            System.out.println("[OrderService] Order#" + order.id + " started transit.");
        }
    }

    void completeDelivery(Order order) {
        if (order.status == OrderStatus.IN_TRANSIT) {
            order.status = OrderStatus.DELIVERED;
            notifier.notifyUser(order.client, "Order #" + order.id + " delivered. Thank you!");
            System.out.println("[OrderService] Order#" + order.id + " delivered.");
        }
    }

    void cancelOrder(Order order) {
        order.status = OrderStatus.CANCELLED;
        notifier.notifyUser(order.client, "Order #" + order.id + " cancelled.");
        System.out.println("[OrderService] Order#" + order.id + " cancelled.");
    }

    Order find(int id) { return orders.get(id); }
}

class RouteService {
    Random rnd = new Random();

    String computeRoute(String from, String to) {
        int dist = 5 + rnd.nextInt(46); // 5..50 km
        int mins = dist * 2; // pretend
        return from + " -> " + to + " (" + dist + "km, est " + mins + "min)";
    }
}
class FleetService {
    static Map<Integer, Vehicle> driverVehicles = new HashMap<>();
    static Map<Integer, Double[]> lastLocation = new HashMap<>();

    static void registerVehicle(int driverId, Vehicle v) {
        driverVehicles.put(driverId, v);
        lastLocation.put(driverId, new Double[]{0.0, 0.0});
        System.out.println("[FleetService] Vehicle registered for driver " + driverId + ": " + v.plate);
    }

    static Vehicle getVehicleForDriver(int driverId) {
        return driverVehicles.get(driverId);
    }

    static void updateLocation(int driverId, double lat, double lon) {
        lastLocation.put(driverId, new Double[]{lat, lon});
        System.out.println("[FleetService] Location update driver " + driverId + " -> " + lat + "," + lon);
    }

    static Double[] getLocation(int driverId) { return lastLocation.get(driverId); }

    static List<Integer> getActiveDriverIds() {
        return new ArrayList<>(driverVehicles.keySet());
    }
}
class PaymentService {
    NotificationService notifier;
    PaymentService(NotificationService ns) { notifier = ns; }

    boolean charge(Order order, double amount) {
        System.out.println("[PaymentService] Charging client " + order.client.name + " amount " + amount);
        // simulate success
        notifier.notifyUser(order.client, "Payment of " + amount + " processed for order #" + order.id);
        order.status = OrderStatus.PAID;
        return true;
    }
    void refund(Order order, double amount) {
        System.out.println("[PaymentService] Refunding " + amount + " for order #" + order.id);
        notifier.notifyUser(order.client, "Refund of " + amount + " for order #" + order.id);
    }
}
class NotificationService {
    void notifyUser(User u, String message) {
        System.out.println("[Notify] To user " + u.name + " (" + u.role + "): " + message);
    }
    void notifyDriver(User d, String message) {
        System.out.println("[Notify] To driver " + d.name + ": " + message);
    }
}
public class  DZ11 {
    public static void main(String[] args) throws InterruptedException {
        UserService userService = new UserService();
        NotificationService notifier = new NotificationService();
        RouteService routeService = new RouteService();
        OrderService orderService = new OrderService(userService, routeService, notifier);
        PaymentService paymentService = new PaymentService(notifier);
        User client = userService.register("Aruzhan", Role.CLIENT, "+77770001111");
        User driver1 = userService.register("Kairat", Role.DRIVER, "+77770002222");
        User driver2 = userService.register("Dinara", Role.DRIVER, "+77770003333");
        FleetService.registerVehicle(driver1.id, new Vehicle(driver1.id, "ABC-01", 500.0));
        FleetService.registerVehicle(driver2.id, new Vehicle(driver2.id, "XYZ-55", 1000.0));
        Order order = orderService.createOrder(client, "Warehouse A", "Customer Address 123", 200.0);
        if (!orderService.assignDriver(order)) return;
        if (!paymentService.charge(order, 1500.0)) {
            orderService.cancelOrder(order);
            return;
        }
        orderService.startDelivery(order);
        int did = order.assignedDriver.id;
        for (int i = 0; i < 3; i++) {
            FleetService.updateLocation(did, 43.2 + i * 0.01, 76.9 + i * 0.01);
            Thread.sleep(300);
        }
        orderService.completeDelivery(order);
        System.out.println("\n=== FINAL STATE ===");
        System.out.println(order);
        Vehicle v = FleetService.getVehicleForDriver(did);
        Double[] loc = FleetService.getLocation(did);
        System.out.println("Driver vehicle: " + v.plate + " lastLoc=" + loc[0] + "," + loc[1]);
    }
}
