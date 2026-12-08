
# SmartPay – Secure Contactless Biometric Payment System

**SmartPay** is a Java-based desktop payment application that uses palm-vein biometric recognition to authenticate users before processing digital transactions.

The system is designed to provide a secure, convenient, and contactless payment experience by integrating biometric authentication, merchant-side payment processing, and a database for managing users and transactions.

## Table of Contents

- [Overview](#overview)
- [Key Features](#key-features)
- [System Architecture](#system-architecture)
- [Technology Stack](#technology-stack)
- [Payment Workflow](#payment-workflow)
- [Security](#security)
- [Prerequisites](#prerequisites)
- [Installation and Setup](#installation-and-setup)
- [Project Structure](#project-structure)
- [Future Enhancements](#future-enhancements)

## Overview

SmartPay aims to simplify digital payments by replacing traditional payment authentication methods with palm-vein biometric recognition.

The application runs as a standalone Java Swing desktop application on a merchant's point-of-sale (POS) computer. A USB-connected palm-vein scanner captures the user's palm image, and the vendor's biometric SDK performs feature extraction and matching.

After successful authentication, the application initiates the payment process through the Cashfree payment gateway.

The project focuses on integrating biometric authentication and payment processing into a single desktop application.

## Key Features

- **Palm-vein authentication:** Uses a biometric scanner and vendor SDK to authenticate users.
- **Contactless payments:** Enables users to authenticate without physically touching a payment terminal.
- **Merchant-side POS application:** Provides a desktop interface for initiating and managing payments.
- **Secure biometric storage:** Stores encrypted biometric templates rather than relying on raw palm images for authentication.
- **User management:** Supports registration and management of biometric user records.
- **Transaction management:** Stores and retrieves payment transaction information.
- **Payment gateway integration:** Integrates Cashfree for payment processing.
- **MySQL database:** Maintains user, biometric template, and transaction records.

## System Architecture

SmartPay follows a layered desktop application architecture.

```text
+-----------------------------------+
|       Merchant / POS Operator     |
+----------------+------------------+
                 |
                 v
+-----------------------------------+
|       Presentation Layer          |
|          PaymentPanel.java        |
|       Java Swing User Interface   |
+----------------+------------------+
                 |
                 v
+-----------------------------------+
|          Service Layer            |
|         PaymentService.java       |
|  Authentication and Payment Flow  |
+----------------+------------------+
                 |
          +------+------+
          |             |
          v             v
+----------------+  +------------------+
| Biometric SDK  |  | Repository Layer |
| Native Calls   |  | UserRepository   |
| JNA Integration|  +--------+---------+
+-------+--------+           |
        |                    v
        v             +------------------+
+----------------+   |   MySQL Database |
| USB Palm Vein  |   | User & Transaction|
| Scanner        |   | Records           |
+----------------+   +------------------+
        |
        v
+----------------+
| Biometric      |
| Authentication |
+----------------+

                 |
                 v
+-----------------------------------+
|       Cashfree Payment Gateway    |
+-----------------------------------+
```

## Technology Stack

| Component | Technology |
|---|---|
| Programming language | Java |
| Desktop interface | Java Swing |
| Database | MySQL |
| Database connectivity | JDBC |
| Biometric integration | Vendor Palm Vein SDK |
| Native integration | Java Native Access (JNA) |
| Payment gateway | Cashfree |
| Development tools | IntelliJ IDEA / VS Code, Maven |
| Version control | Git and GitHub |

## Payment Workflow

1. The merchant launches the SmartPay desktop application.
2. The merchant enters the transaction amount.
3. The user places their palm near the connected biometric scanner.
4. The biometric SDK captures and processes the palm-vein data.
5. The system compares the extracted biometric features against the registered user's template.
6. If authentication succeeds, the application proceeds to payment processing.
7. The payment request is handled through the Cashfree payment gateway.
8. The payment result is recorded in the MySQL database.
9. The application displays the transaction status to the merchant.

## Security

SmartPay incorporates security measures to protect biometric information and payment operations.

- Encrypted storage of biometric templates.
- Biometric authentication before payment processing.
- Database access through JDBC and the repository layer.
- Payment processing through the Cashfree payment gateway.
- Separation of presentation, service, and data-access responsibilities.

**Note:** Biometric authentication and payment gateway processing are separate operations. Successful biometric authentication does not, by itself, guarantee that a payment has been completed.

## Prerequisites

Before running SmartPay, ensure that the following are available:

- Java Development Kit (JDK) compatible with the project.
- Apache Maven, if required by the project configuration.
- MySQL Server.
- A compatible palm-vein biometric scanner.
- The vendor's biometric SDK and required native libraries.
- Cashfree sandbox credentials for payment testing.

## Installation and Setup

### 1. Clone the repository

```bash
git clone <YOUR_GITHUB_REPOSITORY_URL>
cd <YOUR_PROJECT_FOLDER>
```

### 2. Configure the database

Create a MySQL database and configure the database connection details in the project.

Update the database URL, username, and password according to your local MySQL configuration.

### 3. Configure the biometric scanner

Install the required biometric SDK and native libraries.

Connect the compatible palm-vein scanner to the POS computer and configure the SDK according to the vendor's instructions.

### 4. Configure payment gateway credentials

Set up your Cashfree sandbox credentials using the project's configuration mechanism.

Do not commit API secrets, database passwords, or other sensitive credentials to GitHub.

### 5. Build and run the application

If the project uses Maven:

```bash
mvn clean package
```

Run the generated JAR using the appropriate command for your project:

```bash
java -jar target/<YOUR_APPLICATION_JAR>.jar
```

**Important:** The commands above are a general setup guide. Update the configuration and execution instructions to match the actual project files.

## Project Structure

```text
SmartPay/
├── src/
│   └── main/
│       └── java/
│           └── ...
├── pom.xml
├── README.md
└── ...
```

The actual package structure may differ depending on the implementation.

## Future Enhancements

- Integration with additional payment methods.
- Enhanced merchant management and reporting.
- Improved biometric template protection.
- Expanded transaction analytics.
- Integration with restaurant billing and loyalty management systems.
- Support for additional merchant business workflows.
