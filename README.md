# Scalekit Full Stack Authentication - Spring Boot Demo

A production-ready Spring Boot application demonstrating **Scalekit Full Stack Authentication** integration with secure session management, automatic token refresh, and protected API endpoints.

## Features

- **Scalekit Full Stack Authentication** integration
- **Secure session management** with encrypted HttpOnly cookies
- **Automatic token refresh** on expiry
- **Protected API routes** with authentication interceptor
- **CORS support** for frontend integration
- **PostgreSQL** for production, **H2** for development
- **Java 21 LTS** and **Spring Boot 3.x**
- **Docker Compose** for easy PostgreSQL setup

## Architecture Overview

### Tech Stack

- **Java 21 LTS**
- **Spring Boot 3.2.5**
- **Maven** (dependency management)
- **Scalekit Java SDK**
- **PostgreSQL** (production)
- **H2 Database** (development)
- **AES-GCM encryption** for token security

### Project Structure

```
src/main/java/com/example/scalekit/
├── ScalekitAuthDemoApplication.java  # Main application
├── config/                            # Configuration classes
│   ├── ScalekitConfig.java           # Scalekit client setup
│   ├── ScalekitProperties.java       # Scalekit properties
│   ├── AppSecurityProperties.java    # Security config
│   └── WebConfig.java                # CORS and interceptors
├── controller/                        # REST controllers
│   ├── AuthController.java           # Auth endpoints
│   ├── ApiController.java            # Protected endpoints
│   └── PublicController.java         # Public endpoints
├── service/                           # Business logic
│   ├── AuthenticationService.java    # Scalekit operations
│   ├── CookieService.java            # Cookie management
│   └── EncryptionService.java        # Token encryption
├── interceptor/                       # Request interceptors
│   └── AuthenticationInterceptor.java # Auth validation
├── model/                             # Domain models
│   ├── AuthSession.java              # Session model
│   └── UserProfile.java              # User profile
├── dto/                               # Data transfer objects
│   ├── ApiResponse.java              # Standard response
│   └── AuthUrlResponse.java          # Auth URL response
└── exception/                         # Exception handling
    └── GlobalExceptionHandler.java   # Global error handler
```

## Prerequisites

