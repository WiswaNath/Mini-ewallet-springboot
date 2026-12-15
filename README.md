# Mini E-Wallet — Full-Stack Digital Wallet & REST API

A full-stack digital wallet web application and RESTful API for account management and peer-to-peer fund transfers built with **Java 21**, **Spring Boot**, and **React (Tailwind CSS)**. Designed with financial data integrity, concurrency safety, stateless JWT security, and single-server deployment in mind.

## Key Features

- **Integrated React Web Dashboard:** Responsive SPA built with React, Vite, and Tailwind CSS bundled directly into Spring Boot static resources (`localhost:8080`), featuring JWT session management, wallet number copy, instant top-ups, peer-to-peer transfers with auto-generated UUID idempotency keys, and an `IN`/`OUT` transaction ledger.
- **Stateless JWT Authentication:** User registration and login secured with BCrypt password hashing and HMAC-SHA signed JSON Web Tokens (`JJWT`). Registering an account automatically provisions a unique 12-digit wallet number.
- **ACID Transactions & Precision Accounting:** All balance mutations run inside atomic `@Transactional` boundaries using `BigDecimal` (`DECIMAL(19,2)`) to prevent floating-point rounding errors.
- **Concurrency & Deadlock Prevention:** Uses JPA **Pessimistic Write Locking** (`SELECT ... FOR UPDATE`) on wallet rows during balance updates, acquiring locks in ascending wallet ID order to avoid database deadlocks during simultaneous transfers.
- **Idempotency Protection:** Enforces unique `idempotencyKey` validation on top-up and transfer requests to prevent duplicate balance deductions caused by network retries or double submissions.
- **Centralized Error Handling:** Standardized JSON error responses via `@RestControllerAdvice` and Bean Validation (`@Valid`).
- **Interactive API Documentation:** Integrated **SpringDoc OpenAPI 3 (Swagger UI)** with Bearer JWT authorization support.
- **Automated Unit Testing:** Isolated service-layer unit tests written with **JUnit 5** and **Mockito**.

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.2.0
- **Frontend:** React, Vite, Tailwind CSS, Lucide Icons
- **Security:** Spring Security, JJWT 0.12.6
- **Persistence:** Spring Data JPA, Hibernate, MySQL / MariaDB
- **Documentation:** SpringDoc OpenAPI 3 (Swagger UI)
- **Testing & Build:** JUnit 5, Mockito, Apache Maven, Lombok

## Project Architecture

```text
mini-ewallet-springboot/
├── frontend/                        # React + Vite + Tailwind CSS source code
│   ├── src/
│   │   ├── App.jsx                  # Auth, Wallet Dashboard, Top-Up, Transfer, & Ledger UI
│   │   └── index.css                # Tailwind CSS configuration
│   └── vite.config.js               # Builds static bundle directly into Spring Boot resources
└── src/
    ├── main/
    │   ├── java/com/wiswanath/ewallet/
    │   │   ├── config/              # SecurityFilterChain, CORS, AuthProvider, & OpenAPI config
    │   │   ├── controller/          # REST controllers (/api/auth, /api/wallets)
    │   │   ├── dto/                 # Request & Response Data Transfer Objects
    │   │   ├── entity/              # JPA entities (User, Wallet, Transaction, TransactionType)
    │   │   ├── exception/           # Custom BusinessException & GlobalExceptionHandler
    │   │   ├── repository/          # Spring Data JPA repositories with pessimistic lock queries
    │   │   ├── security/            # JwtService & JwtAuthFilter
    │   │   └── service/             # Core business logic (AuthService, WalletService)
    │   └── resources/
    │       ├── static/              # Compiled React production build served on '/'
    │       └── application.properties
    └── test/                        # JUnit 5 & Mockito service-layer unit tests
```

## Database Schema

| Table | Description | Key Columns |
| :--- | :--- | :--- |
| `users` | Registered user accounts | `id`, `full_name`, `email` (unique), `password`, `created_at` |
| `wallets` | One-to-one user wallet balances | `id`, `user_id` (FK), `wallet_number` (unique), `balance`, `updated_at` |
| `transactions` | Immutable ledger of top-ups & transfers | `id`, `sender_wallet_id`, `receiver_wallet_id`, `amount`, `type`, `idempotency_key` (unique), `notes`, `created_at` |

## Web & API Endpoints

### Web Interface (Public)
| Method | Route | Description |
| :--- | :--- | :--- |
| `GET` | `/` | Serves the integrated React E-Wallet web application |

### Authentication (Public)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user and auto-create a wallet |
| `POST` | `/api/auth/login` | Authenticate credentials and return a JWT token |

### Wallet & Transactions (Requires `Authorization: Bearer <token>`)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/wallets/me` | Retrieve current user's wallet number and balance |
| `POST` | `/api/wallets/topup` | Add funds to the authenticated user's wallet |
| `POST` | `/api/wallets/transfer` | Transfer funds to another wallet number |
| `GET` | `/api/wallets/transactions` | List transaction history (`IN` / `OUT` ledger) |

## Getting Started

### Prerequisites
- JDK 21+
- Apache Maven 3.9+
- MySQL 8.0+ or MariaDB running on `localhost:3306`
- Node.js 18+ *(only required if modifying the React frontend)*

### Installation & Running
1. **Clone the repository:**
   ```bash
   git clone [https://github.com/WiswaNath/mini-ewallet-springboot.git](https://github.com/WiswaNath/mini-ewallet-springboot.git)
   cd mini-ewallet-springboot
   ```

2. **Configure database credentials** in `src/main/resources/application.properties` if needed (default uses `root` with an empty password and auto-creates `db_ewallet`).

3. **Run the application (Backend + Bundled Frontend):**
   ```bash
   mvn spring-boot:run
   ```

4. **Access the Web App & API Docs:**
   - **Web Application:** Open `http://localhost:8080` to register, top up, transfer funds, and view transaction history.
   - **Swagger UI:** Open `http://localhost:8080/swagger-ui/index.html` to test raw API endpoints directly.

5. **Rebuild frontend after UI changes (Optional):**
   ```bash
   cd frontend
   npm install
   npm run build
   ```

6. **Run unit tests:**
   ```bash
   mvn test
   ```