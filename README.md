# 🍽️ Smart Restaurant Management System

## About The Project

The Smart Restaurant Management System is a robust Java Spring Boot backend API designed to handle the core operations of a modern dining establishment. It manages menu hierarchies, customer profiles, and complex order processing using strict Object-Oriented Domain-Driven Design principles.

## Functional Requirements

The system is built to fulfill the following core business requirements:

1. **Menu Management:** The system shall maintain a catalog of menu items, allowing administrators to add and configure specific categories such as beverages and main courses.

2. **Customer Registration:** The system shall allow the registration and tracking of customer profiles for loyalty and billing purposes.

3. **Order Processing:** The system shall process new restaurant orders, allowing multiple individual items to be attached to a single order ticket.

4. **Lifecycle Management:** The system shall strictly manage the lifecycle of order tickets. If a ticket is voided or canceled, all line items on that ticket must be instantly purged from the database.

5. **Billing Calculation:** The system shall automatically calculate the total cost of an order by fetching the current prices of the referenced menu items.

## System Architecture & Domain Rules

To accurately model the restaurant environment, the system enforces the following structural rules:

### 1. Menu Classification

The system utilizes polymorphism for its catalog. A `Beverage` and a `MainCourse` are specific types of `MenuItems`. They inherit base properties but can contain unique preparation logic.

### 2. Strict Order Composition

The billing structure relies on strict physical ownership. A `RestaurantOrder` physically creates and owns multiple `OrderItem` records. An `OrderItem` cannot exist floating around the system without an order. If a `RestaurantOrder` is canceled and deleted, all of its associated `OrderItem` records are completely destroyed with it.

### 3. Entity Aggregation

Transactions rely on linking existing data. A `RestaurantOrder` links to a specific `Customer`. Furthermore, each `OrderItem` links to a specific `MenuItem` to fetch pricing and descriptions. The order does not own the people or the catalog; if a `RestaurantOrder` is deleted from the system, the `Customer` and the `MenuItem` remain completely intact.

## Tech Stack

* **Language:** Java 17
* **Framework:** Spring Boot 3.x
* **Architecture:** Layered (Controller -> Service -> Repository)
* **Database:** H2 In-Memory (Dev) / PostgreSQL (Prod)

## Getting Started

### Prerequisites

* Java Development Kit (JDK) 17+
* Maven 3.8+

### Installation

1. Clone the repository:
   git clone https://github.com/your-username/smart-restaurant-api.git

2. Navigate to the project directory:
   cd smart-restaurant-api

3. Build the project:
   mvn clean install

4. Run the application:
   mvn spring-boot:run

## Core API Endpoints

* `POST /api/menu/beverage` - Add a new beverage to the menu.
* `POST /api/menu/maincourse` - Add a new main course to the menu.
* `POST /api/customers` - Register a new customer.
* `POST /api/orders` - Create a new order and attach order items.

## License

Distributed under the MIT License. See `LICENSE` for more information.