- **Java 21 LTS** (download from [Adoptium](https://adoptium.net/))
- **Maven 3.8+** (or use included Maven wrapper)
- **Docker & Docker Compose** (optional, for PostgreSQL)
- **Scalekit Account** ([Sign up](https://scalekit.com))

## Installation & Setup

### 1. Clone the Repository

```bash
git clone <repository-url>
cd Java-Auth-Project
```

### 2. Scalekit Configuration

#### Create a Scalekit Application

1. Log in to your [Scalekit Dashboard](https://app.scalekit.com)
2. Create a new application or use an existing one
3. Note your:
   - **Environment URL** (e.g., `https://your-env.scalekit.com`)
   - **Client ID**
   - **Client Secret**

#### Configure Redirect URI

In your Scalekit dashboard, add the callback URL:
- **Development**: `http://localhost:8080/auth/callback`
- **Production**: `https://your-domain.com/auth/callback`

### 3. Environment Variables Setup

Copy the example environment file:

```bash
cp .env.example .env
```

Edit `.env` and fill in your Scalekit credentials:

```bash
# Scalekit Configuration
SCALEKIT_ENVIRONMENT_URL=https://your-env.scalekit.com
SCALEKIT_CLIENT_ID=your_client_id_here
SCALEKIT_CLIENT_SECRET=your_client_secret_here
SCALEKIT_REDIRECT_URI=http://localhost:8080/auth/callback

# Generate a secure encryption key (32+ characters)
APP_ENCRYPTION_KEY=$(openssl rand -base64 32)
```

**Important**: Never commit your `.env` file to version control!

### 4. Database Setup

#### Option A: H2 In-Memory Database (Development - Default)

No setup required! The application uses H2 by default in dev mode.

#### Option B: PostgreSQL with Docker (Recommended for Production)

Start PostgreSQL:

```bash
docker-compose up -d
```

Update your profile in `.env`:

```bash
SPRING_PROFILES_ACTIVE=prod
DATABASE_URL=jdbc:postgresql://localhost:5432/scalekitdb
DATABASE_USERNAME=scalekituser
DATABASE_PASSWORD=scalekitpass
```

### 5. Build and Run

#### Using Maven Wrapper (Recommended)

```bash
# Build the project
./mvnw clean install

# Run the application
./mvnw spring-boot:run
```

#### Using Maven Directly

```bash
mvn clean install
mvn spring-boot:run
```

The application will start on **http://localhost:8080**

## SDK Installation (Reference)

The Scalekit Java SDK is already included in `pom.xml`:

```xml
<dependency>
    <groupId>com.scalekit</groupId>
    <artifactId>scalekit-sdk-java</artifactId>
    <version>1.0.0</version>
</dependency>
```

## API Endpoints

### Authentication Endpoints

| Method | Endpoint | Description | Authentication |
|--------|----------|-------------|----------------|
| GET | `/auth/login` | Get Scalekit authorization URL | No |
| GET | `/auth/callback` | OAuth callback handler | No |
| POST | `/auth/logout` | Logout and clear session | No |
| GET | `/auth/session` | Get current session info | No |

### Protected API Endpoints

| Method | Endpoint | Description | Authentication |
|--------|----------|-------------|----------------|
| GET | `/api/profile` | Get user profile | Required |
| GET | `/api/dashboard` | Get dashboard data | Required |
| POST | `/api/preferences` | Update preferences | Required |
| GET | `/api/test-auth` | Test authentication | Required |

### Public Endpoints

| Method | Endpoint | Description | Authentication |
|--------|----------|-------------|----------------|
| GET | `/public/health` | Health check | No |
| GET | `/public/info` | Application info | No |

## Authentication Flow Implementation

### 1. Login/Signup Redirect

```java
// GET /auth/login?organizationId=optional
// Returns: { "authUrl": "https://...", "state": "..." }
```

**Frontend Implementation:**

```javascript
// Get the authorization URL
const response = await fetch('http://localhost:8080/auth/login');
const { data } = await response.json();

// Redirect user to Scalekit hosted login
window.location.href = data.authUrl;
```

### 2. Callback Handler

After authentication, Scalekit redirects to `/auth/callback` with:
- Authorization code
- State parameter (CSRF protection)

The callback handler:
1. Validates the state parameter
2. Exchanges code for tokens
3. Retrieves user profile
4. Creates encrypted session
5. Sets HttpOnly secure cookie
6. Redirects to frontend

### 3. Protected Routes

All `/api/**` routes are protected by `AuthenticationInterceptor`:

```java
@GetMapping("/api/profile")
public ResponseEntity<ApiResponse<UserProfile>> getProfile(HttpServletRequest request) {
    // Session is automatically validated and injected
    AuthSession session = (AuthSession) request.getAttribute("authenticated_session");
    return ResponseEntity.ok(ApiResponse.success(session.getUserProfile()));
}
```

### 4. Automatic Token Refresh

The interceptor automatically refreshes expired tokens:

```java
if (session.isExpired() && session.getRefreshToken() != null) {
    session = authenticationService.refreshAccessToken(session);
    cookieService.setSessionCookie(response, session);
}
```

### 5. Logout

```java
// POST /auth/logout
// Clears local session and returns Scalekit logout URL
```

**Frontend Implementation:**

```javascript
const response = await fetch('http://localhost:8080/auth/logout', {
    method: 'POST',
    credentials: 'include'
});
const { data } = await response.json();

// Redirect to Scalekit logout to complete sign-out
window.location.href = data.logoutUrl;
```

## Security Features

### 1. Token Encryption

All tokens are encrypted using **AES-GCM** before storing in cookies:

```java
// Encryption with random IV
public String encrypt(String plaintext) {
    byte[] iv = new byte[12];
    secureRandom.nextBytes(iv);
    // ... AES-GCM encryption
}
```

### 2. Secure Cookies

Cookies are configured with security best practices:

```yaml
cookie:
  http-only: true      # Prevents JavaScript access
  secure: true         # HTTPS only (production)
  same-site: Lax       # CSRF protection
  max-age: 3600        # 1 hour
```

### 3. CSRF Protection

State parameter validation prevents CSRF attacks:

```java
// Generate random state
String state = generateState();
httpSession.setAttribute("oauth_state", state);

// Validate in callback
if (!state.equals(expectedState)) {
    throw new IllegalArgumentException("Invalid state");
}
```

### 4. CORS Configuration

Configurable CORS for frontend integration:

```yaml
cors:
  allowed-origins: http://localhost:3000
  allow-credentials: true
```

## Testing Instructions

### 1. Test Health Check

```bash
curl http://localhost:8080/public/health
```

Expected response:
```json
{
  "success": true,
  "data": {
    "status": "UP",
    "application": "Scalekit Auth Demo",
    "version": "1.0.0"
  }
}
```

### 2. Test Login Flow

```bash
# Get authorization URL
curl http://localhost:8080/auth/login

# Open the returned authUrl in a browser
# Complete authentication on Scalekit
# You'll be redirected back to http://localhost:8080/?authenticated=true
```

### 3. Test Protected Endpoint

```bash
# This will fail without authentication
curl -X GET http://localhost:8080/api/profile

# After login, cookie is automatically sent by browser
# Or use curl with cookie:
curl -X GET http://localhost:8080/api/profile \
  -H "Cookie: scalekit_session=<encrypted_session_value>"
```

### 4. Test Logout

```bash
curl -X POST http://localhost:8080/auth/logout \
  -H "Cookie: scalekit_session=<encrypted_session_value>"
```

### 5. Using Postman

1. Import the endpoints into Postman
2. Enable **cookie jar** to automatically handle cookies
3. Call `/auth/login` to get the auth URL
4. Open the auth URL in a browser and complete authentication
5. Copy the session cookie from browser DevTools
6. Add the cookie to Postman requests
7. Test protected endpoints

## Configuration Reference

### Application Properties

See `src/main/resources/application.yml` for all configuration options:

- **Scalekit settings**: Environment URL, client credentials, redirect URI
- **Security settings**: Encryption key, cookie configuration, CORS
- **Database settings**: Connection strings, pool settings
- **Logging levels**: Adjust for debugging

### Profiles

- **dev** (`application-dev.yml`): H2 database, debug logging, HTTP cookies
- **prod** (`application-prod.yml`): PostgreSQL, secure cookies, production logging

Switch profiles:
```bash
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

## Troubleshooting

### Issue: "Encryption key must be at least 32 characters"

**Solution**: Generate a secure key:
```bash
openssl rand -base64 32
```
Add to `.env` as `APP_ENCRYPTION_KEY`

### Issue: "No valid session found"

**Solutions**:
- Ensure cookies are enabled in your browser
- Check that the cookie domain matches your application domain
- Verify the encryption key hasn't changed

### Issue: "Invalid state parameter"

**Solutions**:
- Clear browser cookies and try again
- Ensure session storage is working
- Check that your server isn't load-balanced without sticky sessions

### Issue: "Authentication failed"

**Solutions**:
- Verify Scalekit credentials are correct
- Check redirect URI matches Scalekit dashboard configuration
- Review application logs for detailed error messages

## Development Tips

### H2 Console (Development Mode)

Access the H2 database console:
- URL: http://localhost:8080/h2-console
- JDBC URL: `jdbc:h2:mem:scalekitdb`
- Username: `sa`
- Password: (leave empty)

### Logging

Adjust logging levels in `application.yml`:

```yaml
logging:
  level:
    com.example.scalekit: DEBUG
    org.springframework.web: DEBUG
```

### Hot Reload

Spring Boot DevTools is included for automatic restarts during development.

## Production Deployment

### Checklist

- [ ] Set `COOKIE_SECURE=true` for HTTPS
- [ ] Use strong `APP_ENCRYPTION_KEY` (32+ chars)
- [ ] Configure production database (PostgreSQL)
- [ ] Set `SPRING_PROFILES_ACTIVE=prod`
- [ ] Update `SCALEKIT_REDIRECT_URI` to production URL
- [ ] Configure allowed CORS origins
- [ ] Review and adjust `cookie.same-site` setting
- [ ] Enable HTTPS/TLS
- [ ] Set up monitoring and logging
- [ ] Configure database connection pooling
- [ ] Review security headers

### Environment Variables

In production, use environment variables instead of `.env` files:

```bash
export SCALEKIT_ENVIRONMENT_URL=https://your-env.scalekit.com
export SCALEKIT_CLIENT_ID=your_client_id
export SCALEKIT_CLIENT_SECRET=your_client_secret
# ... etc
```

### Docker Deployment

Build Docker image:

```bash
./mvnw clean package
docker build -t scalekit-auth-demo .
```

Run with Docker Compose (production):

```bash
docker-compose -f docker-compose.prod.yml up -d
```

## Next Steps

- **User Management**: Extend the user model and integrate with your database ([Scalekit User Management Docs](https://docs.scalekit.com/fsa/reference/user-profile/))
- **Customize Login Page**: Brand the Scalekit hosted login page ([Branding Docs](https://docs.scalekit.com/fsa/guides/login-page-branding/))
- **Data Modeling**: Design your organization and user data structure ([Data Modeling Guide](https://docs.scalekit.com/fsa/data-modelling/))
- **Role-Based Access Control**: Implement authorization logic based on user roles
- **Frontend Integration**: Build a React/Angular/Vue frontend using these APIs
- **Multi-Organization Support**: Add organization switching capabilities
- **Admin Dashboard**: Create admin endpoints for user/org management

## Documentation Links

- [Scalekit Full Stack Auth](https://docs.scalekit.com/fsa/)
- [Scalekit API Reference](https://docs.scalekit.com/apis)
- [Scalekit SDKs](https://docs.scalekit.com/dev-kit)
- [Data Modeling Guide](https://docs.scalekit.com/fsa/data-modelling/)
- [User Management](https://docs.scalekit.com/fsa/reference/user-profile/)
- [Login Page Customization](https://docs.scalekit.com/fsa/guides/login-page-branding/)

## Support

For issues or questions:
- **Scalekit Support**: [support@scalekit.com](mailto:support@scalekit.com)
- **Scalekit Documentation**: [docs.scalekit.com](https://docs.scalekit.com)
- **Project Issues**: Create an issue in this repository

## License

This project is provided as a reference implementation for educational purposes.
